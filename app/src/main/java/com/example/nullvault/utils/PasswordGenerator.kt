package com.example.nullvault.utils

import java.security.SecureRandom

data class PasswordOptions(
    val length: Int = 20,
    val uppercase: Boolean = true,
    val lowercase: Boolean = true,
    val numbers: Boolean = true,
    val symbols: Boolean = true
) {
    fun validate() {
        require(length in 8..128) { "Password length must be between 8 and 128." }
        require(uppercase || lowercase || numbers || symbols) { "Select at least one character type." }
    }
}

object PasswordGenerator {
    private const val UPPERCASE = "ABCDEFGHJKLMNPQRSTUVWXYZ"
    private const val LOWERCASE = "abcdefghjkmnpqrstuvwxyz"
    private const val NUMBERS = "23456789"
    private const val SYMBOLS = "!@#$%^&*()-_=+[]{}"

    fun generate(options: PasswordOptions, secureRandom: SecureRandom = SecureRandom()): String {
        options.validate()
        val groups = buildList {
            if (options.uppercase) add(UPPERCASE)
            if (options.lowercase) add(LOWERCASE)
            if (options.numbers) add(NUMBERS)
            if (options.symbols) add(SYMBOLS)
        }
        val pool = groups.joinToString("")
        val chars = CharArray(options.length)
        groups.forEachIndexed { index, group -> chars[index] = group[secureRandom.nextInt(group.length)] }
        for (index in groups.size until chars.size) chars[index] = pool[secureRandom.nextInt(pool.length)]
        for (index in chars.lastIndex downTo 1) {
            val other = secureRandom.nextInt(index + 1)
            val temp = chars[index]
            chars[index] = chars[other]
            chars[other] = temp
        }
        return String(chars)
    }
}

data class PassphraseOptions(
    val wordCount: Int = 5,
    val separator: String = "-",
    val capitalize: Boolean = true,
    val includeNumber: Boolean = true
) {
    fun validate() {
        require(wordCount in MIN_WORDS..MAX_WORDS) { "Use between $MIN_WORDS and $MAX_WORDS words." }
        require(separator.length <= 1) { "Separator must be a single character or empty." }
    }

    companion object {
        const val MIN_WORDS = 3
        const val MAX_WORDS = 10
        val SEPARATORS = listOf("-", ".", "_", " ", "")
    }
}

object PassphraseGenerator {
    val wordListSize: Int get() = PassphraseWords.words.size

    fun generate(options: PassphraseOptions, secureRandom: SecureRandom = SecureRandom()): String {
        options.validate()
        val words = PassphraseWords.words
        val chosen = MutableList(options.wordCount) {
            val word = words[secureRandom.nextInt(words.size)]
            if (options.capitalize) word.replaceFirstChar(Char::uppercaseChar) else word
        }
        if (options.includeNumber) {
            val index = secureRandom.nextInt(chosen.size)
            chosen[index] = chosen[index] + secureRandom.nextInt(10)
        }
        return chosen.joinToString(options.separator)
    }

    /** Entropy in bits from the random choices alone (capitalization is predictable, so adds none). */
    fun entropyBits(options: PassphraseOptions): Double {
        var bits = options.wordCount * kotlin.math.log2(wordListSize.toDouble())
        if (options.includeNumber) bits += kotlin.math.log2(10.0 * options.wordCount)
        return bits
    }
}
