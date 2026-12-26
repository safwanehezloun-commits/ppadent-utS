package com.example.util

import java.nio.ByteBuffer
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/**
 * Local password-encrypted backup codec using PBKDF2WithHmacSHA256 + random salt + random IV + AES-256-GCM.
 * Format: [8B magic "BTQENC01"][4B iterations][16B salt][12B iv][ciphertext + 16B GCM tag]
 */
object EncryptedBackupManager {
    private val MAGIC = "BTQENC01".toByteArray(Charsets.US_ASCII)
    private const val SALT_LEN = 16
    private const val IV_LEN = 12
    private const val TAG_BITS = 128
    private const val KEY_BITS = 256
    private const val DEFAULT_ITERATIONS = 120_000

    fun isEncryptedBackup(bytes: ByteArray): Boolean {
        if (bytes.size <= MAGIC.size + 4 + SALT_LEN + IV_LEN) return false
        return bytes.copyOfRange(0, MAGIC.size).contentEquals(MAGIC)
    }

    fun encrypt(plainUtf8: String, password: String): ByteArray {
        require(password.length >= 6) { "يجب أن تتكون كلمة المرور من 6 أحرف على الأقل." }
        val rng = SecureRandom()
        val salt = ByteArray(SALT_LEN).also { rng.nextBytes(it) }
        val iv = ByteArray(IV_LEN).also { rng.nextBytes(it) }
        val key = deriveKey(password, salt, DEFAULT_ITERATIONS)

        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(TAG_BITS, iv))
        val cipherBytes = cipher.doFinal(plainUtf8.toByteArray(Charsets.UTF_8))

        val out = ByteBuffer.allocate(MAGIC.size + 4 + SALT_LEN + IV_LEN + cipherBytes.size)
        out.put(MAGIC)
        out.putInt(DEFAULT_ITERATIONS)
        out.put(salt)
        out.put(iv)
        out.put(cipherBytes)
        return out.array()
    }

    fun decrypt(encryptedBytes: ByteArray, password: String): String {
        require(isEncryptedBackup(encryptedBytes)) { "ملف النسخة الاحتياطية غير صالح أو ليس مشفراً." }
        val buf = ByteBuffer.wrap(encryptedBytes)
        val header = ByteArray(MAGIC.size)
        buf.get(header)
        val iterations = buf.int
        require(iterations in 10_000..1_000_000) { "إعدادات التشفير في الملف غير صالحة." }
        val salt = ByteArray(SALT_LEN).also { buf.get(it) }
        val iv = ByteArray(IV_LEN).also { buf.get(it) }
        val cipherBytes = ByteArray(buf.remaining()).also { buf.get(it) }

        val key = deriveKey(password, salt, iterations)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(TAG_BITS, iv))
        val plain = cipher.doFinal(cipherBytes)
        return String(plain, Charsets.UTF_8)
    }

    private fun deriveKey(password: String, salt: ByteArray, iterations: Int): SecretKeySpec {
        val spec = PBEKeySpec(password.toCharArray(), salt, iterations, KEY_BITS)
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        val bytes = factory.generateSecret(spec).encoded
        return SecretKeySpec(bytes, "AES")
    }
}
