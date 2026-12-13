package com.example.nullvault

import com.example.nullvault.utils.EncryptedBackup
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.charset.StandardCharsets
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

class EncryptedBackupTest {
    private val payload = """{"format":"nullvault-backup-v1","accounts":[{"password":"päss·wörd ✓"}]}"""

    private fun passphrase() = "correct horse battery staple".toCharArray()

    @Test
    fun roundTripsUnicodePayload() {
        val container = EncryptedBackup.encrypt(payload, passphrase())
        assertEquals(payload, EncryptedBackup.decrypt(container, passphrase()))
    }

    @Test
    fun containerStartsWithMagicAndHidesPlaintext() {
        val container = EncryptedBackup.encrypt(payload, passphrase())
        assertArrayEquals("NVLTBAK1".toByteArray(StandardCharsets.US_ASCII), container.copyOfRange(0, 8))
        assertFalse(String(container, StandardCharsets.ISO_8859_1).contains("nullvault-backup-v1"))
    }

    @Test
    fun encryptingTwiceUsesFreshSaltAndIv() {
        val first = EncryptedBackup.encrypt(payload, passphrase())
        val second = EncryptedBackup.encrypt(payload, passphrase())
        assertNotEquals(first.toList(), second.toList())
    }

    @Test
    fun wrongPassphraseIsRejected() {
        val container = EncryptedBackup.encrypt(payload, passphrase())
        assertTrue(runCatching { EncryptedBackup.decrypt(container, "wrong passphrase!!".toCharArray()) }.isFailure)
    }

    @Test
    fun anyTamperedByteIsRejected() {
        val container = EncryptedBackup.encrypt(payload, passphrase())
        // Header (magic, iterations, salt, IV) is authenticated as AAD; ciphertext and tag by GCM.
        listOf(0, 9, 14, 30, 40, container.size / 2, container.lastIndex).forEach { index ->
            val tampered = container.copyOf().also { it[index] = (it[index].toInt() xor 0x01).toByte() }
            assertTrue("byte $index", runCatching { EncryptedBackup.decrypt(tampered, passphrase()) }.isFailure)
        }
    }

    @Test
    fun truncatedAndForeignFilesAreRejected() {
        val container = EncryptedBackup.encrypt(payload, passphrase())
        assertTrue(runCatching { EncryptedBackup.decrypt(container.copyOf(30), passphrase()) }.isFailure)
        assertTrue(runCatching { EncryptedBackup.decrypt(ByteArray(200) { 7 }, passphrase()) }.isFailure)
    }

    @Test
    fun shortPassphrasesAreRefused() {
        assertTrue(runCatching { EncryptedBackup.encrypt(payload, "short".toCharArray()) }.isFailure)
        val container = EncryptedBackup.encrypt(payload, passphrase())
        assertTrue(runCatching { EncryptedBackup.decrypt(container, "short".toCharArray()) }.isFailure)
    }

    @Test
    fun passphraseArraysAreWipedAfterUse() {
        val encryptPassphrase = passphrase()
        val container = EncryptedBackup.encrypt(payload, encryptPassphrase)
        assertTrue(encryptPassphrase.all { it == '\u0000' })
        val decryptPassphrase = passphrase()
        EncryptedBackup.decrypt(container, decryptPassphrase)
        assertTrue(decryptPassphrase.all { it == '\u0000' })
    }

    /** The hand-written PBKDF2 (kept for API 24-25) must match the JDK implementation exactly. */
    @Test
    fun handWrittenPbkdf2MatchesJdkImplementation() {
        val salt = ByteArray(16) { (it * 7 + 3).toByte() }
        listOf("correct horse battery staple", "ünïcødé passphrase ✓", "x".repeat(100)).forEach { secret ->
            listOf(1, 2, 1_000).forEach { iterations ->
                val ours = EncryptedBackup.deriveKey(secret.toCharArray(), salt, iterations).encoded
                val jdk = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                    .generateSecret(PBEKeySpec(secret.toCharArray(), salt, iterations, 256)).encoded
                assertArrayEquals("$secret / $iterations", jdk, ours)
            }
        }
    }
}
