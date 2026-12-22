package com.samiy.financemanager.data.local

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Log
import androidx.core.content.edit
import com.samiy.financemanager.core.FinanceCoreJson
import com.samiy.financemanager.core.PinCredential
import com.samiy.financemanager.core.SyncProtocol
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.io.File
import java.nio.charset.StandardCharsets
import java.security.KeyStore
import java.util.UUID
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Encrypts the local FinanceDatabase JSON cache using Android Keystore AES256-GCM
 * (`FMGCM1` header + 12-byte hardware IV + ciphertext).
 * Seamlessly migrates existing plaintext finance_cache.json and falls back cleanly
 * if Keystore is unavailable on a device.
 */
object EncryptedCacheHelper {
    private const val TAG = "EncryptedCacheHelper"
    private const val ENC_FILE_NAME = "finance_cache.enc.json"
    private const val PLAIN_FILE_NAME = "finance_cache.json"
    private const val PIN_ENC_FILE_NAME = "pin_cred.enc.json"
    private const val PEER_KEYS_ENC_FILE_NAME = "peer_keys.enc.json"
    private const val PREF_SYNC_META = "finmngr_sync_meta"
    private const val KEY_DB_REVISION = "db_revision"
    private const val KEY_PENDING_SYNC = "pending_batch_sync_json"
    private const val KEY_DEVICE_ID = "peer_device_id"
    private const val KEY_LAST_SHEET_SYNC_MS = "last_sheet_sync_at_ms"
    private const val KEY_FLUSHED_SYNC_IDS = "flushed_sync_ids_json"
    private const val KEY_LAST_AUTH_EMAIL = "last_auth_email"
    private const val MAX_FLUSHED_SYNC_IDS = 250
    private const val KEYSTORE_ALIAS = "finmngr_cache_aes_gcm_key"
    private const val ANDROID_KEYSTORE = "AndroidKeyStore"
    private val HEADER_MAGIC = byteArrayOf('F'.code.toByte(), 'M'.code.toByte(), 'G'.code.toByte(), 'C'.code.toByte(), 'M'.code.toByte(), '1'.code.toByte())
    private const val GCM_IV_LEN = 12
    private const val GCM_TAG_BITS = 128

    @JvmStatic
    fun readPendingSyncJson(context: Context): String? {
        return try {
            val raw = context.getSharedPreferences(PREF_SYNC_META, Context.MODE_PRIVATE)
                .getString(KEY_PENDING_SYNC, null)
            raw
        } catch (ex: Exception) {
            Log.w(TAG, "readPendingSyncJson failed: ${ex.message}")
            null
        }
    }

    @JvmStatic
    fun writePendingSyncJson(context: Context, json: String?) {
        try {
            context.getSharedPreferences(PREF_SYNC_META, Context.MODE_PRIVATE).edit {
                putString(KEY_PENDING_SYNC, json ?: "")
            }
        } catch (ex: Exception) {
            Log.w(TAG, "writePendingSyncJson failed: ${ex.message}")
        }
    }

    @JvmStatic
    fun readDbRevision(context: Context): String? {
        return try {
            context.getSharedPreferences(PREF_SYNC_META, Context.MODE_PRIVATE)
                .getString(KEY_DB_REVISION, null)
        } catch (_: Exception) {
            null
        }
    }

    @JvmStatic
    fun writeDbRevision(context: Context, revision: String?) {
        if (revision.isNullOrBlank()) return
        try {
            context.getSharedPreferences(PREF_SYNC_META, Context.MODE_PRIVATE).edit {
                putString(KEY_DB_REVISION, revision.trim())
            }
        } catch (ex: Exception) {
            Log.w(TAG, "writePendingSyncJson failed: ${ex.message}")
        }
    }

    @JvmStatic
    fun readLastAuthEmail(context: Context): String? {
        return try {
            context.getSharedPreferences(PREF_SYNC_META, Context.MODE_PRIVATE)
                .getString(KEY_LAST_AUTH_EMAIL, null)
                ?.trim()
                ?.takeIf { it.isNotEmpty() }
        } catch (_: Exception) {
            null
        }
    }

    @JvmStatic
    fun writeLastAuthEmail(context: Context, email: String?) {
        try {
            context.getSharedPreferences(PREF_SYNC_META, Context.MODE_PRIVATE).edit {
                putString(KEY_LAST_AUTH_EMAIL, email?.trim().orEmpty())
            }
        } catch (ex: Exception) {
            Log.w(TAG, "writePendingSyncJson failed: ${ex.message}")
        }
    }

    @JvmStatic
    fun clearAccountScopedCache(context: Context, accountEmail: String? = null) {
        try {
            File(context.filesDir, ENC_FILE_NAME).delete()
            File(context.filesDir, PLAIN_FILE_NAME).delete()
            cacheFileName(accountEmail)?.let {
                File(context.filesDir, it).delete()
                File(context.filesDir, it.replace(".enc.json", ".plain.json")).delete()
            }
            context.getSharedPreferences(PREF_SYNC_META, Context.MODE_PRIVATE).edit {
                remove(KEY_DB_REVISION)
                remove(KEY_PENDING_SYNC)
                remove(KEY_LAST_SHEET_SYNC_MS)
                remove(KEY_FLUSHED_SYNC_IDS)
            }
        } catch (ex: Exception) {
            Log.w(TAG, "writePendingSyncJson failed: ${ex.message}")
        }
    }

    @JvmStatic
    fun getOrCreateDeviceId(context: Context): String {
        val prefs = context.getSharedPreferences(PREF_SYNC_META, Context.MODE_PRIVATE)
        val existing = prefs.getString(KEY_DEVICE_ID, null)?.trim()
        if (!existing.isNullOrEmpty()) return existing
        val created = "android-" + UUID.randomUUID().toString()
        prefs.edit { putString(KEY_DEVICE_ID, created) }
        return created
    }

    @JvmStatic
    fun readWorkspaceResetAtMs(context: Context, accountEmail: String?): Long {
        val clean = accountEmail?.trim()?.lowercase()?.takeIf { it.isNotEmpty() } ?: return 0L
        return try {
            val key = "workspace_reset_${SyncProtocol.sha256Hex(clean).take(24)}"
            context.getSharedPreferences(PREF_SYNC_META, Context.MODE_PRIVATE).getLong(key, 0L)
        } catch (_: Exception) {
            0L
        }
    }

    @JvmStatic
    fun writeWorkspaceResetAtMs(context: Context, accountEmail: String?, timestampMs: Long) {
        val clean = accountEmail?.trim()?.lowercase()?.takeIf { it.isNotEmpty() } ?: return
        if (timestampMs <= 0L) return
        try {
            val key = "workspace_reset_${SyncProtocol.sha256Hex(clean).take(24)}"
            val compactedKey = "last_compacted_${SyncProtocol.sha256Hex(clean).take(24)}"
            context.getSharedPreferences(PREF_SYNC_META, Context.MODE_PRIVATE).edit {
                putLong(key, timestampMs)
                remove(compactedKey)
            }
        } catch (ex: Exception) {
            Log.w(TAG, "writePendingSyncJson failed: ${ex.message}")
        }
    }

    @JvmStatic
    fun readLastCompactedAtMs(context: Context, accountEmail: String?): Long {
        val clean = accountEmail?.trim()?.lowercase()?.takeIf { it.isNotEmpty() } ?: return 0L
        return try {
            val key = "last_compacted_${SyncProtocol.sha256Hex(clean).take(24)}"
            context.getSharedPreferences(PREF_SYNC_META, Context.MODE_PRIVATE).getLong(key, 0L)
        } catch (_: Exception) {
            0L
        }
    }

    @JvmStatic
    fun writeLastCompactedAtMs(context: Context, accountEmail: String?, timestampMs: Long) {
        val clean = accountEmail?.trim()?.lowercase()?.takeIf { it.isNotEmpty() } ?: return
        if (timestampMs <= 0L) return
        try {
            val key = "last_compacted_${SyncProtocol.sha256Hex(clean).take(24)}"
            context.getSharedPreferences(PREF_SYNC_META, Context.MODE_PRIVATE).edit {
                putLong(key, timestampMs)
            }
        } catch (ex: Exception) {
            Log.w(TAG, "writePendingSyncJson failed: ${ex.message}")
        }
    }

    @JvmStatic
    fun readLastDriveSyncMeta(context: Context, accountEmail: String?): Pair<String, String> {
        val clean = accountEmail?.trim()?.lowercase()?.takeIf { it.isNotEmpty() } ?: return "" to ""
        return try {
            val hash = SyncProtocol.sha256Hex(clean).take(24)
            val prefs = context.getSharedPreferences(PREF_SYNC_META, Context.MODE_PRIVATE)
            val modTime = prefs.getString("drive_mod_time_$hash", null).orEmpty()
            val digest = prefs.getString("drive_bundle_digest_$hash", null).orEmpty()
            modTime to digest
        } catch (_: Exception) {
            "" to ""
        }
    }

    @JvmStatic
    fun writeLastDriveSyncMeta(
        context: Context,
        accountEmail: String?,
        modifiedTime: String,
        bundleDigest: String
    ) {
        val clean = accountEmail?.trim()?.lowercase()?.takeIf { it.isNotEmpty() } ?: return
        try {
            val hash = SyncProtocol.sha256Hex(clean).take(24)
            context.getSharedPreferences(PREF_SYNC_META, Context.MODE_PRIVATE).edit {
                putString("drive_mod_time_$hash", modifiedTime)
                putString("drive_bundle_digest_$hash", bundleDigest)
            }
        } catch (ex: Exception) {
            Log.w(TAG, "writePendingSyncJson failed: ${ex.message}")
        }
    }

    @JvmStatic
    fun isDriveSyncEnabled(context: Context, accountEmail: String?): Boolean {
        val clean = accountEmail?.trim()?.lowercase()?.takeIf { it.isNotEmpty() } ?: return false
        if (com.samiy.financemanager.auth.GoogleAuthManager.AUTHORIZED_EMAIL.equals(clean, ignoreCase = true)) {
            return true
        }
        return try {
            val key = "drive_sync_enabled_${SyncProtocol.sha256Hex(clean).take(24)}"
            context.getSharedPreferences(PREF_SYNC_META, Context.MODE_PRIVATE).getBoolean(key, false)
        } catch (_: Exception) {
            false
        }
    }

    @JvmStatic
    fun setDriveSyncEnabled(context: Context, accountEmail: String?, enabled: Boolean) {
        val clean = accountEmail?.trim()?.lowercase()?.takeIf { it.isNotEmpty() } ?: return
        try {
            val key = "drive_sync_enabled_${SyncProtocol.sha256Hex(clean).take(24)}"
            context.getSharedPreferences(PREF_SYNC_META, Context.MODE_PRIVATE).edit {
                putBoolean(key, enabled)
            }
        } catch (ex: Exception) {
            Log.w(TAG, "writePendingSyncJson failed: ${ex.message}")
        }
    }

    @JvmStatic
    fun hasSeenUserGuide(context: Context, accountEmail: String?): Boolean {
        val clean = accountEmail?.trim()?.lowercase()?.takeIf { it.isNotEmpty() } ?: return false
        return try {
            val key = "user_guide_seen_${SyncProtocol.sha256Hex(clean).take(24)}"
            context.getSharedPreferences(PREF_SYNC_META, Context.MODE_PRIVATE).getBoolean(key, false)
        } catch (_: Exception) {
            false
        }
    }

    @JvmStatic
    fun markUserGuideSeen(context: Context, accountEmail: String?) {
        val clean = accountEmail?.trim()?.lowercase()?.takeIf { it.isNotEmpty() } ?: return
        try {
            val key = "user_guide_seen_${SyncProtocol.sha256Hex(clean).take(24)}"
            context.getSharedPreferences(PREF_SYNC_META, Context.MODE_PRIVATE).edit {
                putBoolean(key, true)
            }
        } catch (ex: Exception) {
            Log.w(TAG, "writePendingSyncJson failed: ${ex.message}")
        }
    }

    @JvmStatic
    fun readLastSheetSyncAtMs(context: Context): Long {
        return try {
            context.getSharedPreferences(PREF_SYNC_META, Context.MODE_PRIVATE)
                .getLong(KEY_LAST_SHEET_SYNC_MS, 0L)
        } catch (_: Exception) {
            0L
        }
    }

    @JvmStatic
    fun writeLastSheetSyncAtMs(context: Context, timestampMs: Long) {
        if (timestampMs <= 0L) return
        try {
            context.getSharedPreferences(PREF_SYNC_META, Context.MODE_PRIVATE).edit {
                putLong(KEY_LAST_SHEET_SYNC_MS, timestampMs)
            }
        } catch (ex: Exception) {
            Log.w(TAG, "writePendingSyncJson failed: ${ex.message}")
        }
    }

    @JvmStatic
    fun readFlushedSyncIds(context: Context): List<String> {
        return try {
            val raw = context.getSharedPreferences(PREF_SYNC_META, Context.MODE_PRIVATE)
                .getString(KEY_FLUSHED_SYNC_IDS, null)
            if (raw.isNullOrBlank()) emptyList()
            else FinanceCoreJson.decodeOrNull<List<String>>(raw) ?: emptyList()
        } catch (_: Exception) {
            emptyList()
        }
    }

    @JvmStatic
    @Synchronized
    fun appendFlushedSyncIds(context: Context, ids: Collection<String>) {
        if (ids.isEmpty()) return
        try {
            val merged = (readFlushedSyncIds(context) + ids)
                .filter { it.isNotBlank() }
                .distinct()
                .takeLast(MAX_FLUSHED_SYNC_IDS)
            val raw = FinanceCoreJson.encode(merged)
            context.getSharedPreferences(PREF_SYNC_META, Context.MODE_PRIVATE).edit {
                putString(KEY_FLUSHED_SYNC_IDS, raw)
            }
        } catch (ex: Exception) {
            Log.w(TAG, "writePendingSyncJson failed: ${ex.message}")
        }
    }

    internal fun pinFileName(accountEmail: String?): String? {
        val clean = accountEmail?.trim()?.lowercase()?.takeIf { it.isNotEmpty() } ?: return null
        return "pin_${SyncProtocol.sha256Hex(clean).take(24)}.enc.json"
    }

    @JvmStatic
    fun readPinCredential(context: Context, accountEmail: String?): PinCredential? {
        val scopedFileName = pinFileName(accountEmail) ?: return null
        readEncryptedText(context, scopedFileName)?.let { raw ->
            FinanceCoreJson.decodeOrNull<PinCredential>(raw)?.takeIf { it.isConfigured }?.let { return it }
        }
        val legacyFile = File(context.filesDir, PIN_ENC_FILE_NAME)
        val lastAuthEmail = readLastAuthEmail(context)
        if (legacyFile.exists() && lastAuthEmail != null && lastAuthEmail.equals(accountEmail?.trim(), ignoreCase = true)) {
            val rawLegacy = readEncryptedText(context, PIN_ENC_FILE_NAME)
            val parsedLegacy = rawLegacy?.let { FinanceCoreJson.decodeOrNull<PinCredential>(it) }?.takeIf { it.isConfigured }
            if (parsedLegacy != null) {
                writeEncryptedText(context, scopedFileName, FinanceCoreJson.encode(parsedLegacy))
                try {
                    legacyFile.delete()
                } catch (ex: Exception) {
            Log.w(TAG, "writePendingSyncJson failed: ${ex.message}")
        }
                return parsedLegacy
            }
        }
        return null
    }

    @JvmStatic
    fun writePinCredential(context: Context, accountEmail: String?, credential: PinCredential?) {
        val scopedFileName = pinFileName(accountEmail) ?: return
        if (credential == null || !credential.isConfigured) {
            try {
                File(context.filesDir, scopedFileName).delete()
            } catch (ex: Exception) {
            Log.w(TAG, "writePendingSyncJson failed: ${ex.message}")
        }
            return
        }
        writeEncryptedText(context, scopedFileName, FinanceCoreJson.encode(credential))
    }

    @JvmStatic
    fun readPeerKey(context: Context, deviceId: String): String? {
        if (deviceId.isBlank()) return null
        val raw = readEncryptedText(context, PEER_KEYS_ENC_FILE_NAME) ?: return null
        val obj = FinanceCoreJson.parseObjectOrNull(raw) ?: return null
        return FinanceCoreJson.str(obj, deviceId).ifBlank { null }
    }

    @JvmStatic
    @Synchronized
    fun savePeerKey(context: Context, deviceId: String, keyBase64: String) {
        if (deviceId.isBlank() || keyBase64.isBlank()) return
        val existingObj = readEncryptedText(context, PEER_KEYS_ENC_FILE_NAME)
            ?.let { FinanceCoreJson.parseObjectOrNull(it) }
        val updated = buildJsonObject {
            existingObj?.forEach { (k, v) ->
                if (k != deviceId) put(k, v)
            }
            put(deviceId, keyBase64)
        }
        writeEncryptedText(context, PEER_KEYS_ENC_FILE_NAME, updated.toString())
    }

    private fun getOrCreateSecretKey(): SecretKey {
        val ks = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existing = ks.getKey(KEYSTORE_ALIAS, null) as? SecretKey
        if (existing != null) return existing
        val gen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        gen.init(
            KeyGenParameterSpec.Builder(
                KEYSTORE_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build()
        )
        return gen.generateKey()
    }

    private fun decryptBytes(raw: ByteArray): String? {
        val minLen = HEADER_MAGIC.size + GCM_IV_LEN + 1
        if (raw.size < minLen) return null
        for (i in HEADER_MAGIC.indices) {
            if (raw[i] != HEADER_MAGIC[i]) return null
        }
        val ivStart = HEADER_MAGIC.size
        val cipherStart = ivStart + GCM_IV_LEN
        val iv = raw.copyOfRange(ivStart, cipherStart)
        val cipherBytes = raw.copyOfRange(cipherStart, raw.size)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, getOrCreateSecretKey(), GCMParameterSpec(GCM_TAG_BITS, iv))
        return String(cipher.doFinal(cipherBytes), StandardCharsets.UTF_8)
    }

    private fun readEncryptedText(context: Context, fileName: String): String? {
        val file = File(context.filesDir, fileName)
        if (!file.exists()) return null
        return try {
            decryptBytes(file.readBytes())
        } catch (e: Exception) {
            Log.w(TAG, "Failed reading $fileName: ${e.message}")
            null
        }
    }

    private fun writeEncryptedText(context: Context, fileName: String, text: String): Boolean {
        return try {
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.ENCRYPT_MODE, getOrCreateSecretKey())
            val iv = cipher.iv
            val cipherText = cipher.doFinal(text.toByteArray(StandardCharsets.UTF_8))
            val out = ByteArray(HEADER_MAGIC.size + iv.size + cipherText.size)
            System.arraycopy(HEADER_MAGIC, 0, out, 0, HEADER_MAGIC.size)
            System.arraycopy(iv, 0, out, HEADER_MAGIC.size, iv.size)
            System.arraycopy(cipherText, 0, out, HEADER_MAGIC.size + iv.size, cipherText.size)
            File(context.filesDir, fileName).writeBytes(out)
            true
        } catch (e: Exception) {
            Log.w(TAG, "Encrypted write failed for $fileName: ${e.message}")
            false
        }
    }

    internal fun cacheFileName(accountEmail: String?): String? {
        val clean = accountEmail?.trim()?.lowercase()?.takeIf { it.isNotEmpty() } ?: return null
        return "finance_cache_${SyncProtocol.sha256Hex(clean).take(24)}.enc.json"
    }

    @JvmStatic
    @JvmOverloads
    fun readCacheJson(context: Context, accountEmail: String? = readLastAuthEmail(context)): String? {
        val scopedEnc = cacheFileName(accountEmail) ?: return null
        val scopedPlain = scopedEnc.replace(".enc.json", ".plain.json")

        readEncryptedText(context, scopedEnc)?.let { return it }
        val scopedPlainFile = File(context.filesDir, scopedPlain)
        if (scopedPlainFile.exists()) {
            return try {
                val json = scopedPlainFile.readText(StandardCharsets.UTF_8)
                writeCacheJson(context, json, accountEmail)
                json
            } catch (e: Exception) {
                Log.w(TAG, "Failed reading scoped plaintext cache: ${e.message}")
                null
            }
        }

        // Legacy un-scoped cache migration: ONLY migrate if lastAuthEmail matches,
        // or (pre-v6.4 upgrade) for the primary authorized sheet account when lastAuthEmail was unset.
        val lastAuthEmail = readLastAuthEmail(context)
        val allowLegacyMigration = accountEmail != null && (
            (lastAuthEmail != null && lastAuthEmail.equals(accountEmail.trim(), ignoreCase = true)) ||
                (lastAuthEmail == null && accountEmail.trim().equals(com.samiy.financemanager.core.AppDefaults.DEFAULT_OWNER_EMAIL, ignoreCase = true))
            )
        if (allowLegacyMigration) {
            val legacyEnc = File(context.filesDir, ENC_FILE_NAME)
            val legacyPlain = File(context.filesDir, PLAIN_FILE_NAME)
            val legacyJson = readEncryptedText(context, ENC_FILE_NAME)
                ?: if (legacyPlain.exists()) runCatching { legacyPlain.readText(StandardCharsets.UTF_8) }.getOrNull() else null
            if (!legacyJson.isNullOrBlank()) {
                writeCacheJson(context, legacyJson, accountEmail)
                try { legacyEnc.delete() } catch (_: Exception) {}
                try { legacyPlain.delete() } catch (_: Exception) {}
                return legacyJson
            }
        }
        return null
    }

    @JvmStatic
    @JvmOverloads
    fun writeCacheJson(context: Context, json: String, accountEmail: String? = readLastAuthEmail(context)) {
        val scopedEnc = cacheFileName(accountEmail) ?: return
        val scopedPlain = scopedEnc.replace(".enc.json", ".plain.json")
        if (writeEncryptedText(context, scopedEnc, json)) {
            val plainFile = File(context.filesDir, scopedPlain)
            if (plainFile.exists()) plainFile.delete()
        } else {
            try {
                File(context.filesDir, scopedPlain).writeText(json, StandardCharsets.UTF_8)
            } catch (ex: Exception) {
            Log.w(TAG, "writePendingSyncJson failed: ${ex.message}")
        }
        }
    }
}
