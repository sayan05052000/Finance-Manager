package com.samiy.financemanager.desktop

import com.samiy.financemanager.core.FinanceCoreJson
import com.samiy.financemanager.core.GoogleDriveSyncClient
import com.samiy.financemanager.core.PinCredential
import com.samiy.financemanager.core.SafeLong
import com.samiy.financemanager.core.SafeString
import com.samiy.financemanager.core.SyncProtocol
import com.sun.jna.platform.win32.Crypt32Util
import kotlinx.serialization.Serializable
import java.io.File
import java.nio.charset.StandardCharsets
import java.security.SecureRandom
import java.util.Base64
import java.util.Properties
import java.util.UUID
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

/**
 * Encrypts local Windows caches (~/.financemanager/cache.enc & pending_mutations.enc)
 * using AES-256-GCM and persists desktop UI preferences & sync revision metadata.
 */
object DesktopSecurity {
    private val logger = java.util.logging.Logger.getLogger("DesktopSecurity")
    private val appDir = File(System.getProperty("user.home"), ".financemanager")
    private val keyFile = File(appDir, ".key")
    private val encCacheFile = File(appDir, "cache.enc")
    private val legacyPlainFile = File(appDir, "cache.json")
    private val encQueueFile = File(appDir, "pending_mutations.enc")
    private val encPinFile = File(appDir, "pin.enc")
    private val encPeerKeysFile = File(appDir, "peer_keys.enc")
    private val encGoogleAuthFile = File(appDir, "google_auth.enc")
    private val prefsFile = File(appDir, "prefs.properties")
    private val configFile = File(appDir, "config.properties")

    @Serializable
    data class DesktopGoogleSession(
        val email: SafeString = "",
        val displayName: SafeString = "",
        val accessToken: SafeString = "",
        val refreshToken: SafeString = "",
        val expiresAtMs: SafeLong = 0L
    )

    fun saveConfigProperty(key: String, value: String) {
        appDir.mkdirs()
        val p = Properties()
        if (configFile.exists()) {
            try { configFile.inputStream().use { p.load(it) } } catch (_: Exception) {}
        }
        p.setProperty(key, value.trim())
        configFile.outputStream().use { p.store(it, "Finance Manager Desktop Config") }
    }

    private val embeddedOAuthDefaults: Properties by lazy {
        Properties().apply {
            try {
                DesktopSecurity::class.java.getResourceAsStream("/finmngr-oauth-defaults.properties")?.use {
                    load(it)
                }
            } catch (_: Exception) {}
        }
    }

    fun readGoogleOAuthClientId(): String =
        System.getenv("FINMNGR_GOOGLE_CLIENT_ID")?.takeIf { it.isNotBlank() }
            ?: readConfigProperty("googleClientId", "")
                .takeIf { it.isNotBlank() }
            ?: embeddedOAuthDefaults.getProperty("googleClientId", "").trim()

    fun readGoogleOAuthClientSecret(): String =
        System.getenv("FINMNGR_GOOGLE_CLIENT_SECRET")?.takeIf { it.isNotBlank() }
            ?: readConfigProperty("googleClientSecret", "")
                .takeIf { it.isNotBlank() }
            ?: embeddedOAuthDefaults.getProperty("googleClientSecret", "").trim()

    fun isSheetSyncAllowed(email: String? = readGoogleSession()?.email): Boolean =
        email != null && email.trim().equals(com.samiy.financemanager.core.AppDefaults.DEFAULT_OWNER_EMAIL, ignoreCase = true)

    fun readGoogleSession(): DesktopGoogleSession? {
        val raw = decryptFromFile(encGoogleAuthFile) ?: return null
        return FinanceCoreJson.decodeOrNull<DesktopGoogleSession>(raw)?.takeIf { it.email.isNotBlank() }
    }

    fun writeGoogleSession(session: DesktopGoogleSession?) {
        if (session == null || session.email.isBlank()) {
            if (encGoogleAuthFile.exists()) encGoogleAuthFile.delete()
            return
        }
        encryptToFile(encGoogleAuthFile, FinanceCoreJson.encode(session))
    }

    fun cacheFileForAccount(accountEmail: String?): File? {
        val clean = accountEmail?.trim()?.lowercase()?.takeIf { it.isNotEmpty() } ?: return null
        return File(appDir, "cache_${SyncProtocol.sha256Hex(clean).take(24)}.enc")
    }

    fun queueFileForAccount(accountEmail: String?): File? {
        val clean = accountEmail?.trim()?.lowercase()?.takeIf { it.isNotEmpty() } ?: return null
        return File(appDir, "pending_mutations_${SyncProtocol.sha256Hex(clean).take(24)}.enc")
    }

    fun roomDbFileForAccount(accountEmail: String?): File? {
        val clean = accountEmail?.trim()?.lowercase()?.takeIf { it.isNotEmpty() } ?: return null
        val dir = File(appDir, "db")
        dir.mkdirs()
        return File(dir, "finmngr_${SyncProtocol.sha256Hex(clean).take(24)}.db")
    }

    /** Encrypts an arbitrary UTF-8 string using the DPAPI-protected AES-256-GCM key (Base64 IV+ciphertext). */
    fun encryptString(plainText: String): String {
        val key = getOrCreateKey()
        val iv = ByteArray(12).also { SecureRandom().nextBytes(it) }
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(128, iv))
        val encrypted = cipher.doFinal(plainText.toByteArray(StandardCharsets.UTF_8))
        val combined = ByteArray(iv.size + encrypted.size)
        System.arraycopy(iv, 0, combined, 0, iv.size)
        System.arraycopy(encrypted, 0, combined, iv.size, encrypted.size)
        return Base64.getEncoder().encodeToString(combined)
    }

    /** Decrypts a string previously produced by [encryptString], or returns null on corruption/mismatch. */
    fun decryptString(encoded: String?): String? {
        if (encoded.isNullOrBlank()) return null
        return try {
            val combined = Base64.getDecoder().decode(encoded)
            if (combined.size <= 12) return null
            val iv = combined.copyOfRange(0, 12)
            val cipherText = combined.copyOfRange(12, combined.size)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(128, iv))
            String(cipher.doFinal(cipherText), StandardCharsets.UTF_8)
        } catch (e: Exception) {
            logger.warning("Failed to decrypt Room payload: ${e.message}")
            null
        }
    }

    fun resetAccountCacheIfEmailChanged(newEmail: String?): Boolean {
        val cleanNew = newEmail?.trim()?.takeIf { it.isNotEmpty() } ?: return false
        val props = loadProps()
        val prev = props.getProperty("lastAuthEmail")?.trim()?.takeIf { it.isNotEmpty() }
        val changed = (prev != null && !prev.equals(cleanNew, ignoreCase = true)) ||
            (prev == null && !isSheetSyncAllowed(cleanNew))
        if (changed) {
            prev?.let { readPinCredential(it) }
            if (encCacheFile.exists()) encCacheFile.delete()
            if (legacyPlainFile.exists()) legacyPlainFile.delete()
            if (encQueueFile.exists()) encQueueFile.delete()
            if (encPinFile.exists()) encPinFile.delete()
            props.remove("dbRevision")
            props.remove("lastSheetSyncAtMs")
            props.remove("flushedSyncIds")
        }
        props.setProperty("lastAuthEmail", cleanNew)
        saveProps(props)
        return changed
    }

    fun readWorkspaceResetAtMs(accountEmail: String?): Long {
        val clean = accountEmail?.trim()?.lowercase()?.takeIf { it.isNotEmpty() } ?: return 0L
        val key = "workspaceReset_${SyncProtocol.sha256Hex(clean).take(24)}"
        return loadProps().getProperty(key, "0").toLongOrNull() ?: 0L
    }

    fun writeWorkspaceResetAtMs(accountEmail: String?, timestampMs: Long) {
        val clean = accountEmail?.trim()?.lowercase()?.takeIf { it.isNotEmpty() } ?: return
        if (timestampMs <= 0L) return
        val key = "workspaceReset_${SyncProtocol.sha256Hex(clean).take(24)}"
        val props = loadProps()
        props.setProperty(key, timestampMs.toString())
        saveProps(props)
    }

    fun clearWorkspaceForAccount(accountEmail: String?): Long {
        val clean = accountEmail?.trim()?.takeIf { it.isNotEmpty() }
        cacheFileForAccount(clean)?.let { if (it.exists()) it.delete() }
        queueFileForAccount(clean)?.let { if (it.exists()) it.delete() }
        DesktopRoomStorage.deleteAccountDb(roomDbFileForAccount(clean))
        if (encCacheFile.exists()) encCacheFile.delete()
        if (legacyPlainFile.exists()) legacyPlainFile.delete()
        if (encQueueFile.exists()) encQueueFile.delete()
        val props = loadProps()
        props.remove(scopedPropKey("dbRevision", clean))
        props.remove(scopedPropKey("lastSheetSyncAtMs", clean))
        props.remove(scopedPropKey("lastCompactedAtMs", clean))
        props.remove(scopedPropKey("flushedSyncIds", clean))
        props.remove("dbRevision")
        props.remove("lastSheetSyncAtMs")
        props.remove("flushedSyncIds")
        val prevReset = readWorkspaceResetAtMs(clean)
        val nextReset = maxOf(System.currentTimeMillis(), prevReset + 1L)
        if (clean != null) {
            val key = "workspaceReset_${SyncProtocol.sha256Hex(clean.lowercase()).take(24)}"
            props.setProperty(key, nextReset.toString())
        }
        saveProps(props)
        return nextReset
    }

    fun readConfigProperty(key: String, default: String = ""): String {
        System.getProperty("finmngr.$key")?.trim()?.takeIf { it.isNotEmpty() }?.let { return it }
        if (configFile.exists()) {
            try {
                val p = Properties()
                configFile.inputStream().use { p.load(it) }
                p.getProperty(key)?.trim()?.takeIf { it.isNotEmpty() }?.let { return it }
            } catch (e: Exception) {
                logger.warning("Failed to read config property '$key': ${e.message}")
            }
        }
        return loadProps().getProperty(key)?.trim()?.takeIf { it.isNotEmpty() } ?: default
    }

    private fun isWindowsOs(): Boolean =
        System.getProperty("os.name").orEmpty().contains("win", ignoreCase = true)

    private fun getOrCreateKey(): SecretKey {
        appDir.mkdirs()
        if (keyFile.exists()) {
            val stored = keyFile.readText(StandardCharsets.UTF_8).trim()
            if (stored.startsWith("dpapi:")) {
                val protectedBytes = Base64.getDecoder().decode(stored.removePrefix("dpapi:"))
                val rawKey = Crypt32Util.cryptUnprotectData(protectedBytes)
                return SecretKeySpec(rawKey, "AES")
            }
            val rawLegacy = Base64.getDecoder().decode(stored)
            if (isWindowsOs()) {
                try {
                    val protectedBytes = Crypt32Util.cryptProtectData(rawLegacy)
                    keyFile.writeText("dpapi:" + Base64.getEncoder().encodeToString(protectedBytes), StandardCharsets.UTF_8)
                } catch (e: Exception) {
                    logger.warning("Failed DPAPI key migration: ${e.message}")
                }
            }
            return SecretKeySpec(rawLegacy, "AES")
        }
        val gen = KeyGenerator.getInstance("AES").apply { init(256) }
        val key = gen.generateKey()
        if (isWindowsOs()) {
            val protectedBytes = Crypt32Util.cryptProtectData(key.encoded)
            keyFile.writeText("dpapi:" + Base64.getEncoder().encodeToString(protectedBytes), StandardCharsets.UTF_8)
        } else {
            keyFile.writeText(Base64.getEncoder().encodeToString(key.encoded), StandardCharsets.UTF_8)
        }
        return key
    }

    private fun encryptToFile(file: File, plainText: String) {
        appDir.mkdirs()
        val key = getOrCreateKey()
        val iv = ByteArray(12).also { SecureRandom().nextBytes(it) }
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(128, iv))
        val encrypted = cipher.doFinal(plainText.toByteArray(StandardCharsets.UTF_8))
        val combined = ByteArray(iv.size + encrypted.size)
        System.arraycopy(iv, 0, combined, 0, iv.size)
        System.arraycopy(encrypted, 0, combined, iv.size, encrypted.size)
        file.writeBytes(combined)
    }

    private fun decryptFromFile(file: File): String? {
        if (!file.exists()) return null
        return try {
            val combined = file.readBytes()
            if (combined.size <= 12) return null
            val iv = combined.copyOfRange(0, 12)
            val cipherText = combined.copyOfRange(12, combined.size)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(128, iv))
            String(cipher.doFinal(cipherText), StandardCharsets.UTF_8)
        } catch (e: Exception) {
            logger.warning("Failed to decrypt cache file: ${e.message}")
            null
        }
    }

    fun writeEncryptedCache(json: String, accountEmail: String? = readGoogleSession()?.email) {
        val target = cacheFileForAccount(accountEmail) ?: return
        encryptToFile(target, json)
        if (legacyPlainFile.exists()) legacyPlainFile.delete()
    }

    fun readEncryptedCache(accountEmail: String? = readGoogleSession()?.email): String? {
        val target = cacheFileForAccount(accountEmail) ?: return null
        decryptFromFile(target)?.let { return it }

        val lastAuthEmail = loadProps().getProperty("lastAuthEmail")?.trim()?.takeIf { it.isNotEmpty() }
        val allowLegacy = accountEmail != null && (
            (lastAuthEmail != null && lastAuthEmail.equals(accountEmail.trim(), ignoreCase = true)) ||
                (lastAuthEmail == null && isSheetSyncAllowed(accountEmail))
            )
        if (allowLegacy) {
            decryptFromFile(encCacheFile)?.let {
                encryptToFile(target, it)
                try { encCacheFile.delete() } catch (_: Exception) {}
                return it
            }
            if (legacyPlainFile.exists()) {
                return try {
                    val json = legacyPlainFile.readText(StandardCharsets.UTF_8)
                    writeEncryptedCache(json, accountEmail)
                    json
                } catch (e: Exception) {
                    logger.warning("Failed legacy plain cache migration: ${e.message}")
                    null
                }
            }
        }
        return null
    }

    fun writePendingMutations(json: String, accountEmail: String? = readGoogleSession()?.email) {
        val target = queueFileForAccount(accountEmail) ?: return
        encryptToFile(target, json)
    }

    fun readPendingMutations(accountEmail: String? = readGoogleSession()?.email): String? {
        val target = queueFileForAccount(accountEmail) ?: return null
        decryptFromFile(target)?.let { return it }
        val lastAuthEmail = loadProps().getProperty("lastAuthEmail")?.trim()?.takeIf { it.isNotEmpty() }
        val allowLegacy = accountEmail != null && (
            (lastAuthEmail != null && lastAuthEmail.equals(accountEmail.trim(), ignoreCase = true)) ||
                (lastAuthEmail == null && isSheetSyncAllowed(accountEmail))
            )
        if (allowLegacy) {
            decryptFromFile(encQueueFile)?.let {
                encryptToFile(target, it)
                try { encQueueFile.delete() } catch (_: Exception) {}
                return it
            }
        }
        return null
    }

    private fun loadProps(): Properties {
        val props = Properties()
        if (prefsFile.exists()) {
            try { prefsFile.inputStream().use { props.load(it) } } catch (_: Exception) {}
        }
        return props
    }

    private fun saveProps(props: Properties) {
        appDir.mkdirs()
        prefsFile.outputStream().use { props.store(it, "Finance Manager Desktop Preferences") }
    }

    fun isDarkTheme(): Boolean = loadProps().getProperty("darkTheme", "true").toBoolean()

    fun setDarkTheme(dark: Boolean) {
        val props = loadProps()
        props.setProperty("darkTheme", dark.toString())
        val polarityKey = if (dark) "darkThemePreset" else "lightThemePreset"
        val fallback = if (dark) "obsidian_emerald" else "mist_light"
        props.setProperty("themePreset", props.getProperty(polarityKey, fallback))
        saveProps(props)
    }

    fun getThemePreset(darkTheme: Boolean): String {
        val props = loadProps()
        val fallback = if (darkTheme) "obsidian_emerald" else "mist_light"
        val polarityKey = if (darkTheme) "darkThemePreset" else "lightThemePreset"
        return props.getProperty("themePreset", props.getProperty(polarityKey, fallback)) ?: fallback
    }

    fun setThemePreset(presetId: String, dark: Boolean) {
        val props = loadProps()
        props.setProperty("darkTheme", dark.toString())
        props.setProperty("themePreset", presetId)
        props.setProperty(if (dark) "darkThemePreset" else "lightThemePreset", presetId)
        saveProps(props)
    }

    fun isPrivacyMode(): Boolean = loadProps().getProperty("privacyMode", "false").toBoolean()

    fun setPrivacyMode(enabled: Boolean) {
        val props = loadProps()
        props.setProperty("privacyMode", enabled.toString())
        saveProps(props)
    }

    fun isNonZeroAccountsOnly(): Boolean = loadProps().getProperty("nonZeroAccountsOnly", "false").toBoolean()

    fun setNonZeroAccountsOnly(enabled: Boolean) {
        val props = loadProps()
        props.setProperty("nonZeroAccountsOnly", enabled.toString())
        saveProps(props)
    }

    fun readLastTab(): String = loadProps().getProperty("lastTab", "Overview")

    fun saveLastTab(tabName: String) {
        val props = loadProps()
        props.setProperty("lastTab", tabName)
        saveProps(props)
    }

    data class WindowBoundsState(val x: Int, val y: Int, val width: Int, val height: Int, val maximized: Boolean)

    fun readWindowBounds(): WindowBoundsState? {
        val p = loadProps()
        val w = p.getProperty("winW")?.toIntOrNull() ?: return null
        val h = p.getProperty("winH")?.toIntOrNull() ?: return null
        val x = p.getProperty("winX")?.toIntOrNull() ?: 80
        val y = p.getProperty("winY")?.toIntOrNull() ?: 40
        val max = p.getProperty("winMax", "false").toBoolean()
        return if (w >= 800 && h >= 500) WindowBoundsState(x, y, w, h, max) else null
    }

    fun saveWindowBounds(x: Int, y: Int, width: Int, height: Int, maximized: Boolean) {
        val props = loadProps()
        if (!maximized && width >= 800 && height >= 500) {
            props.setProperty("winX", x.toString())
            props.setProperty("winY", y.toString())
            props.setProperty("winW", width.toString())
            props.setProperty("winH", height.toString())
        }
        props.setProperty("winMax", maximized.toString())
        saveProps(props)
    }

    private fun scopedPropKey(base: String, accountEmail: String? = readGoogleSession()?.email): String {
        val clean = accountEmail?.trim()?.lowercase()?.takeIf { it.isNotEmpty() } ?: return base
        return "${base}_${SyncProtocol.sha256Hex(clean).take(24)}"
    }

    fun readDbRevision(accountEmail: String? = readGoogleSession()?.email): String? {
        val props = loadProps()
        val scopedKey = scopedPropKey("dbRevision", accountEmail)
        props.getProperty(scopedKey)?.takeIf { it.isNotBlank() }?.let { return it }
        val lastAuthEmail = props.getProperty("lastAuthEmail")?.trim()?.takeIf { it.isNotEmpty() }
        val allowLegacy = accountEmail != null && lastAuthEmail != null && lastAuthEmail.equals(accountEmail.trim(), ignoreCase = true)
        return if (allowLegacy) props.getProperty("dbRevision")?.takeIf { it.isNotBlank() } else null
    }

    fun writeDbRevision(revision: String?, accountEmail: String? = readGoogleSession()?.email) {
        if (revision.isNullOrBlank()) return
        val props = loadProps()
        props.setProperty(scopedPropKey("dbRevision", accountEmail), revision.trim())
        saveProps(props)
    }

    fun hasSeenUserGuide(accountEmail: String? = readGoogleSession()?.email): Boolean {
        val clean = accountEmail?.trim()?.lowercase()?.takeIf { it.isNotEmpty() } ?: return false
        return loadProps().getProperty(scopedPropKey("userGuideSeen", clean), "false").toBoolean()
    }

    fun markUserGuideSeen(accountEmail: String? = readGoogleSession()?.email) {
        val clean = accountEmail?.trim()?.lowercase()?.takeIf { it.isNotEmpty() } ?: return
        val props = loadProps()
        props.setProperty(scopedPropKey("userGuideSeen", clean), "true")
        saveProps(props)
    }

    fun pinFileForAccount(accountEmail: String?): File? {
        val clean = accountEmail?.trim()?.lowercase()?.takeIf { it.isNotEmpty() } ?: return null
        return File(appDir, "pin_${SyncProtocol.sha256Hex(clean).take(24)}.enc")
    }

    fun readPinCredential(accountEmail: String?): PinCredential? {
        val scoped = pinFileForAccount(accountEmail) ?: return null
        decryptFromFile(scoped)?.let { raw ->
            FinanceCoreJson.decodeOrNull<PinCredential>(raw)?.takeIf { it.isConfigured }?.let { return it }
        }
        val lastAuthEmail = loadProps().getProperty("lastAuthEmail")?.trim()?.takeIf { it.isNotEmpty() }
        if (encPinFile.exists() && lastAuthEmail != null && lastAuthEmail.equals(accountEmail?.trim(), ignoreCase = true)) {
            val rawLegacy = decryptFromFile(encPinFile)
            val parsedLegacy = rawLegacy?.let { FinanceCoreJson.decodeOrNull<PinCredential>(it) }?.takeIf { it.isConfigured }
            if (parsedLegacy != null) {
                encryptToFile(scoped, FinanceCoreJson.encode(parsedLegacy))
                try { encPinFile.delete() } catch (_: Exception) {}
                return parsedLegacy
            }
        }
        return null
    }

    fun writePinCredential(accountEmail: String?, credential: PinCredential?) {
        val scoped = pinFileForAccount(accountEmail) ?: return
        if (credential == null || !credential.isConfigured) {
            if (scoped.exists()) scoped.delete()
            return
        }
        encryptToFile(scoped, FinanceCoreJson.encode(credential))
    }

    fun getOrCreateDeviceId(): String {
        val props = loadProps()
        val existing = props.getProperty("deviceId")?.trim().orEmpty()
        if (existing.isNotEmpty()) return existing
        val created = "win-" + UUID.randomUUID().toString()
        props.setProperty("deviceId", created)
        saveProps(props)
        return created
    }

    fun readLastSheetSyncAtMs(accountEmail: String? = readGoogleSession()?.email): Long {
        val props = loadProps()
        val scoped = scopedPropKey("lastSheetSyncAtMs", accountEmail)
        props.getProperty(scoped)?.toLongOrNull()?.let { return it }
        val lastAuthEmail = props.getProperty("lastAuthEmail")?.trim()?.takeIf { it.isNotEmpty() }
        val allowLegacy = accountEmail != null && lastAuthEmail != null && lastAuthEmail.equals(accountEmail.trim(), ignoreCase = true)
        return if (allowLegacy) props.getProperty("lastSheetSyncAtMs", "0").toLongOrNull() ?: 0L else 0L
    }

    fun writeLastSheetSyncAtMs(ms: Long, accountEmail: String? = readGoogleSession()?.email) {
        val props = loadProps()
        props.setProperty(scopedPropKey("lastSheetSyncAtMs", accountEmail), ms.toString())
        saveProps(props)
    }

    fun readLastCompactedAtMs(accountEmail: String? = readGoogleSession()?.email): Long {
        val clean = accountEmail?.trim()?.lowercase()?.takeIf { it.isNotEmpty() } ?: return 0L
        return loadProps().getProperty(scopedPropKey("lastCompactedAtMs", clean), "0").toLongOrNull() ?: 0L
    }

    fun writeLastCompactedAtMs(ms: Long, accountEmail: String? = readGoogleSession()?.email) {
        val clean = accountEmail?.trim()?.lowercase()?.takeIf { it.isNotEmpty() } ?: return
        if (ms <= 0L) return
        val props = loadProps()
        props.setProperty(scopedPropKey("lastCompactedAtMs", clean), ms.toString())
        saveProps(props)
    }

    fun readLastDriveSyncMeta(accountEmail: String? = readGoogleSession()?.email): Pair<String, String> {
        val clean = accountEmail?.trim()?.lowercase()?.takeIf { it.isNotEmpty() } ?: return "" to ""
        val props = loadProps()
        val mod = props.getProperty(scopedPropKey("driveModTime", clean), "").orEmpty()
        val digest = props.getProperty(scopedPropKey("driveBundleDigest", clean), "").orEmpty()
        return mod to digest
    }

    fun writeLastDriveSyncMeta(
        modifiedTime: String,
        bundleDigest: String,
        accountEmail: String? = readGoogleSession()?.email
    ) {
        val clean = accountEmail?.trim()?.lowercase()?.takeIf { it.isNotEmpty() } ?: return
        val props = loadProps()
        props.setProperty(scopedPropKey("driveModTime", clean), modifiedTime)
        props.setProperty(scopedPropKey("driveBundleDigest", clean), bundleDigest)
        saveProps(props)
    }

    fun isDriveSyncEnabled(accountEmail: String? = readGoogleSession()?.email): Boolean {
        val clean = accountEmail?.trim()?.lowercase()?.takeIf { it.isNotEmpty() } ?: return false
        if (isSheetSyncAllowed(clean)) return true
        return loadProps().getProperty(scopedPropKey("driveSyncEnabled", clean), "false").toBoolean()
    }

    fun setDriveSyncEnabled(enabled: Boolean, accountEmail: String? = readGoogleSession()?.email) {
        val clean = accountEmail?.trim()?.lowercase()?.takeIf { it.isNotEmpty() } ?: return
        val props = loadProps()
        props.setProperty(scopedPropKey("driveSyncEnabled", clean), enabled.toString())
        saveProps(props)
    }

    fun readFlushedSyncIds(accountEmail: String? = readGoogleSession()?.email): List<String> {
        val props = loadProps()
        val scoped = scopedPropKey("flushedSyncIds", accountEmail)
        val raw = props.getProperty(scoped)?.trim()?.takeIf { it.isNotEmpty() }
            ?: run {
                val lastAuthEmail = props.getProperty("lastAuthEmail")?.trim()?.takeIf { it.isNotEmpty() }
                val allowLegacy = accountEmail != null && lastAuthEmail != null && lastAuthEmail.equals(accountEmail.trim(), ignoreCase = true)
                if (allowLegacy) props.getProperty("flushedSyncIds", "").trim() else ""
            }
        if (raw.isEmpty()) return emptyList()
        return raw.split(',').map { it.trim() }.filter { it.isNotEmpty() }
    }

    fun writeFlushedSyncIds(ids: List<String>, accountEmail: String? = readGoogleSession()?.email) {
        val props = loadProps()
        val trimmed = ids.distinct().takeLast(250)
        props.setProperty(scopedPropKey("flushedSyncIds", accountEmail), trimmed.joinToString(","))
        saveProps(props)
    }

    fun appendFlushedSyncIds(newIds: Collection<String>) {
        if (newIds.isEmpty()) return
        writeFlushedSyncIds(readFlushedSyncIds() + newIds)
    }

    private fun readPeerKeysMap(): MutableMap<String, String> {
        val raw = decryptFromFile(encPeerKeysFile) ?: return mutableMapOf()
        val obj = FinanceCoreJson.parseObjectOrNull(raw) ?: return mutableMapOf()
        val out = mutableMapOf<String, String>()
        obj.forEach { (k, _) ->
            val v = FinanceCoreJson.str(obj, k)
            if (v.isNotBlank()) out[k] = v
        }
        return out
    }

    fun readPeerKey(deviceId: String): String? {
        if (deviceId.isBlank()) return null
        return readPeerKeysMap()[deviceId.trim()]
    }

    fun savePeerKey(deviceId: String, keyBase64: String) {
        if (deviceId.isBlank() || keyBase64.isBlank()) return
        val map = readPeerKeysMap()
        map[deviceId.trim()] = keyBase64.trim()
        encryptToFile(encPeerKeysFile, FinanceCoreJson.encodeMap(map))
    }
}
