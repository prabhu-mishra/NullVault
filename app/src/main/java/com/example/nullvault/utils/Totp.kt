package com.example.nullvault.utils

import java.net.URLDecoder
import java.nio.ByteBuffer
import java.nio.charset.StandardCharsets
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

enum class TotpAlgorithm(val macName: String) {
    SHA1("HmacSHA1"),
    SHA256("HmacSHA256"),
    SHA512("HmacSHA512")
}

class TotpConfig(
    val secret: ByteArray,
    val digits: Int = 6,
    val periodSeconds: Int = 30,
    val algorithm: TotpAlgorithm = TotpAlgorithm.SHA1,
    val issuer: String? = null,
    val accountName: String? = null
)

data class TotpCode(val code: String, val secondsRemaining: Int, val periodSeconds: Int)

/** RFC 6238 time-based one-time passwords. Pure JVM code so it can be unit-tested directly. */
object Totp {
    private const val BASE32_ALPHABET = "ABCDEFGHIJKLMNOPQRSTUVWXYZ234567"

    /** Accepts a Base32 setup key (spaces/dashes allowed) or an `otpauth://totp/...` link. Returns null if invalid. */
    fun parse(input: String): TotpConfig? {
        val trimmed = input.trim()
        if (trimmed.isEmpty()) return null
        return if (trimmed.startsWith("otpauth://", ignoreCase = true)) parseUri(trimmed) else {
            decodeBase32(trimmed)?.let { TotpConfig(it) }
        }
    }

    fun isValid(input: String): Boolean = parse(input) != null

    fun generate(config: TotpConfig, nowMillis: Long = System.currentTimeMillis()): TotpCode {
        val seconds = Math.floorDiv(nowMillis, 1_000L)
        val counter = Math.floorDiv(seconds, config.periodSeconds.toLong())
        val code = hotp(config.secret, counter, config.digits, config.algorithm)
        val remaining = config.periodSeconds - Math.floorMod(seconds, config.periodSeconds.toLong()).toInt()
        return TotpCode(code, remaining, config.periodSeconds)
    }

    internal fun hotp(secret: ByteArray, counter: Long, digits: Int, algorithm: TotpAlgorithm): String {
        val mac = Mac.getInstance(algorithm.macName)
        mac.init(SecretKeySpec(secret, algorithm.macName))
        val hash = mac.doFinal(ByteBuffer.allocate(8).putLong(counter).array())
        val offset = hash.last().toInt() and 0x0F
        val binary = ((hash[offset].toInt() and 0x7F) shl 24) or
            ((hash[offset + 1].toInt() and 0xFF) shl 16) or
            ((hash[offset + 2].toInt() and 0xFF) shl 8) or
            (hash[offset + 3].toInt() and 0xFF)
        var modulus = 1L
        repeat(digits) { modulus *= 10 }
        return (binary % modulus).toString().padStart(digits, '0')
    }

    internal fun decodeBase32(input: String): ByteArray? {
        val clean = input.filterNot { it.isWhitespace() || it == '-' }.trimEnd('=').uppercase()
        if (clean.isEmpty()) return null
        val output = java.io.ByteArrayOutputStream(clean.length * 5 / 8)
        var buffer = 0
        var bits = 0
        for (char in clean) {
            val value = BASE32_ALPHABET.indexOf(char)
            if (value < 0) return null
            buffer = (buffer shl 5) or value
            bits += 5
            if (bits >= 8) {
                output.write((buffer shr (bits - 8)) and 0xFF)
                bits -= 8
            }
        }
        // Shorter than 80 bits is not a real authenticator secret; most likely a typo.
        return output.toByteArray().takeIf { it.size >= 10 }
    }

    private fun parseUri(uri: String): TotpConfig? {
        val afterScheme = uri.substringAfter("://")
        val type = afterScheme.substringBefore('/').lowercase()
        if (type != "totp") return null
        val label = decode(afterScheme.substringAfter('/', "").substringBefore('?'))
        val params = afterScheme.substringAfter('?', "")
            .split('&')
            .filter { it.contains('=') }
            .associate { decode(it.substringBefore('=')).lowercase() to decode(it.substringAfter('=')) }
        val secret = params["secret"]?.let(::decodeBase32) ?: return null
        val digits = params["digits"]?.toIntOrNull() ?: 6
        val period = params["period"]?.toIntOrNull() ?: 30
        val algorithm = when (params["algorithm"]?.uppercase()) {
            null, "SHA1" -> TotpAlgorithm.SHA1
            "SHA256" -> TotpAlgorithm.SHA256
            "SHA512" -> TotpAlgorithm.SHA512
            else -> return null
        }
        if (digits !in 6..8 || period !in 1..300) return null
        val labelIssuer = label.substringBefore(':', "").takeIf { label.contains(':') }
        return TotpConfig(
            secret = secret,
            digits = digits,
            periodSeconds = period,
            algorithm = algorithm,
            issuer = params["issuer"]?.takeIf(String::isNotBlank) ?: labelIssuer?.trim(),
            accountName = label.substringAfter(':').trim().takeIf(String::isNotBlank)
        )
    }

    private fun decode(value: String): String =
        runCatching { URLDecoder.decode(value.replace("+", "%2B"), StandardCharsets.UTF_8.name()) }.getOrDefault(value)
}
