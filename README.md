# NullVault

NullVault is a local Android password manager for organizing service accounts in an encrypted, on-device vault. It is a personal portfolio project and has not received an independent security audit.

## Download NullVault

Android users can download the latest APK from [GitHub Releases](https://github.com/prabhu-mishra/NullVault/releases/latest) and install it on their device. Android may ask you to allow installation from your browser or file manager before the APK can be installed.

## Features

- Create, edit, view, favorite, and delete account records.
- Search accounts; organize them with categories, favorites, and sorting.
- Overview with account summaries and local password-strength/reuse indicators. It does not check breach databases.
- Local service and game icons with generic fallbacks; no runtime logo downloads.
- Light, Dark, and System appearance modes.
- Vault lock using Android biometric or device-credential authentication when available, with configurable auto-lock.
- Privacy controls for the app-switcher preview and clipboard cleanup.
- Passphrase-encrypted backup and restore through Android's system file picker.

## Screenshots

<details>
<summary>Overview</summary>

![NullVault Overview screen](screenshots/overView_Screen.png)

</details>

<details>
<summary>All Items</summary>

| All Items | All Items with accounts |
| --- | --- |
| ![All Items screen](screenshots/All_Items.png) | ![All Items with accounts](screenshots/All_ItemsInclude.png) |

</details>

<details>
<summary>Create New Account</summary>

![Create a new account](screenshots/Create_New_Account.png)

</details>

<details>
<summary>Passphrase Generator</summary>

![Passphrase Generator screen](screenshots/Passphrase_Generator.png)

</details>

<details>
<summary>Settings</summary>

| Settings | Settings, continued |
| --- | --- |
| ![Settings screen, first view](screenshots/Settings_1.png) | ![Settings screen, second view](screenshots/Settings_2.png) |

</details>

## Technology

- Kotlin 2.2.10 and Jetpack Compose, using Compose BOM 2026.02.01.
- Android Gradle Plugin 9.5.3 and Gradle Wrapper 9.9.2.
- Android SDK 37 for compile and target; minimum Android API 24.
- Java 25 Gradle daemon toolchain.
- AndroidX Activity Compose, Material 3, Biometric, Core SplashScreen, Fragment, and Lifecycle.

## Project layout

This is a single-module project. `app/src/main/java/com/example/nullvault/` contains the Kotlin application: `navigation` owns app routing and startup state, `data/model` defines vault records and account logic, `data/repository` handles persistence and encryption, `ui/screens` contains Compose screens, `ui/components` contains shared UI, `ui/theme` defines theme tokens, and `utils` contains security and platform helpers. Android resources and the manifest are in `app/src/main/res/` and `app/src/main/AndroidManifest.xml`. JVM tests are in `app/src/test/`, device tests in `app/src/androidTest/`, and debug-only test support in `app/src/debug/`. Dependency versions are catalogued in `gradle/libs.versions.toml`.

## Build

1. Install Android Studio with Android SDK 37 and a JDK 25 runtime for the configured Gradle daemon.
2. Clone the repository: `git clone <repository-url> NullVault`.
3. Open the cloned directory in Android Studio and allow Gradle sync to finish.
4. Build the debug APK from the project root:

   ```sh
   ./gradlew :app:assembleDebug
   ```

   The APK is written to `app/build/outputs/apk/debug/NullVault.apk`.

## Security and privacy

Account data is stored locally and encrypted with AES-GCM using an Android Keystore key. The in-app biometric/device-credential prompt gates access to the vault; it does not require biometric authorization for each encryption-key operation. Backup files use a separate passphrase-derived AES-GCM format. The app does not provide cloud sync. These implementation details are not a security guarantee: the project has not been professionally reviewed or independently audited. Do not use it as the sole protection for high-value credentials without your own security assessment and backups.

The source namespace is `com.example.nullvault`. The installed application ID remains `com.example.nullvauilt` so existing installations keep the same Android package identity and access to their app data. Do not change that ID without a tested migration plan. `SERVICE_ICON_ASSETS.md` documents bundled icon sources and brand-usage limitations.

## License

No license file is present. The repository owner should choose and add a license before public distribution; until then, assume the project is not licensed for reuse.
