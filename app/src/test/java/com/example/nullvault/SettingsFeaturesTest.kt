package com.example.nullvault

import androidx.compose.ui.graphics.Color
import com.example.nullvault.data.model.Account
import com.example.nullvault.data.model.BackupStatus
import com.example.nullvault.ui.screens.settings.SettingsPage
import com.example.nullvault.ui.screens.settings.SettingsSearch
import com.example.nullvault.ui.theme.AccentColor
import com.example.nullvault.ui.theme.VaultDark
import com.example.nullvault.ui.theme.VaultLight
import com.example.nullvault.ui.theme.VaultSurface
import com.example.nullvault.ui.theme.accentFill
import com.example.nullvault.ui.theme.contrast
import com.example.nullvault.ui.theme.GlassStyle
import com.example.nullvault.ui.theme.glassColors
import com.example.nullvault.ui.theme.glassGrounds
import com.example.nullvault.ui.theme.vaultColors
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.TimeUnit

class SettingsFeaturesTest {
    @Test
    fun everyAccentStaysReadable() {
        AccentColor.entries.forEach { accent ->
            listOf(
                "on dark card" to contrast(accent.onDark, VaultSurface),
                "dark button text" to contrast(VaultDark, accent.onDark),
                "on light background" to contrast(accent.onLight, VaultLight),
                "light button text" to contrast(Color.White, accent.onLight)
            ).forEach { (where, value) -> assertTrue("$accent $where: $value", value >= 4.5f) }
            listOf(true, false).forEach { dark ->
                val scheme = vaultColors(dark, accent)
                assertTrue("$accent container", contrast(scheme.onPrimaryContainer, scheme.primaryContainer) >= 4.5f)
            }
        }
    }

    @Test
    fun glassStaysReadableInEveryCombination() {
        for (style in GlassStyle.entries) for (accent in AccentColor.entries) for (dark in listOf(true, false)) {
            val scheme = glassColors(vaultColors(dark, accent), style, dark, accent)
            val texts = mapOf("text" to scheme.onSurface, "muted" to scheme.onSurfaceVariant, "accent" to scheme.primary, "error" to scheme.error)
            val grounds = glassGrounds(scheme, style, dark, accent) + scheme.surfaceContainerHigh
            texts.forEach { (name, color) ->
                val worst = grounds.minOf { contrast(color, it) }
                assertTrue("$style $accent dark=$dark $name: $worst", worst >= 4.5f)
            }
            assertTrue("$style $accent dark=$dark button", contrast(scheme.onPrimary, scheme.accentFill) >= 4.5f)
        }
    }

    @Test
    fun unknownAccentFallsBackToRed() {
        assertEquals(AccentColor.Red, AccentColor.fromName(null))
        assertEquals(AccentColor.Red, AccentColor.fromName("gone"))
        assertEquals(AccentColor.Teal, AccentColor.fromName("Teal"))
    }

    private val day = TimeUnit.DAYS.toMillis(1)
    private val now = 1_000 * day
    private fun item(changed: Long) = Account(id = 1, service = "a", nickname = "", username = "", password = "", url = "", category = "", notes = "", favorite = false, createdAt = changed, updatedAt = changed)
    private fun due(accounts: List<Account>, last: Long, days: Int = 30, snoozed: Long = 0) =
        BackupStatus.reminderDue(accounts, last, days, snoozed, now)

    @Test
    fun backupReminder() {
        assertFalse("empty vault", due(emptyList(), 0))
        assertTrue("never backed up", due(listOf(item(now)), 0))
        assertFalse("turned off", due(listOf(item(now)), 0, days = 0))
        assertFalse("snoozed", due(listOf(item(now)), 0, snoozed = now + 1))
        assertTrue("old and behind", due(listOf(item(now - day)), now - 30 * day))
        assertFalse("old but nothing changed", due(listOf(item(now - 50 * day)), now - 40 * day))
        assertFalse("recent", due(listOf(item(now)), now - 29 * day))
    }

    @Test
    fun settingsSearch() {
        assertEquals(SettingsPage.Security, SettingsSearch.find("finger").first().page)
        assertEquals("Auto-lock", SettingsSearch.find("auto lock").first().title)
        assertEquals("Accent color", SettingsSearch.find("COLOR").first().title)
        assertTrue(SettingsSearch.find("  ").isEmpty())
        assertTrue(SettingsSearch.find("zzz").isEmpty())
        assertEquals("every page can be found", SettingsPage.entries.toSet(), SettingsSearch.entries.map { it.page }.toSet())
    }
}
