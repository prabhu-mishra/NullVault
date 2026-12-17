# NullVault

NullVault is a local Android password manager for organizing service accounts in an encrypted, on-device vault. It is a personal portfolio project and has not received an independent security audit.

**Website:** [prabhu-mishra.github.io/NullVault](https://prabhu-mishra.github.io/NullVault/)

## Download NullVault

Android users can download the latest APK from [GitHub Releases](https://github.com/prabhu-mishra/NullVault/releases/latest) and install it on their device. Android may ask you to allow installation from your browser or file manager before the APK can be installed.

To get updates automatically, add NullVault to [Obtainium](https://github.com/ImranR98/Obtainium), which installs and updates apps straight from their GitHub releases:

[<img src="https://raw.githubusercontent.com/ImranR98/Obtainium/main/assets/graphics/badge_obtainium.png" alt="Get it on Obtainium" height="54">](https://apps.obtainium.imranr.dev/redirect?r=obtainium://add/https://github.com/prabhu-mishra/NullVault)

Version 1.4 has a new app ID, so Android installs it next to 1.3 and earlier instead of updating them. To move your vault, make a backup in the old app (Settings > Backup and import), restore it in the new one, then uninstall the old app.

## Features

- Store logins, secure notes, payment cards, and Wi-Fi networks; create, edit, view, favorite, and delete them.
- Search items; organize them with categories, item-type filters, favorites, and sorting.
- Two-factor (TOTP) codes: save an authenticator setup key or `otpauth://` link and see the live code with a countdown.
- Password history: the last 10 passwords of each login, with reveal and copy.
- Overview with item summaries and local password-health indicators: weak, reused, and not changed for over a year. It does not check breach databases.
- Password and passphrase generator (word-based passphrases with an entropy estimate); your last choice of mode and options is remembered.
- Android autofill service (Android 8+): fills matching logins in apps and browsers after device authentication, and offers to save new logins or updated passwords.
- Import CSV exports from Chrome/Edge/Brave, Firefox, Bitwarden, KeePass(XC), 1Password, and LastPass (including LastPass cards, Wi-Fi networks, and secure notes).
- Local service and game icons with generic fallbacks; no runtime logo downloads.
- Light, Dark, and System appearance modes, ten accent colors, and an optional glass effect with six styles.
- Searchable settings, split into short pages.
- About screen with release notes, a built-in offline guide, and a link to the latest release. The app has no internet permission, so it never checks for updates by itself.
- Vault lock using Android biometric or device-credential authentication when available, with configurable auto-lock, a Quick Settings "Lock NullVault" tile, and launcher shortcuts (Search vault, Add item, Generate password).
- Privacy controls for the app-switcher preview and clipboard cleanup. Copied secrets are marked sensitive so Android 13+ hides them in the clipboard preview.
- Passphrase-encrypted backup and restore through Android's system file picker, with a reminder when the last backup is out of date.

## Screenshots

The items shown are demo data.

| Overview | All items | Item details | Generator |
| :---: | :---: | :---: | :---: |
| <img src="screenshots/overview.png" alt="Overview with password health and favorites" width="200"> | <img src="screenshots/all_items.png" alt="All items with search and filters" width="200"> | <img src="screenshots/item_details.png" alt="Login details with a two-factor code" width="200"> | <img src="screenshots/generator.png" alt="Password generator options" width="200"> |

| Glass effect | Light theme | Settings | About |
| :---: | :---: | :---: | :---: |
| <img src="screenshots/appearance_glass.png" alt="Accent colors and glass styles" width="200"> | <img src="screenshots/all_items_light.png" alt="All items in the light theme" width="200"> | <img src="screenshots/settings.png" alt="Settings list" width="200"> | <img src="screenshots/about.png" alt="About screen with updates, releases and documentation" width="200"> |

## Technology

- Kotlin 2.2.10 and Jetpack Compose, using Compose BOM 2026.02.01.
- Android Gradle Plugin 9.5.3 and Gradle Wrapper 9.9.3.
- Android SDK 37 for compile and target; minimum Android API 24.
- Java 25 Gradle daemon toolchain.
- AndroidX Activity Compose, Material 3, Navigation Compose 2.10.2, Lifecycle ViewModel Compose, Biometric, Core SplashScreen, and Fragment.

## Project layout

This is a single-module project. `app/src/main/java/com/example/nullvault/` contains the Kotlin application: `navigation` holds `VaultViewModel` (vault state, locking, settings, backup and import) and the Navigation Compose host, `autofill` contains the autofill service, `data/model` defines vault records and pure logic (filters, password history, CSV import, autofill matching), `data/repository` handles persistence and encryption, `ui/screens` contains Compose screens, `ui/components` contains shared UI, `ui/theme` defines theme tokens, and `utils` contains security and platform helpers. Android resources and the manifest are in `app/src/main/res/` and `app/src/main/AndroidManifest.xml`. JVM tests are in `app/src/test/`, device tests in `app/src/androidTest/`, and debug-only test support in `app/src/debug/`. Dependency versions are catalogued in `gradle/libs.versions.toml`.

## Build

1. Install Android Studio with Android SDK 37 and a JDK 25 runtime for the configured Gradle daemon.
2. Clone the repository: `git clone <repository-url> NullVault`.
3. Open the cloned directory in Android Studio and allow Gradle sync to finish.
4. Build the debug APK from the project root:

   ```sh
   ./gradlew :app:assembleDebug
   ```

   The APK is written to `app/build/outputs/apk/debug/NullVault.apk`.

5. Run the unit tests and lint:

   ```sh
   ./gradlew :app:testDebugUnitTest :app:lintDebug
   ```

   GitHub Actions runs the same checks and builds the APK on every push to `main` and on pull requests.

6. To build a signed release APK, create `signing.properties` in the project root (git ignores it) with `storeFile`, `storePassword`, `keyAlias` and `keyPassword`, then run:

   ```sh
   ./gradlew :app:assembleRelease
   ```

   Without that file the release APK is left unsigned.

### Testing next to an installed copy

A debug build cannot update a copy signed with a different key, and uninstalling that copy deletes its vault. To test without touching an installed NullVault, build a copy with its own application ID (`io.github.prabhu_mishra.nullvault.dev`) that installs alongside it:

```sh
./gradlew :app:assembleDebug -PsideBySide
adb install -r app/build/outputs/apk/debug/NullVault.apk
```

## Security and privacy

Account data is stored locally and encrypted with AES-GCM using an Android Keystore key. The in-app biometric/device-credential prompt gates access to the vault; it does not require biometric authorization for each encryption-key operation. Backup files use a separate passphrase-derived AES-GCM format. The autofill service releases credentials only after Android device authentication, and only offers logins whose saved website matches the requesting site's registrable domain (or, for apps, whose name matches the app). The app does not provide cloud sync. These implementation details are not a security guarantee: the project has not been professionally reviewed or independently audited. Do not use it as the sole protection for high-value credentials without your own security assessment and backups.

The source namespace is `com.example.nullvault` and the application ID is `io.github.prabhu_mishra.nullvault`. Versions up to 1.3.0 used the ID `com.example.nullvauilt`, so Android installs 1.4 as a separate app. To move a vault, make a backup in the old app (Settings > Backup and import) and restore it in the new one, then uninstall the old app. `SERVICE_ICON_ASSETS.md` documents bundled icon sources and brand-usage limitations.

## License

NullVault is licensed under the GNU General Public License v3.0. See [LICENSE](LICENSE).

The bundled Inter typeface is licensed under the SIL Open Font License 1.1. See [licenses/Inter-OFL.txt](licenses/Inter-OFL.txt).
