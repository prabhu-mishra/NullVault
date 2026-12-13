package com.example.nullvault

import com.example.nullvault.data.model.Account
import com.example.nullvault.data.model.AccountFilters
import com.example.nullvault.data.model.CardNumbers
import com.example.nullvault.data.model.ItemType
import com.example.nullvault.data.model.filterAndSortAccounts
import com.example.nullvault.ui.screens.form.itemFieldsFor
import com.example.nullvault.utils.PasswordHealthAnalyzer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ItemTypesTest {
    private fun item(id: Long, type: ItemType, password: String = "") =
        Account(id, "Item $id", "", "user", password, "https://example.com", "Other", "", false, 1_000L, 1_000L, itemType = type)

    @Test
    fun unknownOrMissingTypeNamesLoadAsLogins() {
        assertEquals(ItemType.Login, ItemType.fromName(null))
        assertEquals(ItemType.Login, ItemType.fromName("Spaceship"))
        assertEquals(ItemType.Card, ItemType.fromName("Card"))
    }

    @Test
    fun luhnCheckAcceptsTestCardsAndRejectsTypos() {
        assertTrue(CardNumbers.isValid("4111 1111 1111 1111"))
        assertTrue(CardNumbers.isValid("5555555555554444"))
        assertTrue(CardNumbers.isValid("378282246310005"))
        assertFalse(CardNumbers.isValid("4111 1111 1111 1112"))
        assertFalse(CardNumbers.isValid("1234"))
        assertEquals("1111", CardNumbers.lastFour("4111 1111 1111 1111"))
        assertEquals("4111 1111 1111 1111", CardNumbers.formatted("4111111111111111"))
    }

    @Test
    fun expiryMustBeMonthSlashYear() {
        assertTrue(CardNumbers.isValidExpiry("08/29"))
        assertTrue(CardNumbers.isValidExpiry("12/30"))
        assertFalse(CardNumbers.isValidExpiry("13/29"))
        assertFalse(CardNumbers.isValidExpiry("8/29"))
        assertFalse(CardNumbers.isValidExpiry("08-29"))
    }

    @Test
    fun savingKeepsOnlyFieldsOfTheChosenType() {
        val messy = item(1, ItemType.Login, "secret").copy(
            totpSecret = "GEZDGNBVGY3TQOJQGEZDGNBVGY3TQOJQ", cardNumber = "4111", cardPin = "1234",
            wifiSecurity = "WEP", aiServiceTags = listOf("Claude Code")
        )
        val note = itemFieldsFor(ItemType.Note, messy)
        assertEquals(listOf("", "", "", "", "", ""), listOf(note.username, note.password, note.url, note.totpSecret, note.cardNumber, note.wifiSecurity))
        assertTrue(note.aiServiceTags.isEmpty())

        val wifi = itemFieldsFor(ItemType.Wifi, messy)
        assertEquals("secret", wifi.password)
        assertEquals("WEP", wifi.wifiSecurity)
        assertEquals("", wifi.username)

        val card = itemFieldsFor(ItemType.Card, messy)
        assertEquals("4111", card.cardNumber)
        assertEquals("", card.password)

        val login = itemFieldsFor(ItemType.Login, messy)
        assertEquals(messy.totpSecret, login.totpSecret)
        assertEquals(listOf("Claude Code"), login.aiServiceTags)
        assertEquals("", login.cardPin)
    }

    @Test
    fun filtersByItemType() {
        val items = listOf(item(1, ItemType.Login), item(2, ItemType.Card), item(3, ItemType.Note), item(4, ItemType.Card))
        assertEquals(setOf(2L, 4L), filterAndSortAccounts(items, AccountFilters(itemType = ItemType.Card)).map { it.id }.toSet())
        assertEquals(4, filterAndSortAccounts(items, AccountFilters()).size)
    }

    @Test
    fun healthChecksOnlyLoginsAndWifi() {
        val items = listOf(
            item(1, ItemType.Login, "password1"),
            item(2, ItemType.Wifi, "password1"),
            item(3, ItemType.Note, "password1"),
            item(4, ItemType.Card, "password1")
        )
        val report = PasswordHealthAnalyzer.analyze(items, now = 2_000L)
        assertEquals(2, report.totalChecked)
        assertEquals(setOf(1L, 2L), report.weakAccounts.map { it.id }.toSet())
        assertEquals(2, report.reusedCount)
    }
}
