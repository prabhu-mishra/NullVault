package com.example.nullvault

import com.example.nullvault.utils.Totp
import com.example.nullvault.utils.TotpAlgorithm
import com.example.nullvault.utils.TotpConfig
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TotpTest {
    private val sha1Seed = "12345678901234567890".toByteArray()
    private val sha256Seed = "12345678901234567890123456789012".toByteArray()
    private val sha512Seed = "1234567890123456789012345678901234567890123456789012345678901234".toByteArray()

    /** Test vectors from RFC 6238 Appendix B (8 digits, 30 s period). */
    @Test
    fun matchesRfc6238Vectors() {
        val vectors = listOf(
            59L to listOf("94287082", "46119246", "90693936"),
            1111111109L to listOf("07081804", "68084774", "25091201"),
            1111111111L to listOf("14050471", "67062674", "99943326"),
            1234567890L to listOf("89005924", "91819424", "93441116"),
            2000000000L to listOf("69279037", "90698825", "38618901"),
            20000000000L to listOf("65353130", "77737706", "47863826")
        )
        vectors.forEach { (seconds, expected) ->
            val time = seconds * 1_000L
            assertEquals(expected[0], Totp.generate(TotpConfig(sha1Seed, 8, 30, TotpAlgorithm.SHA1), time).code)
            assertEquals(expected[1], Totp.generate(TotpConfig(sha256Seed, 8, 30, TotpAlgorithm.SHA256), time).code)
            assertEquals(expected[2], Totp.generate(TotpConfig(sha512Seed, 8, 30, TotpAlgorithm.SHA512), time).code)
        }
    }

    @Test
    fun reportsSecondsRemainingInPeriod() {
        val config = TotpConfig(sha1Seed)
        assertEquals(30, Totp.generate(config, 60_000L).secondsRemaining)
        assertEquals(1, Totp.generate(config, 89_999L).secondsRemaining)
        assertEquals(6, Totp.generate(config, 59_000L).code.length)
    }

    @Test
    fun decodesBase32SetupKeysLeniently() {
        val expected = sha1Seed
        assertArrayEquals(expected, Totp.parse("GEZDGNBVGY3TQOJQGEZDGNBVGY3TQOJQ")!!.secret)
        assertArrayEquals(expected, Totp.parse("gezd gnbv gy3t qojq gezd gnbv gy3t qojq")!!.secret)
        assertArrayEquals(expected, Totp.parse("GEZD-GNBV-GY3T-QOJQ-GEZD-GNBV-GY3T-QOJQ")!!.secret)
    }

    @Test
    fun rejectsInvalidInput() {
        assertFalse(Totp.isValid(""))
        assertFalse(Totp.isValid("not a key!"))
        assertFalse(Totp.isValid("ABC"))
        assertFalse(Totp.isValid("otpauth://hotp/Example?secret=GEZDGNBVGY3TQOJQGEZDGNBVGY3TQOJQ&counter=1"))
        assertFalse(Totp.isValid("otpauth://totp/Example?issuer=NoSecret"))
        assertFalse(Totp.isValid("otpauth://totp/Example?secret=GEZDGNBVGY3TQOJQGEZDGNBVGY3TQOJQ&algorithm=MD5"))
        assertFalse(Totp.isValid("otpauth://totp/Example?secret=GEZDGNBVGY3TQOJQGEZDGNBVGY3TQOJQ&digits=4"))
    }

    @Test
    fun parsesOtpauthLinks() {
        val config = Totp.parse(
            "otpauth://totp/ACME%20Co:jane@example.com?secret=GEZDGNBVGY3TQOJQGEZDGNBVGY3TQOJQ&issuer=ACME%20Co&algorithm=SHA256&digits=8&period=60"
        )
        assertNotNull(config)
        config!!
        assertArrayEquals(sha1Seed, config.secret)
        assertEquals(TotpAlgorithm.SHA256, config.algorithm)
        assertEquals(8, config.digits)
        assertEquals(60, config.periodSeconds)
        assertEquals("ACME Co", config.issuer)
        assertEquals("jane@example.com", config.accountName)
    }

    @Test
    fun otpauthDefaultsMatchAuthenticatorApps() {
        val config = Totp.parse("otpauth://totp/Example?secret=GEZDGNBVGY3TQOJQGEZDGNBVGY3TQOJQ")!!
        assertEquals(6, config.digits)
        assertEquals(30, config.periodSeconds)
        assertEquals(TotpAlgorithm.SHA1, config.algorithm)
        assertTrue(Totp.isValid("OTPAUTH://TOTP/Example?SECRET=GEZDGNBVGY3TQOJQGEZDGNBVGY3TQOJQ"))
        assertNull(Totp.parse("otpauth://totp/Example?secret=GEZDGNBVGY3TQOJQGEZDGNBVGY3TQOJQ&period=0"))
    }
}
