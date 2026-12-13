package com.example.nullvault

import com.example.nullvault.data.model.Account
import com.example.nullvault.data.model.AutofillMatcher
import com.example.nullvault.data.model.ItemType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AutofillMatcherTest {
    private var nextId = 1L
    private fun login(service: String, url: String = "", favorite: Boolean = false, type: ItemType = ItemType.Login) =
        Account(nextId++, service, "", "user", "secret", url, "Other", "", favorite, 1, 1, itemType = type)

    private val github = login("GitHub", "https://github.com/login")
    private val githubWork = login("GitHub Work", "https://github.com", favorite = true)
    private val google = login("Google", "https://accounts.google.co.uk")
    private val instagram = login("Instagram")
    private val clash = login("Clash of Clans")
    private val evil = login("github", "https://github.com.evil.example")
    private val appLink = login("Bank", "androidapp://com.bank.mobile")
    private val note = login("GitHub recovery codes", type = ItemType.Note)
    private val all = listOf(github, githubWork, google, instagram, clash, evil, appLink, note)

    @Test
    fun browserMatchesBySiteAndPrefersFavorites() {
        val matches = AutofillMatcher.match(all, "com.android.chrome", "github.com")
        assertEquals(listOf(githubWork, github), matches)
    }

    @Test
    fun subdomainsShareTheirRegistrableDomain() {
        assertEquals(listOf(github, githubWork).toSet(), AutofillMatcher.match(all, "org.mozilla.firefox", "gist.github.com").toSet())
        assertEquals(listOf(google), AutofillMatcher.match(all, "com.android.chrome", "mail.google.co.uk"))
    }

    @Test
    fun lookalikeDomainsGetNothing() {
        // "github.com.evil.example" is a different site; the real GitHub login must not be offered.
        assertEquals(listOf(evil), AutofillMatcher.match(all, "com.android.chrome", "github.com.evil.example"))
        assertTrue(AutofillMatcher.match(all, "com.android.chrome", "githubb.com").isEmpty())
    }

    @Test
    fun appsMatchByServiceNameInPackage() {
        assertEquals(listOf(instagram), AutofillMatcher.match(all, "com.instagram.android", null))
        assertEquals(listOf(clash), AutofillMatcher.match(all, "com.supercell.clashofclans", null))
        assertTrue(AutofillMatcher.match(all, "com.example.calculator", null).isEmpty())
    }

    @Test
    fun appsMatchSavedSiteNamesAndAndroidAppLinks() {
        assertTrue(github in AutofillMatcher.match(all, "com.github.android", null))
        assertEquals(listOf(appLink), AutofillMatcher.match(all, "com.bank.mobile", null))
    }

    @Test
    fun onlyLoginsWithCredentialsAreOffered() {
        val empty = login("GitHub Empty", "https://github.com").copy(username = "", password = "")
        val matches = AutofillMatcher.match(all + empty, "com.android.chrome", "github.com")
        assertTrue(note !in matches && empty !in matches)
    }

    @Test
    fun baseDomain() {
        assertEquals("example.com", AutofillMatcher.baseDomain("a.b.example.com"))
        assertEquals("bbc.co.uk", AutofillMatcher.baseDomain("www.bbc.co.uk"))
        assertEquals("localhost", AutofillMatcher.baseDomain("localhost"))
    }
}
