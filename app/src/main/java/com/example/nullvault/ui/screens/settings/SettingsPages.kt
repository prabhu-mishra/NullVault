package com.example.nullvault.ui.screens.settings

import androidx.compose.ui.graphics.vector.ImageVector
import com.example.nullvault.ui.components.VaultIcons

/** The pages behind the Settings list. [name] is the navigation argument. */
enum class SettingsPage(val title: String, val icon: ImageVector) {
    Appearance("Appearance", VaultIcons.Palette),
    Security("Security and privacy", VaultIcons.Shield),
    Autofill("Autofill and clipboard", VaultIcons.Fill),
    Generator("Password generator", VaultIcons.Spark),
    Categories("Categories", VaultIcons.Folder),
    Backup("Backup and import", VaultIcons.History),
    About("About and reset", VaultIcons.Info);

    companion object {
        fun fromName(name: String?): SettingsPage? = entries.firstOrNull { it.name == name }
    }
}

/** One setting that search can find, by its title or by words describing it. */
data class SettingsEntry(val title: String, val page: SettingsPage, val words: String)

object SettingsSearch {
    val entries = listOf(
        SettingsEntry("Theme", SettingsPage.Appearance, "dark light system night mode"),
        SettingsEntry("Accent color", SettingsPage.Appearance, "colour red blue green appearance"),
        SettingsEntry("Glass effect", SettingsPage.Appearance, "transparent blur background style gradient"),
        SettingsEntry("Biometric or device unlock", SettingsPage.Security, "fingerprint face pin pattern password lock"),
        SettingsEntry("Auto-lock", SettingsPage.Security, "timeout lock minutes"),
        SettingsEntry("Hide app preview", SettingsPage.Security, "screenshot recent apps privacy"),
        SettingsEntry("How your vault is protected", SettingsPage.Security, "encryption aes keystore security"),
        SettingsEntry("Fill logins in other apps", SettingsPage.Autofill, "autofill browser service"),
        SettingsEntry("Clear copied passwords", SettingsPage.Autofill, "clipboard copy paste delay seconds"),
        SettingsEntry("Password generator", SettingsPage.Generator, "length numbers symbols letters uppercase lowercase"),
        SettingsEntry("Passphrase", SettingsPage.Generator, "words separator generator"),
        SettingsEntry("Categories", SettingsPage.Categories, "add rename delete folder group"),
        SettingsEntry("Back up now", SettingsPage.Backup, "create backup export save file passphrase"),
        SettingsEntry("Restore backup", SettingsPage.Backup, "import load file recover move device"),
        SettingsEntry("Backup reminder", SettingsPage.Backup, "remind days"),
        SettingsEntry("Import CSV", SettingsPage.Backup, "chrome firefox bitwarden keepass 1password lastpass"),
        SettingsEntry("Reset vault", SettingsPage.About, "delete erase everything remove all"),
        SettingsEntry("About NullVault", SettingsPage.About, "version software update release documentation help guide source github")
    )

    /** Every word typed must match somewhere; matches in the title come first. */
    fun find(query: String): List<SettingsEntry> {
        val words = query.lowercase().split(' ', '-').filter(String::isNotBlank)
        if (words.isEmpty()) return emptyList()
        return entries
            .filter { entry -> "${entry.title} ${entry.page.title} ${entry.words}".lowercase().let { text -> words.all { it in text } } }
            .sortedByDescending { entry -> words.count { it in entry.title.lowercase() } }
    }
}
