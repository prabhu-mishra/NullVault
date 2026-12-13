package com.example.nullvault

import com.example.nullvault.data.model.Account
import com.example.nullvault.data.model.PasswordHistory
import com.example.nullvault.data.model.PasswordHistoryEntry
import com.example.nullvault.utils.PasswordHealthAnalyzer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PasswordHistoryTest {
    private val day = 24L * 60 * 60 * 1000

    private fun account(password: String, passwordUpdatedAt: Long = 1_000L, history: List<PasswordHistoryEntry> = emptyList()) =
        Account(1, "Example", "", "user", password, "", "Other", "", false, 1_000L, 1_000L,
            passwordUpdatedAt = passwordUpdatedAt, passwordHistory = history)

    @Test
    fun newAccountStartsWithFreshTimestampAndNoHistory() {
        val saved = PasswordHistory.applyEdit(null, account("first"), now = 5_000L)
        assertEquals(5_000L, saved.passwordUpdatedAt)
        assertTrue(saved.passwordHistory.isEmpty())
    }

    @Test
    fun unchangedPasswordKeepsHistoryAndTimestamp() {
        val existing = account("same", passwordUpdatedAt = 2_000L, history = listOf(PasswordHistoryEntry("older", 1_500L)))
        // The form builds a fresh record without history; it must be carried over.
        val saved = PasswordHistory.applyEdit(existing, account("same").copy(nickname = "renamed"), now = 9_000L)
        assertEquals(2_000L, saved.passwordUpdatedAt)
        assertEquals(existing.passwordHistory, saved.passwordHistory)
        assertEquals("renamed", saved.nickname)
    }

    @Test
    fun changedPasswordPushesOldOneNewestFirst() {
        val existing = account("second", history = listOf(PasswordHistoryEntry("first", 1_500L)))
        val saved = PasswordHistory.applyEdit(existing, account("third"), now = 9_000L)
        assertEquals(9_000L, saved.passwordUpdatedAt)
        assertEquals(listOf(PasswordHistoryEntry("second", 9_000L), PasswordHistoryEntry("first", 1_500L)), saved.passwordHistory)
    }

    @Test
    fun historyIsCappedAndSkipsEmptyAndCurrentPasswords() {
        val long = (1..15).map { PasswordHistoryEntry("old$it", it.toLong()) }
        val capped = PasswordHistory.applyEdit(account("current", history = long), account("next"), now = 99L)
        assertEquals(PasswordHistory.MAX_ENTRIES, capped.passwordHistory.size)
        assertEquals("current", capped.passwordHistory.first().password)

        assertTrue(PasswordHistory.applyEdit(account(""), account("set now"), now = 5L).passwordHistory.isEmpty())

        // Switching back to an old password removes it from history instead of listing it twice.
        val reverted = PasswordHistory.applyEdit(account("b", history = listOf(PasswordHistoryEntry("a", 1L))), account("a"), now = 5L)
        assertEquals(listOf("b"), reverted.passwordHistory.map { it.password })
    }

    @Test
    fun passwordsOlderThanAYearAreFlagged() {
        val now = 1_000 * day
        val fresh = account("Str0ng-unique-pass-1", passwordUpdatedAt = now - 30 * day).copy(id = 1)
        val stale = account("Str0ng-unique-pass-2", passwordUpdatedAt = now - 400 * day).copy(id = 2)
        val empty = account("", passwordUpdatedAt = 0L).copy(id = 3)
        assertFalse(PasswordHealthAnalyzer.isOld(fresh, now))
        assertTrue(PasswordHealthAnalyzer.isOld(stale, now))
        assertFalse(PasswordHealthAnalyzer.isOld(empty, now))

        val report = PasswordHealthAnalyzer.analyze(listOf(fresh, stale), now)
        assertEquals(listOf(2L), report.oldAccounts.map { it.id })
        assertTrue(report.attentionAccounts.single { it.id == 2L }.reasons.any { "13 months" in it })
    }
}
