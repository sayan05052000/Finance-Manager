package com.samiy.financemanager.data.local

import android.content.Context
import android.util.Log
import androidx.security.crypto.EncryptedFile
import androidx.security.crypto.MasterKey
import java.io.File
import java.nio.charset.StandardCharsets

/**
 * Encrypts the local FinanceDatabase JSON cache using Android Keystore AES256-GCM.
 * Seamlessly migrates existing plaintext finance_cache.json and falls back gracefully
 * if Keystore is unavailable on a device.
 */
object EncryptedCacheHelper {
    private const val TAG = "EncryptedCacheHelper"
    private const val ENC_FILE_NAME = "finance_cache.enc.json"
    private const val PLAIN_FILE_NAME = "finance_cache.json"
    private const val PREF_SYNC_META = "finmngr_sync_meta"
    private const val KEY_DB_REVISION = "db_revision"
    private const val KEY_PENDING_SYNC = "pending_batch_sync_json"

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

    private fun buildEncryptedFile(context: Context, file: File): EncryptedFile {
        val masterKey = MasterKey.Builder(context)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()
        return EncryptedFile.Builder(
            context,
            file,
            masterKey,
            EncryptedFile.FileEncryptionScheme.AES256_GCM_HKDF_4KB
        ).build()
    }

    @JvmStatic
    fun readCacheJson(context: Context): String? {
        val encFile = File(context.filesDir, ENC_FILE_NAME)
        if (encFile.exists()) {
            try {
                return buildEncryptedFile(context, encFile).openFileInput().use {
                    it.readBytes().toString(StandardCharsets.UTF_8)
                }
            } catch (e: Exception) {
                Log.w(TAG, "Failed reading encrypted cache: ${e.message}")
            }
        }
        val plainFile = File(context.filesDir, PLAIN_FILE_NAME)
        if (plainFile.exists()) {
            return try {
                val json = plainFile.readText(StandardCharsets.UTF_8)
                // Migrate plaintext cache to encrypted storage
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
            if (encFile.exists()) encFile.delete()
            buildEncryptedFile(context, encFile).openFileOutput().use {
                it.write(json.toByteArray(StandardCharsets.UTF_8))
            }
            // Remove legacy plaintext cache once encrypted write succeeds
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
