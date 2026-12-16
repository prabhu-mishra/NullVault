package com.example.nullvault.ui.screens.settings

import android.net.Uri
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.nullvault.BuildConfig
import com.example.nullvault.data.model.Account
import com.example.nullvault.data.repository.ThemeMode
import com.example.nullvault.ui.components.ChoiceDialog
import com.example.nullvault.ui.components.ConnectedRows
import com.example.nullvault.ui.components.FootNote
import com.example.nullvault.ui.components.GroupTitle
import com.example.nullvault.ui.components.OptionSwitch
import com.example.nullvault.ui.components.PickerField
import com.example.nullvault.ui.components.RowIconButton
import com.example.nullvault.ui.components.RowValue
import com.example.nullvault.ui.components.ScreenHeader
import com.example.nullvault.ui.components.SegmentedTabs
import com.example.nullvault.ui.components.SwitchRow
import com.example.nullvault.ui.components.VaultIcons
import com.example.nullvault.ui.components.VaultRow
import com.example.nullvault.ui.components.VaultTextField
import com.example.nullvault.ui.theme.VaultMuted
import com.example.nullvault.utils.PasswordOptions

@Composable
fun SettingsScreen(
    themeMode: ThemeMode,
    autoLockMinutes: Int,
    biometricEnabled: Boolean,
    biometricAvailable: Boolean,
    biometricsEnrolled: Boolean,
    clipboardCleanupEnabled: Boolean,
    clipboardTimeoutSeconds: Int,
    hideInRecents: Boolean,
    passwordOptions: PasswordOptions,
    categories: List<String>,
    accounts: List<Account>,
    onThemeChange: (ThemeMode) -> Unit,
    onAutoLockChange: (Int) -> Unit,
    onBiometricChange: (Boolean) -> Unit,
    onOpenDeviceSecuritySettings: () -> Unit,
    onClipboardCleanupChange: (Boolean) -> Unit,
    onClipboardTimeoutChange: (Int) -> Unit,
    onHideInRecentsChange: (Boolean) -> Unit,
    onPasswordOptionsChange: (PasswordOptions) -> Unit,
    onAddCategory: (String) -> Unit,
    onRenameCategory: (String, String) -> Unit,
    onDeleteCategory: (String, String) -> Unit,
    onResetVault: () -> Unit,
    restoreUri: Uri?,
    onExportBackup: (CharArray) -> Unit,
    onPickRestoreBackup: () -> Unit,
    onImportCsv: () -> Unit,
    autofillSupported: Boolean,
    autofillEnabled: Boolean,
    onSetupAutofill: () -> Unit,
    onRestoreBackup: (Uri, CharArray) -> Unit,
    onDismissRestoreBackup: () -> Unit,
    modifier: Modifier = Modifier
) {
    var autoLockOpen by remember { mutableStateOf(false) }
    var timeoutOpen by remember { mutableStateOf(false) }
    var categoryDialog by remember { mutableStateOf<CategoryDialog?>(null) }
    var resetConfirmation by remember { mutableStateOf(false) }
    var generatorDialogOpen by remember { mutableStateOf(false) }
    var authenticationSetupConfirmation by remember { mutableStateOf(false) }
    var exportDialogOpen by remember { mutableStateOf(false) }
    var backupPassphrase by remember(restoreUri) { mutableStateOf("") }
    var backupPassphraseError by remember { mutableStateOf<String?>(null) }
    var categoriesExpanded by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item { ScreenHeader("Settings") }
        item {
            SettingsGroup(
                "Appearance",
                {
                    Column {
                        VaultRow("Theme", summary = "Dark, light, or the same as your device", icon = VaultIcons.Palette, iconShape = 0)
                        SegmentedTabs(
                            listOf(ThemeMode.Dark to "Dark", ThemeMode.Light to "Light", ThemeMode.System to "System"),
                            themeMode,
                            onThemeChange,
                            Modifier.padding(start = 14.dp, end = 14.dp, bottom = 14.dp)
                        )
                    }
                },
                { SwitchRow("Hide app preview", "Keeps account details out of the app switcher and screenshots", hideInRecents, onHideInRecentsChange, VaultIcons.EyeOff, 1) }
            )
        }
        item {
            SettingsGroup(
                "Security",
                {
                    SwitchRow(
                        "Biometric or device unlock",
                        when {
                            !biometricAvailable -> "Set up a device screen lock or biometric in Android Settings first"
                            !biometricsEnrolled -> "No fingerprint or face is enrolled; your device PIN, pattern or password is used"
                            biometricEnabled -> "Asks for your fingerprint, face or screen lock"
                            else -> "Uses your existing screen lock. NullVault has no separate PIN."
                        },
                        biometricEnabled,
                        { enabled -> if (enabled) authenticationSetupConfirmation = true else onBiometricChange(false) },
                        VaultIcons.Lock, 2,
                        enabled = biometricAvailable
                    )
                },
                if (biometricEnabled) {
                    {
                        VaultRow("Auto-lock", summary = "After NullVault leaves the screen", icon = VaultIcons.Timer, iconShape = 3, onClick = { autoLockOpen = true }) {
                            RowValue(autoLockMinutes.label())
                        }
                    }
                } else null,
                if (!biometricAvailable || !biometricsEnrolled) {
                    {
                        VaultRow(
                            if (biometricAvailable) "Enroll a fingerprint or face" else "Open Android security settings",
                            summary = "In Android Settings", icon = VaultIcons.OpenLink, iconShape = 0, onClick = onOpenDeviceSecuritySettings
                        )
                    }
                } else null,
                {
                    VaultRow(
                        "How your vault is protected",
                        summary = "Prototype: data is encrypted at rest with AES-GCM and an Android Keystore key. The unlock prompt gates access to the app; the key itself is not tied to each unlock. Security has not been independently reviewed. There is no cloud sync.",
                        icon = VaultIcons.Shield, iconShape = 1
                    )
                }
            )
        }
        item {
            SettingsGroup(
                "Autofill",
                {
                    VaultRow(
                        "Fill logins in other apps",
                        summary = when {
                            !autofillSupported -> "Requires Android 8 or newer"
                            autofillEnabled -> "NullVault asks you to authenticate before filling"
                            else -> "Choose NullVault as your autofill service"
                        },
                        icon = VaultIcons.Fill, iconShape = 3,
                        enabled = autofillSupported,
                        onClick = onSetupAutofill
                    ) { if (autofillSupported) RowValue(if (autofillEnabled) "On" else "Off") }
                }
            )
        }
        item {
            SettingsGroup(
                "Clipboard",
                { SwitchRow("Clear copied passwords", "Removes a copied password after a delay, unless you copied something else", clipboardCleanupEnabled, onClipboardCleanupChange, VaultIcons.Clipboard, 1) },
                if (clipboardCleanupEnabled) {
                    {
                        VaultRow("Clear after", icon = VaultIcons.Timer, iconShape = 2, onClick = { timeoutOpen = true }) {
                            RowValue(clipboardTimeoutSeconds.secondsLabel())
                        }
                    }
                } else null
            )
        }
        item {
            val header: @Composable () -> Unit = {
                VaultRow(
                    "Categories",
                    modifier = Modifier.semantics { stateDescription = if (categoriesExpanded) "Expanded" else "Collapsed" },
                    summary = "${categories.size} available",
                    icon = VaultIcons.Folder, iconShape = 0,
                    onClick = { categoriesExpanded = !categoriesExpanded }
                ) {
                    val turn by animateFloatAsState(if (categoriesExpanded) 180f else 0f, label = "categories")
                    Icon(VaultIcons.ChevronDown, null, Modifier.rotate(turn), tint = VaultMuted)
                }
            }
            val rows: List<@Composable () -> Unit> = if (!categoriesExpanded) emptyList() else categories.map { category ->
                {
                    val count = accounts.count { it.category.equals(category, true) || (category == "Other" && it.category.isBlank()) }
                    VaultRow(category, summary = "$count ${if (count == 1) "item" else "items"}") {
                        Row {
                            RowIconButton(VaultIcons.Edit, "Rename $category", { categoryDialog = CategoryDialog.Rename(category) })
                            RowIconButton(VaultIcons.Trash, "Delete $category", { categoryDialog = CategoryDialog.Delete(category) })
                        }
                    }
                }
            }
            val add: (@Composable () -> Unit)? = if (categoriesExpanded) {
                { VaultRow("Add category", icon = VaultIcons.Plus, iconShape = 1, onClick = { categoryDialog = CategoryDialog.Add }) }
            } else null
            val generator: @Composable () -> Unit = {
                VaultRow(
                    "Password generator",
                    summary = "${passwordOptions.length} characters · ${passwordOptions.selectedTypes()} character types",
                    icon = VaultIcons.Spark, iconShape = 2,
                    onClick = { generatorDialogOpen = true }
                ) { Icon(VaultIcons.ChevronRight, null, tint = VaultMuted) }
            }
            SettingsGroup("Organize", *(listOf(header) + rows + add + generator).toTypedArray())
        }
        item {
            SettingsGroup(
                "Backup and import",
                { VaultRow("Create backup", summary = "A file encrypted with a passphrase you choose", icon = VaultIcons.Upload, iconShape = 3, onClick = { backupPassphrase = ""; backupPassphraseError = null; exportDialogOpen = true }) },
                { VaultRow("Restore backup", summary = "Open a NullVault backup file", icon = VaultIcons.Download, iconShape = 0, onClick = onPickRestoreBackup) },
                { VaultRow("Import CSV", summary = "From Chrome, Firefox, Bitwarden, KeePass, 1Password or LastPass", icon = VaultIcons.Import, iconShape = 1, onClick = onImportCsv) }
            )
        }
        item {
            SettingsGroup(
                "Vault",
                { VaultRow("Reset vault", summary = "Permanently removes every saved item from this device", icon = VaultIcons.Trash, iconShape = 2, danger = true, onClick = { resetConfirmation = true }) }
            )
        }
        item {
            FootNote("NullVault ${BuildConfig.VERSION_NAME}. Stored only on this device. Android backup is off, so use a backup file to move your vault.", Modifier.padding(top = 8.dp))
        }
    }

    if (autoLockOpen) ChoiceDialog(
        "Auto-lock", listOf(0, 1, 5, 10, 30, 60).map { it to it.label() }, autoLockMinutes,
        onSelect = { onAutoLockChange(it); autoLockOpen = false }, onDismiss = { autoLockOpen = false }
    )
    if (timeoutOpen) ChoiceDialog(
        "Clear copied passwords after", listOf(30, 60, 120, 300, 600).map { it to it.secondsLabel() }, clipboardTimeoutSeconds,
        onSelect = { onClipboardTimeoutChange(it); timeoutOpen = false }, onDismiss = { timeoutOpen = false }
    )

    categoryDialog?.let { dialog ->
        var value by remember(dialog) { mutableStateOf((dialog as? CategoryDialog.Rename)?.name.orEmpty()) }
        var validationError by remember(dialog) { mutableStateOf<String?>(null) }
        val deleting = dialog as? CategoryDialog.Delete
        val destinations = deleting?.let { item ->
            categories.filterNot { it.equals(item.name, true) }.map { it to it } + listOf("Uncategorised" to "")
        }.orEmpty()
        val preferredDestination = destinations.firstOrNull { it.second.equals("Other", true) }?.second
            ?: destinations.firstOrNull()?.second.orEmpty()
        var deleteDestination by remember(dialog, categories) { mutableStateOf(preferredDestination) }
        var destinationExpanded by remember(dialog) { mutableStateOf(false) }
        val assignedCount = deleting?.let { item ->
            accounts.count { it.category.equals(item.name, true) || (item.name.equals("Other", true) && it.category.isBlank()) }
        } ?: 0
        val selectedDestinationLabel = destinations.firstOrNull { it.second == deleteDestination }?.first ?: "Uncategorised"
        AlertDialog(
            onDismissRequest = { categoryDialog = null },
            title = { Text(when (dialog) { CategoryDialog.Add -> "Add category"; is CategoryDialog.Rename -> "Rename category"; is CategoryDialog.Delete -> "Delete category?" }) },
            text = {
                if (deleting != null) {
                    Column {
                        Text("$assignedCount ${if (assignedCount == 1) "account uses" else "accounts use"} ${deleting.name}. No accounts will be deleted.")
                        Text("Move them to", color = VaultMuted, fontSize = 12.sp, modifier = Modifier.padding(top = 12.dp, bottom = 6.dp))
                        PickerField("Category", selectedDestinationLabel) { destinationExpanded = true }
                        Text("Choosing Uncategorised leaves the category field empty.", color = VaultMuted, fontSize = 11.sp, modifier = Modifier.padding(top = 4.dp))
                    }
                } else {
                    Column {
                        VaultTextField("Category name", value, { value = it; validationError = null })
                        validationError?.let { Text(it, color = MaterialTheme.colorScheme.error, fontSize = 12.sp) }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    when (dialog) {
                        CategoryDialog.Add -> {
                            when {
                                value.isBlank() -> validationError = "Enter a category name."
                                categories.any { it.equals(value.trim(), true) } -> validationError = "That category already exists."
                                else -> { onAddCategory(value); categoryDialog = null }
                            }
                        }
                        is CategoryDialog.Rename -> {
                            when {
                                value.isBlank() -> validationError = "Enter a category name."
                                categories.any { !it.equals(dialog.name, true) && it.equals(value.trim(), true) } -> validationError = "That category already exists."
                                else -> { onRenameCategory(dialog.name, value); categoryDialog = null }
                            }
                        }
                        is CategoryDialog.Delete -> { onDeleteCategory(dialog.name, deleteDestination); categoryDialog = null }
                    }
                }) { Text(if (deleting == null) "Save" else "Delete and reassign") }
            },
            dismissButton = { TextButton(onClick = { categoryDialog = null }) { Text("Cancel") } }
        )
        if (destinationExpanded) ChoiceDialog(
            "Move items to", destinations.map { (label, value) -> value to label }, deleteDestination,
            onSelect = { deleteDestination = it; destinationExpanded = false }, onDismiss = { destinationExpanded = false }
        )
    }

    if (authenticationSetupConfirmation) AlertDialog(
        onDismissRequest = { authenticationSetupConfirmation = false },
        title = { Text("Set up device authentication?") },
        text = {
            Text(
                if (biometricsEnrolled) {
                    "NullVault will use Android system authentication to unlock after the selected timeout. Biometric authentication is preferred, with device credential fallback where Android supports it."
                } else {
                    "No biometric is enrolled. Android can use this device's existing PIN, pattern, or password. You can enroll a fingerprint or face in Android Settings. NullVault does not create its own PIN."
                }
            )
        },
        confirmButton = {
            TextButton(onClick = { authenticationSetupConfirmation = false; onBiometricChange(true) }) {
                Text("Continue")
            }
        },
        dismissButton = { TextButton(onClick = { authenticationSetupConfirmation = false }) { Text("Cancel") } }
    )

    if (resetConfirmation) AlertDialog(
        onDismissRequest = { resetConfirmation = false },
        title = { Text("Reset vault?") },
        text = { Text("All saved accounts will be permanently removed from this device. This cannot be undone.") },
        confirmButton = { TextButton(onClick = { onResetVault(); resetConfirmation = false }) { Text("Reset", color = MaterialTheme.colorScheme.error) } },
        dismissButton = { TextButton(onClick = { resetConfirmation = false }) { Text("Cancel") } }
    )

    if (generatorDialogOpen) GeneratorDefaultsDialog(passwordOptions, onDismiss = { generatorDialogOpen = false }, onSave = {
        onPasswordOptionsChange(it)
        generatorDialogOpen = false
    })

    if (exportDialogOpen) AlertDialog(
        onDismissRequest = { exportDialogOpen = false },
        title = { Text("Encrypt backup") },
        text = {
            Column {
                Text("Choose a backup passphrase of at least 12 characters. Keep it separate; it cannot be recovered.", color = VaultMuted, fontSize = 13.sp)
                VaultTextField("Backup passphrase", backupPassphrase, { backupPassphrase = it; backupPassphraseError = null }, Modifier.padding(top = 12.dp), secret = true)
                backupPassphraseError?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = { TextButton(onClick = {
            if (backupPassphrase.length < 12) backupPassphraseError = "Use at least 12 characters."
            else {
                onExportBackup(backupPassphrase.toCharArray())
                backupPassphrase = ""
                exportDialogOpen = false
            }
        }) { Text("Choose destination") } },
        dismissButton = { TextButton(onClick = { exportDialogOpen = false; backupPassphrase = "" }) { Text("Cancel") } }
    )

    restoreUri?.let { uri -> AlertDialog(
        onDismissRequest = { backupPassphrase = ""; onDismissRestoreBackup() },
        title = { Text("Unlock backup") },
        text = {
            Column {
                Text("Enter the passphrase used when this backup was created. Your current vault will not change until you confirm the restore.", color = VaultMuted, fontSize = 13.sp)
                VaultTextField("Backup passphrase", backupPassphrase, { backupPassphrase = it; backupPassphraseError = null }, Modifier.padding(top = 12.dp), secret = true)
                backupPassphraseError?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = { TextButton(onClick = {
            if (backupPassphrase.length < 12) backupPassphraseError = "Backup passphrase must be at least 12 characters."
            else {
                onRestoreBackup(uri, backupPassphrase.toCharArray())
                backupPassphrase = ""
            }
        }) { Text("Check backup") } },
        dismissButton = { TextButton(onClick = { backupPassphrase = ""; onDismissRestoreBackup() }) { Text("Cancel") } }
    ) }
}

/** A title and its joined rows. */
@Composable
private fun SettingsGroup(title: String, vararg rows: (@Composable () -> Unit)?) {
    Column {
        GroupTitle(title)
        ConnectedRows(rows.toList())
    }
}

@Composable
private fun GeneratorDefaultsDialog(initial: PasswordOptions, onDismiss: () -> Unit, onSave: (PasswordOptions) -> Unit) {
    var length by remember { mutableStateOf(initial.length.toString()) }
    var upper by remember { mutableStateOf(initial.uppercase) }
    var lower by remember { mutableStateOf(initial.lowercase) }
    var numbers by remember { mutableStateOf(initial.numbers) }
    var symbols by remember { mutableStateOf(initial.symbols) }
    var error by remember { mutableStateOf<String?>(null) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Generator defaults") },
        text = {
            Column {
                VaultTextField("Length (8–128)", length, { length = it.filter(Char::isDigit).take(3) }, keyboardType = KeyboardType.Number)
                OptionSwitch("Uppercase", upper) { upper = it }
                OptionSwitch("Lowercase", lower) { lower = it }
                OptionSwitch("Numbers", numbers) { numbers = it }
                OptionSwitch("Symbols", symbols) { symbols = it }
                error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = { TextButton(onClick = {
            runCatching { initial.copy(length = length.toIntOrNull() ?: 0, uppercase = upper, lowercase = lower, numbers = numbers, symbols = symbols).also { it.validate() } }
                .onSuccess(onSave)
                .onFailure { error = it.message }
        }) { Text("Save") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

private fun Int.label(): String = if (this == 0) "Immediately" else "$this min"
private fun Int.secondsLabel(): String = if (this < 60) "$this seconds" else "${this / 60} min"
private fun PasswordOptions.selectedTypes(): Int = listOf(uppercase, lowercase, numbers, symbols).count { it }

private sealed interface CategoryDialog {
    data object Add : CategoryDialog
    data class Rename(val name: String) : CategoryDialog
    data class Delete(val name: String) : CategoryDialog
}
