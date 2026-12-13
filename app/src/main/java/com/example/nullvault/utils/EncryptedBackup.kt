package com.example.nullvault.utils

import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.charset.StandardCharsets
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.Mac
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

/** Versioned passphrase-encrypted backup container. The payload is never written to a temporary file. */
object EncryptedBackup {
    private val MAGIC = "NVLTBAK1".toByteArray(StandardCharsets.US_ASCII)
    private const val SALT_LENGTH = 16
    private const val IV_LENGTH = 12
    private const val ITERATIONS = 210_000
    private const val TAG_BITS = 128
    private const val MIN_PASSPHRASE_LENGTH = 12

    fun encrypt(plaintext: String, passphrase: CharArray): ByteArray {
        require(passphrase.size >= MIN_PASSPHRASE_LENGTH) { "Use a backup passphrase of at least 12 characters." }
        val salt = ByteArray(SALT_LENGTH).also(SecureRandom()::nextBytes)
        val iv = ByteArray(IV_LENGTH).also(SecureRandom()::nextBytes)
        val header = ByteBuffer.allocate(MAGIC.size + 4 + SALT_LENGTH + IV_LENGTH)
            .put(MAGIC)
            .putInt(ITERATIONS)
            .put(salt)
            .put(iv)
            .array()
        val plaintextBytes = plaintext.toByteArray(StandardCharsets.UTF_8)
        return try {
            val key = deriveKey(passphrase, salt, ITERATIONS)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(TAG_BITS, iv))
            cipher.updateAAD(header)
            ByteArrayOutputStream(header.size + plaintextBytes.size + 16).apply {
                write(header)
                write(cipher.doFinal(plaintextBytes))
            }.toByteArray()
        } finally {
            plaintextBytes.fill(0)
            passphrase.fill('\u0000')
        }
    }

    fun decrypt(container: ByteArray, passphrase: CharArray): String {
        val headerLength = MAGIC.size + 4 + SALT_LENGTH + IV_LENGTH
        try {
            require(passphrase.size >= MIN_PASSPHRASE_LENGTH) { "Backup passphrase must be at least 12 characters." }
            require(container.size >= headerLength + 16) { "Backup file is incomplete." }
            val input = ByteBuffer.wrap(container)
            val magic = ByteArray(MAGIC.size).also(input::get)
            require(magic.contentEquals(MAGIC)) { "This is not a supported NullVault encrypted backup." }
            val iterations = input.int
            require(iterations == ITERATIONS) { "This backup uses an unsupported security format." }
            val salt = ByteArray(SALT_LENGTH).also(input::get)
            val iv = ByteArray(IV_LENGTH).also(input::get)
            val header = container.copyOfRange(0, headerLength)
            val ciphertext = container.copyOfRange(headerLength, container.size)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, deriveKey(passphrase, salt, iterations), GCMParameterSpec(TAG_BITS, iv))
            cipher.updateAAD(header)
            val plaintext = cipher.doFinal(ciphertext)
            return try {
                String(plaintext, StandardCharsets.UTF_8)
            } finally {
                plaintext.fill(0)
            }
        } finally {
            passphrase.fill('\u0000')
        }
    }

    internal fun deriveKey(passphrase: CharArray, salt: ByteArray, iterations: Int): SecretKeySpec {
        val passwordBytes = String(passphrase).toByteArray(StandardCharsets.UTF_8)
        val mac = Mac.getInstance("HmacSHA256")
        mac.init(SecretKeySpec(passwordBytes, "HmacSHA256"))
        val blockInput = ByteBuffer.allocate(salt.size + 4).put(salt).putInt(1).array()
        return try {
            var u = mac.doFinal(blockInput)
            val derived = u.copyOf()
            repeat(iterations - 1) {
                u = mac.doFinal(u)
                for (index in derived.indices) derived[index] = (derived[index].toInt() xor u[index].toInt()).toByte()
            }
            SecretKeySpec(derived, "AES").also { derived.fill(0); u.fill(0) }
        } finally {
            passwordBytes.fill(0)
            blockInput.fill(0)
        }
    }
}
