package com.example.nullvault

import com.example.nullvault.data.model.Account
import com.example.nullvault.data.model.AutofillMatcher
import com.example.nullvault.data.model.AutofillSave
import com.example.nullvault.data.model.AutofillSaveOutcome
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AutofillSaveTest {
    private val now = 1_800_000_000_000L
    private fun login(id: Long, service: String, url: String, username: String, password: String) =
        Account(id, service, "", username, password, url, "Personal", "", false, 1, 1)

    @Test
    fun addsNewWebsiteLoginThatMatchesNextTime() {
        val result = AutofillSave.apply(emptyList(), "org.mozilla.firefox", "www.accounts.example.co.uk", "Firefox", " me@x.com ", "pw-1", now)
        assertEquals(AutofillSaveOutcome.Added, result.outcome)
        val saved = result.accounts.single()
        assertEquals("example.co.uk", saved.service)
        assertEquals("https://accounts.example.co.uk", saved.url)
        assertEquals("me@x.com", saved.username)
        assertEquals(now, saved.passwordUpdatedAt)
        assertEquals(listOf(saved), AutofillMatcher.match(result.accounts, "org.mozilla.firefox", "login.example.co.uk"))
    }

    @Test
    fun addsNewAppLoginUnderAppLink() {
        val result = AutofillSave.apply(emptyList(), "com.chat.app", null, "Chat", "me", "pw", now)
        val saved = result.accounts.single()
        assertEquals("Chat", saved.service)
        assertEquals("androidapp://com.chat.app", saved.url)
        assertEquals(listOf(saved), AutofillMatcher.match(result.accounts, "com.chat.app", null))
    }

    @Test
    fun updatesPasswordOfSameUserAndKeepsHistory() {
        val existing = login(5, "Example", "https://example.com", "Me", "old")
        val other = login(6, "Example", "https://example.com", "someone-else", "theirs")
        val result = AutofillSave.apply(listOf(existing, other), "browser", "example.com", "", "me", "new", now)
        assertEquals(AutofillSaveOutcome.PasswordUpdated, result.outcome)
        val updated = result.accounts.first { it.id == 5L }
        assertEquals("new", updated.password)
        assertEquals("old", updated.passwordHistory.single().password)
        assertEquals(now, updated.passwordUpdatedAt)
        assertEquals(other, result.accounts.first { it.id == 6L })
    }

    @Test
    fun samePasswordChangesNothing() {
        val existing = listOf(login(5, "Example", "https://example.com", "me", "pw"))
        val result = AutofillSave.apply(existing, "browser", "example.com", "", "me", "pw", now)
        assertEquals(AutofillSaveOutcome.AlreadySaved, result.outcome)
        assertTrue(result.accounts === existing)
    }

    @Test
    fun lookalikeDomainGetsANewLoginInsteadOfOverwriting() {
        val real = login(5, "Example", "https://example.com", "me", "real")
        val result = AutofillSave.apply(listOf(real), "browser", "example.com.evil.io", "", "me", "phished", now)
        assertEquals(AutofillSaveOutcome.Added, result.outcome)
        assertEquals(real, result.accounts.first { it.id == 5L })
    }

    @Test
    fun newIdsAreUnique() {
        val existing = listOf(login(now + 10, "A", "https://a.com", "u", "p"))
        val result = AutofillSave.apply(existing, "browser", "b.com", "", "u", "p", now)
        assertEquals(2, result.accounts.map { it.id }.toSet().size)
    }
}
