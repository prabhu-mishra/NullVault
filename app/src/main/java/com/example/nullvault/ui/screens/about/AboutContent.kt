package com.example.nullvault.ui.screens.about

/** The pages behind the About screen. [name] is the navigation argument. */
enum class AboutPage(val title: String) {
    Updates("Software updates"),
    Releases("Releases"),
    Documentation("Documentation");

    companion object {
        fun fromName(name: String?): AboutPage? = entries.firstOrNull { it.name == name }
    }
}

/** Opened in the browser: NullVault itself has no internet permission. */
object ProjectLinks {
    const val DEVELOPER = "https://github.com/prabhu-mishra"
    const val SOURCE = "$DEVELOPER/NullVault"
    const val LATEST_RELEASE = "$SOURCE/releases/latest"
    const val ALL_RELEASES = "$SOURCE/releases"
    const val NEW_ISSUE = "$SOURCE/issues/new"
    const val README = "$SOURCE#readme"
}

data class Release(val version: String, val title: String, val changes: List<String>)

/** What changed in each version, newest first. The first one is the version being built. */
val releases = listOf(
    Release(
        "1.4", "Smoother moves",
        listOf(
            "Screens open and close with a short slide and fade, and tabs switch with a crossfade.",
            "Predictive back: on Android 14 and later, the back gesture shows where it will take you before you let go.",
            "A new app ID for F-Droid. Android installs 1.4 as a separate app, so move your vault with a backup from the old one."
        )
    ),
    Release(
        "1.3", "Make it yours",
        listOf(
            "Ten accent colors, and an optional glass effect with six styles.",
            "Settings are split into short pages, and you can search them.",
            "The Backup page shows your last backup, and Overview reminds you when it is out of date.",
            "Backups ask for the passphrase twice, so a typo can't lock you out.",
            "Password options right where you add an item: choose letters, numbers, symbols and your own text.",
            "This screen: updates, releases and a guide that works offline."
        )
    ),
    Release(
        "1.2", "A new look",
        listOf(
            "Redesigned in dark and light, with new icons and the Inter typeface.",
            "A new lock screen, item details and password generator.",
            "Better layout on tablets and in landscape.",
            "If an item can't be saved, the reason appears next to the Save button.",
            "Fixed the Discord logo, and a white strip behind the navigation buttons in the light theme."
        )
    ),
    Release(
        "1.1", "More than passwords",
        listOf(
            "Two-factor codes with a live countdown.",
            "Autofill for other apps and browsers on Android 8 and later.",
            "Secure notes, payment cards and Wi-Fi networks.",
            "Import from Chrome, Firefox, Bitwarden, KeePass, 1Password and LastPass.",
            "Password history, old-password warnings and passphrases.",
            "A Quick Settings tile to lock the vault, and launcher shortcuts."
        )
    ),
    Release(
        "1.0", "First release",
        listOf(
            "An encrypted vault stored on your device.",
            "Unlock with your fingerprint, face or screen lock.",
            "Encrypted backup and restore.",
            "Dark, light and system themes."
        )
    )
)

data class Guide(val title: String, val steps: List<String>)

/** The built-in guide. It has to match what the app does, so update it along with the features. */
val guides = listOf(
    Guide(
        "Getting started",
        listOf(
            "Tap + on Overview or All items, then choose Login, Secure note, Card or Wi-Fi.",
            "Fill in the details and tap Save.",
            "Turn on Settings > Security and privacy > Biometric or device unlock, so only you can open the vault.",
            "Make a backup once you have added your items."
        )
    ),
    Guide(
        "Generate a password",
        listOf(
            "While adding a login, open the generator below the password field.",
            "Choose letters, numbers and symbols, and set the length. You can also add your own text.",
            "Passphrase makes a password out of words, which is easier to type.",
            "To change what new passwords start with, open Settings > Password generator."
        )
    ),
    Guide(
        "Lock the vault",
        listOf(
            "Tap the lock at the top of Overview to lock it right away. This works even if unlock is off in Settings.",
            "With Biometric or device unlock on, auto-lock closes the vault after you leave the app. You choose how long it waits.",
            "You can also add the \"Lock NullVault\" tile to Quick Settings."
        )
    ),
    Guide(
        "Fill logins in other apps",
        listOf(
            "This needs Android 8 or later.",
            "Open Settings > Autofill and clipboard, and choose NullVault as your autofill service.",
            "Save the website with each login. NullVault offers a login only on the website it belongs to.",
            "Tap the suggestion on a sign-in page and confirm it's you."
        )
    ),
    Guide(
        "Two-factor codes",
        listOf(
            "On the website, choose to set up an authenticator app and copy the setup key.",
            "Edit the login in NullVault and paste the key or the otpauth:// link.",
            "The code and its countdown appear when you open the login.",
            "Codes depend on the clock, so keep your device's time set automatically."
        )
    ),
    Guide(
        "Back up and restore",
        listOf(
            "Open Settings > Backup and import, tap Back up and choose a passphrase of at least 12 characters.",
            "Nobody can recover that passphrase. Without it the backup can't be opened.",
            "Keep the file somewhere other than this device.",
            "Restore replaces everything in the vault with what is in the backup."
        )
    ),
    Guide(
        "Import from another app",
        listOf(
            "Export a CSV file from your old password manager or browser.",
            "Open Settings > Backup and import > Import CSV, and choose the file.",
            "Check the preview before you import. Duplicates are skipped.",
            "Delete the CSV file afterwards: it holds your passwords without any encryption."
        )
    ),
    Guide(
        "Your privacy",
        listOf(
            "NullVault has no internet permission, so it can't send your data anywhere.",
            "Items are encrypted with AES-GCM, using a key held by Android Keystore.",
            "Uninstalling the app deletes the vault. A backup is the only way to get it back.",
            "The app's security has not been independently reviewed."
        )
    )
)
