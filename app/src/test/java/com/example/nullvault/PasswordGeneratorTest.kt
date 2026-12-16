package com.example.nullvault

import com.example.nullvault.utils.PasswordGenerator
import com.example.nullvault.utils.PasswordOptions
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PasswordGeneratorTest {
    private val upper = "ABCDEFGHJKLMNPQRSTUVWXYZ"
    private val lower = "abcdefghjkmnpqrstuvwxyz"
    private val digits = "23456789"
    private val symbols = "!@#$%^&*()-_=+[]{}"

    @Test
    fun honoursRequestedLength() {
        listOf(8, 20, 64, 128).forEach { length ->
            assertEquals(length, PasswordGenerator.generate(PasswordOptions(length = length)).length)
        }
    }

    @Test
    fun alwaysContainsEverySelectedCharacterType() {
        repeat(300) {
            val password = PasswordGenerator.generate(PasswordOptions(length = 8))
            assertTrue(password, password.any { it in upper })
            assertTrue(password, password.any { it in lower })
            assertTrue(password, password.any { it in digits })
            assertTrue(password, password.any { it in symbols })
        }
    }

    @Test
    fun usesOnlySelectedCharacterTypes() {
        repeat(100) {
            val password = PasswordGenerator.generate(PasswordOptions(length = 40, uppercase = false, symbols = false))
            assertTrue(password, password.all { it in lower || it in digits })
        }
    }

    @Test
    fun excludesLookAlikeCharacters() {
        val sample = (1..50).joinToString("") { PasswordGenerator.generate(PasswordOptions(length = 128)) }
        assertTrue(sample.none { it in "0O1lI" })
    }

    @Test
    fun rejectsInvalidOptions() {
        assertTrue(runCatching { PasswordGenerator.generate(PasswordOptions(length = 7)) }.isFailure)
        assertTrue(runCatching { PasswordGenerator.generate(PasswordOptions(length = 129)) }.isFailure)
        assertTrue(runCatching {
            PasswordGenerator.generate(PasswordOptions(uppercase = false, lowercase = false, numbers = false, symbols = false))
        }.isFailure)
    }

    @Test
    fun producesDifferentPasswords() {
        val generated = (1..200).map { PasswordGenerator.generate(PasswordOptions()) }.toSet()
        assertEquals(200, generated.size)
    }

    @Test
    fun onlyChosenSymbolsAreUsed() {
        repeat(50) {
            val password = PasswordGenerator.generate(PasswordOptions(length = 40, symbolSet = "@#"))
            assertTrue(password.filterNot(Char::isLetterOrDigit).all { it in "@#" })
            assertTrue(password.any { it in "@#" })
        }
        assertTrue(runCatching { PasswordGenerator.generate(PasswordOptions(symbolSet = "")) }.isFailure)
        assertEquals(20, PasswordGenerator.generate(PasswordOptions(symbols = false, symbolSet = "")).length)
    }

    @Test
    fun cleanSymbolsKeepsEachSymbolOnce() {
        assertEquals("@#!", PasswordOptions.cleanSymbols("a@ 1@#!é#"))
    }

    @Test
    fun ownTextIsAddedOnTopOfTheRandomCharacters() {
        repeat(50) {
            val password = PasswordGenerator.generate(PasswordOptions(length = 12, symbols = false), "my-text")
            assertTrue("my-text" in password)
            assertEquals(12 + 7, password.length)
        }
        assertEquals(12, PasswordGenerator.generate(PasswordOptions(length = 12), "").length)
    }
}
