package com.samiy.financemanager.data.local

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Log
import java.io.File
import java.nio.charset.StandardCharsets
import java.security.KeyStore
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
    private const val PREF_SYNC_META = "finmngr_sync_meta"
    private const val KEY_DB_REVISION = "db_revision"
    private const val KEY_PENDING_SYNC = "pending_batch_sync_json"
    private const val KEYSTORE_ALIAS = "finmngr_cache_aes_gcm_key"
    private const val ANDROID_KEYSTORE = "AndroidKeyStore"
    private val HEADER_MAGIC = byteArrayOf('F'.code.toByte(), 'M'.code.toByte(), 'G'.code.toByte(), 'C'.code.toByte(), 'M'.code.toByte(), '1'.code.toByte())
    private const val GCM_IV_LEN = 12
    private const val GCM_TAG_BITS = 128

    @JvmStatic
    fun readPendingSyncJson(context: Context): String? {
        return try {
            context.getSharedPreferences(PREF_SYNC_META, Context.MODE_PRIVATE)
                .getString(KEY_PENDING_SYNC, null)
        } catch (_: Exception) {
            null
        }
    }

    @JvmStatic
    fun writePendingSyncJson(context: Context, json: String?) {
        try {
            context.getSharedPreferences(PREF_SYNC_META, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_PENDING_SYNC, json ?: "")
                .apply()
        } catch (_: Exception) {}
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
            context.getSharedPreferences(PREF_SYNC_META, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_DB_REVISION, revision.trim())
                .apply()
        } catch (_: Exception) {}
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

    @JvmStatic
    fun readCacheJson(context: Context): String? {
        val encFile = File(context.filesDir, ENC_FILE_NAME)
        if (encFile.exists()) {
            try {
                val decrypted = decryptBytes(encFile.readBytes())
                if (decrypted != null) return decrypted
            } catch (e: Exception) {
                Log.w(TAG, "Failed reading encrypted cache (will refresh on sync): ${e.message}")
            }
        }
        val plainFile = File(context.filesDir, PLAIN_FILE_NAME)
        if (plainFile.exists()) {
            return try {
                val json = plainFile.readText(StandardCharsets.UTF_8)
                writeCacheJson(context, json)
                json
            } catch (e: Exception) {
                Log.w(TAG, "Failed reading plaintext cache: ${e.message}")
                null
            }
        }
        return null
    }

    @JvmStatic
    fun writeCacheJson(context: Context, json: String) {
        val encFile = File(context.filesDir, ENC_FILE_NAME)
        try {
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.ENCRYPT_MODE, getOrCreateSecretKey())
            val iv = cipher.iv
            val cipherText = cipher.doFinal(json.toByteArray(StandardCharsets.UTF_8))
            val out = ByteArray(HEADER_MAGIC.size + iv.size + cipherText.size)
            System.arraycopy(HEADER_MAGIC, 0, out, 0, HEADER_MAGIC.size)
            System.arraycopy(iv, 0, out, HEADER_MAGIC.size, iv.size)
            System.arraycopy(cipherText, 0, out, HEADER_MAGIC.size + iv.size, cipherText.size)
            encFile.writeBytes(out)
            val plainFile = File(context.filesDir, PLAIN_FILE_NAME)
            if (plainFile.exists()) plainFile.delete()
        } catch (e: Exception) {
            Log.w(TAG, "Encrypted write failed, falling back to plaintext: ${e.message}")
            try {
                File(context.filesDir, PLAIN_FILE_NAME).writeText(json, StandardCharsets.UTF_8)
            } catch (_: Exception) {}
        }
    }
}
