package com.example.nullvault

import com.example.nullvault.utils.PassphraseGenerator
import com.example.nullvault.utils.PassphraseOptions
import com.example.nullvault.utils.PassphraseWords
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PassphraseGeneratorTest {
    @Test
    fun wordListIsLargeUniqueAndSimple() {
        val words = PassphraseWords.words
        assertTrue("size ${words.size}", words.size >= 1_000)
        assertEquals(words.size, words.toSet().size)
        assertTrue(words.all { it.length in 3..10 && it.all { c -> c in 'a'..'z' } })
    }

    @Test
    fun plainPassphraseUsesRequestedWordsAndSeparator() {
        repeat(100) {
            val phrase = PassphraseGenerator.generate(PassphraseOptions(wordCount = 6, separator = ".", capitalize = false, includeNumber = false))
            val parts = phrase.split(".")
            assertEquals(6, parts.size)
            assertTrue(phrase, parts.all { it in PassphraseWords.words })
        }
    }

    @Test
    fun capitalizationAndNumberAreApplied() {
        repeat(100) {
            val parts = PassphraseGenerator.generate(PassphraseOptions(wordCount = 4)).split("-")
            assertEquals(4, parts.size)
            assertTrue(parts.all { it.first().isUpperCase() })
            assertEquals(1, parts.count { it.last().isDigit() })
        }
    }

    @Test
    fun entropyMatchesWordListSize() {
        val bits = PassphraseGenerator.entropyBits(PassphraseOptions(wordCount = 5, includeNumber = false))
        assertEquals(5 * kotlin.math.log2(PassphraseWords.words.size.toDouble()), bits, 1e-9)
        assertTrue(bits > 50)
    }

    @Test
    fun rejectsInvalidOptions() {
        assertTrue(runCatching { PassphraseGenerator.generate(PassphraseOptions(wordCount = 2)) }.isFailure)
        assertTrue(runCatching { PassphraseGenerator.generate(PassphraseOptions(wordCount = 11)) }.isFailure)
        assertTrue(runCatching { PassphraseGenerator.generate(PassphraseOptions(separator = "--")) }.isFailure)
    }
}
