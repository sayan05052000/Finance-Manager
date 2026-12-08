package com.samiy.financemanager.core

import kotlinx.serialization.Serializable
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

@Serializable
data class PinCredential(
    val hashBase64: SafeString = "",
    val saltBase64: SafeString = "",
    val updatedAtMs: SafeLong = 0L
) {
    val isConfigured: Boolean
        get() = hashBase64.isNotBlank() && saltBase64.isNotBlank()
}

/**
 * Shared PBKDF2-HMAC-SHA256 PIN verification and AES-256-GCM transport encryption
 * used identically by Android and Windows clients.
 */
object AppPinSecurity {
    private const val PBKDF2_ALGO = "PBKDF2WithHmacSHA256"
    private const val PIN_ITERATIONS = 65_536
    private const val PAIRING_ITERATIONS = 10_000
    private const val KEY_BITS = 256
    private const val SALT_BYTES = 16
    private const val GCM_IV_BYTES = 12
    private const val GCM_TAG_BITS = 128
    private val rng = SecureRandom()

    @JvmStatic
    fun isValidPinFormat(pin: String): Boolean {
        val trimmed = pin.trim()
        return trimmed.length in 4..8 && trimmed.all { it.isDigit() }
    }

    @JvmStatic
    @JvmOverloads
    fun createCredential(pin: String, nowMs: Long = System.currentTimeMillis()): PinCredential {
        val clean = pin.trim()
        require(isValidPinFormat(clean)) { "PIN must be 4 to 8 digits" }
        val salt = ByteArray(SALT_BYTES).also { rng.nextBytes(it) }
        val hash = pbkdf2(clean, salt, PIN_ITERATIONS)
        val enc = Base64.getEncoder()
        return PinCredential(
            hashBase64 = enc.encodeToString(hash),
            saltBase64 = enc.encodeToString(salt),
            updatedAtMs = nowMs
        )
    }

    @JvmStatic
    fun verifyPin(pin: String, credential: PinCredential?): Boolean {
        if (credential == null || !credential.isConfigured) return false
        val clean = pin.trim()
        if (!isValidPinFormat(clean)) return false
        return try {
            val dec = Base64.getDecoder()
            val salt = dec.decode(credential.saltBase64)
            val expected = dec.decode(credential.hashBase64)
            val actual = pbkdf2(clean, salt, PIN_ITERATIONS)
            MessageDigest.isEqual(expected, actual)
        } catch (_: Exception) {
            false
        }
    }

    @JvmStatic
    fun resolveNewer(local: PinCredential?, remote: PinCredential?): PinCredential? {
        val lOk = local != null && local.isConfigured
        val rOk = remote != null && remote.isConfigured
        return when {
            lOk && rOk -> if (remote!!.updatedAtMs > local!!.updatedAtMs) remote else local
            rOk -> remote
            lOk -> local
            else -> null
        }
    }

    @JvmStatic
    fun generatePairingCode(): String {
        val n = rng.nextInt(900_000) + 100_000
        return n.toString()
    }

    @JvmStatic
    fun generateSharedKeyBase64(): String {
        val key = ByteArray(32).also { rng.nextBytes(it) }
        return Base64.getEncoder().encodeToString(key)
    }

    @JvmStatic
    fun derivePairingKey(code: String, salt: ByteArray): ByteArray =
        pbkdf2(code.trim(), salt, PAIRING_ITERATIONS)

    @JvmStatic
    fun encryptAesGcm(keyBytes: ByteArray, plainBytes: ByteArray): ByteArray {
        require(keyBytes.size == 32) { "AES-256 key must be 32 bytes" }
        val iv = ByteArray(GCM_IV_BYTES).also { rng.nextBytes(it) }
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, SecretKeySpec(keyBytes, "AES"), GCMParameterSpec(GCM_TAG_BITS, iv))
        val encrypted = cipher.doFinal(plainBytes)
        return ByteArray(iv.size + encrypted.size).apply {
            System.arraycopy(iv, 0, this, 0, iv.size)
            System.arraycopy(encrypted, 0, this, iv.size, encrypted.size)
        }
    }

    @JvmStatic
    fun decryptAesGcm(keyBytes: ByteArray, combined: ByteArray): ByteArray? {
        if (keyBytes.size != 32 || combined.size <= GCM_IV_BYTES + 16) return null
        return try {
            val iv = combined.copyOfRange(0, GCM_IV_BYTES)
            val cipherText = combined.copyOfRange(GCM_IV_BYTES, combined.size)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, SecretKeySpec(keyBytes, "AES"), GCMParameterSpec(GCM_TAG_BITS, iv))
            cipher.doFinal(cipherText)
        } catch (_: Exception) {
            null
        }
    }

    private fun pbkdf2(secret: String, salt: ByteArray, iterations: Int): ByteArray {
        val spec = PBEKeySpec(secret.toCharArray(), salt, iterations, KEY_BITS)
        return SecretKeyFactory.getInstance(PBKDF2_ALGO).generateSecret(spec).encoded
    }
}
