package com.samiy.financemanager.desktop

import java.io.File
import java.nio.charset.StandardCharsets
import java.security.SecureRandom
import java.util.Base64
import java.util.Properties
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
    private val appDir = File(System.getProperty("user.home"), ".financemanager")
    private val keyFile = File(appDir, ".key")
    private val encCacheFile = File(appDir, "cache.enc")
    private val legacyPlainFile = File(appDir, "cache.json")
    private val encQueueFile = File(appDir, "pending_mutations.enc")
    private val prefsFile = File(appDir, "prefs.properties")
    private val configFile = File(appDir, "config.properties")

    fun readConfigProperty(key: String, default: String = ""): String {
        System.getProperty("finmngr.$key")?.trim()?.takeIf { it.isNotEmpty() }?.let { return it }
        if (configFile.exists()) {
            try {
                val p = Properties()
                configFile.inputStream().use { p.load(it) }
                p.getProperty(key)?.trim()?.takeIf { it.isNotEmpty() }?.let { return it }
            } catch (_: Exception) {}
        }
        return loadProps().getProperty(key)?.trim()?.takeIf { it.isNotEmpty() } ?: default
    }

    private fun getOrCreateKey(): SecretKey {
        appDir.mkdirs()
        if (keyFile.exists()) {
            val raw = Base64.getDecoder().decode(keyFile.readText().trim())
            return SecretKeySpec(raw, "AES")
        }
        val gen = KeyGenerator.getInstance("AES").apply { init(256) }
        val key = gen.generateKey()
        keyFile.writeText(Base64.getEncoder().encodeToString(key.encoded))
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
        } catch (_: Exception) {
            null
        }
    }

    fun writeEncryptedCache(json: String) {
        encryptToFile(encCacheFile, json)
        if (legacyPlainFile.exists()) legacyPlainFile.delete()
    }

    fun readEncryptedCache(): String? {
        decryptFromFile(encCacheFile)?.let { return it }
        if (legacyPlainFile.exists()) {
            return try {
                val json = legacyPlainFile.readText(StandardCharsets.UTF_8)
                writeEncryptedCache(json)
                json
            } catch (_: Exception) { null }
        }
        return null
    }

    fun writePendingMutations(json: String) {
        encryptToFile(encQueueFile, json)
    }

    fun readPendingMutations(): String? = decryptFromFile(encQueueFile)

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
        saveProps(props)
    }

    fun isPrivacyMode(): Boolean = loadProps().getProperty("privacyMode", "false").toBoolean()

    fun setPrivacyMode(enabled: Boolean) {
        val props = loadProps()
        props.setProperty("privacyMode", enabled.toString())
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

    fun readDbRevision(): String? = loadProps().getProperty("dbRevision")?.takeIf { it.isNotBlank() }

    fun writeDbRevision(revision: String?) {
        if (revision.isNullOrBlank()) return
        val props = loadProps()
        props.setProperty("dbRevision", revision.trim())
        saveProps(props)
    }
}
