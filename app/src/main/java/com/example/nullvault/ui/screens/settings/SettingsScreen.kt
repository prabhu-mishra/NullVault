package com.example.nullvault.ui.screens.settings

import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.nullvault.data.model.Account
import com.example.nullvault.data.repository.ThemeMode
import com.example.nullvault.BuildConfig
import com.example.nullvault.ui.components.SettingRow
import com.example.nullvault.ui.components.SettingsSection
import com.example.nullvault.ui.components.ThemeChoice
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
    var autoLockExpanded by remember { mutableStateOf(false) }
    var timeoutExpanded by remember { mutableStateOf(false) }
    var categoryDialog by remember { mutableStateOf<CategoryDialog?>(null) }
    var resetConfirmation by remember { mutableStateOf(false) }
    var generatorDialogOpen by remember { mutableStateOf(false) }
    var authenticationSetupConfirmation by remember { mutableStateOf(false) }
    var exportDialogOpen by remember { mutableStateOf(false) }
    var backupPassphrase by remember(restoreUri) { mutableStateOf("") }
    var backupPassphraseError by remember { mutableStateOf<String?>(null) }
    var categoriesExpanded by remember { mutableStateOf(false) }
    var passwordGenerationExpanded by remember { mutableStateOf(false) }
    var vaultManagementExpanded by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column(Modifier.fillMaxWidth().padding(bottom = 2.dp)) {
                Text("Settings", fontSize = 25.sp, color = MaterialTheme.colorScheme.onBackground)
                Text("Appearance & preferences", fontSize = 13.sp, color = VaultMuted)
            }
        }
        item {
            SettingsSection("◉  Appearance") {
                SettingRow("Theme mode", "Choose dark, light, or follow your device")
                HorizontalDivider(Modifier.padding(vertical = 10.dp), color = MaterialTheme.colorScheme.outline)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ThemeChoice("Dark", themeMode == ThemeMode.Dark, { onThemeChange(ThemeMode.Dark) }, Modifier.weight(1f))
                    ThemeChoice("Light", themeMode == ThemeMode.Light, { onThemeChange(ThemeMode.Light) }, Modifier.weight(1f))
                    ThemeChoice("System", themeMode == ThemeMode.System, { onThemeChange(ThemeMode.System) }, Modifier.weight(1f))
                }
                HorizontalDivider(Modifier.padding(vertical = 12.dp), color = MaterialTheme.colorScheme.outline)
                PrivacySwitch("Hide app preview", "Prevent account details appearing in app switcher screenshots", hideInRecents, onHideInRecentsChange)
            }
        }
        item {
            SettingsSection("◈  Security & auto-lock") {
                Text("Prototype: account data is encrypted at rest with AES-GCM and an Android Keystore key. The biometric prompt gates app access; the encryption key is not configured for per-operation biometric authorization. Security has not been independently reviewed, and there is no cloud sync.", color = VaultMuted, fontSize = 13.sp)
                HorizontalDivider(Modifier.padding(vertical = 12.dp), color = MaterialTheme.colorScheme.outline)
                PrivacySwitch(
                    "Biometric or device unlock",
                    when {
                        !biometricAvailable -> "Set up a device screen lock or biometric in Android Settings first"
                        !biometricsEnrolled -> "No fingerprint or face is enrolled; Android device PIN, pattern, or password is available"
                        else -> "Require system authentication after the selected lock timeout"
                    },
                    biometricEnabled,
                    onCheckedChange = { enabled ->
                        if (enabled) authenticationSetupConfirmation = true else onBiometricChange(false)
                    },
                    enabled = biometricAvailable
                )
                if (!biometricEnabled) {
                    Text(
                        "Optional setup: enable this to require Android device authentication after the chosen timeout. NullVault uses your existing system credential and does not create a separate PIN.",
                        color = VaultMuted,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                }
                if (!biometricAvailable || !biometricsEnrolled) {
                    OutlinedButton(onClick = onOpenDeviceSecuritySettings, modifier = Modifier.padding(top = 8.dp)) {
                        Text(if (biometricAvailable) "Enroll biometrics in Android Settings" else "Open Android security settings")
                    }
                }
                if (biometricEnabled) {
                    HorizontalDivider(Modifier.padding(vertical = 10.dp), color = MaterialTheme.colorScheme.outline)
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable { autoLockExpanded = true },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f).padding(end = 12.dp)) {
                            Text("Auto-lock timeout", color = MaterialTheme.colorScheme.onSurface, fontSize = 14.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Medium)
                            Text("Lock NullVault after it leaves the foreground", color = VaultMuted, fontSize = 12.sp, modifier = Modifier.padding(top = 3.dp))
                        }
                        Box {
                            OutlinedButton(onClick = { autoLockExpanded = true }) { Text(autoLockMinutes.label()) }
                            DropdownMenu(expanded = autoLockExpanded, onDismissRequest = { autoLockExpanded = false }) {
                                listOf(0, 1, 5, 10, 30, 60).forEach { minutes ->
                                    DropdownMenuItem(text = { Text(minutes.label()) }, onClick = {
                                        onAutoLockChange(minutes)
                                        autoLockExpanded = false
                                    })
                                }
                            }
                        }
                    }
                }
            }
        }
        item {
            SettingsSection("⌨  Autofill") {
                SettingRow(
                    "Fill logins in other apps",
                    when {
                        !autofillSupported -> "Requires Android 8 or newer"
                        autofillEnabled -> "On · NullVault asks you to authenticate before filling"
                        else -> "Off · choose NullVault as your autofill service"
                    }
                )
                if (autofillSupported) {
                    OutlinedButton(onClick = onSetupAutofill, modifier = Modifier.padding(top = 8.dp)) {
                        Text(if (autofillEnabled) "Change autofill service" else "Turn on autofill")
                    }
                }
            }
        }
        item {
            SettingsSection("◇  Clipboard privacy") {
                PrivacySwitch("Clear copied passwords", "Clear the app's password clip after a delay if it has not been replaced", clipboardCleanupEnabled, onClipboardCleanupChange)
                if (clipboardCleanupEnabled) {
                    HorizontalDivider(Modifier.padding(vertical = 10.dp), color = MaterialTheme.colorScheme.outline)
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable { timeoutExpanded = true },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f).padding(end = 12.dp)) {
                            Text("Clipboard cleanup delay", color = MaterialTheme.colorScheme.onSurface, fontSize = 14.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Medium)
                            Text("Clear copied passwords after this delay", color = VaultMuted, fontSize = 12.sp, modifier = Modifier.padding(top = 3.dp))
                        }
                        Box {
                            OutlinedButton(onClick = { timeoutExpanded = true }) { Text("${clipboardTimeoutSeconds} seconds") }
                            DropdownMenu(expanded = timeoutExpanded, onDismissRequest = { timeoutExpanded = false }) {
                                listOf(30, 60, 120, 300, 600).forEach { seconds ->
                                    DropdownMenuItem(text = { Text("$seconds seconds") }, onClick = {
                                        onClipboardTimeoutChange(seconds)
                                        timeoutExpanded = false
                                    })
                                }
                            }
                        }
                    }
                }
            }
        }
        item {
            CollapsibleSettingsSection(
                title = "▤  Categories",
                expanded = categoriesExpanded,
                onToggle = { categoriesExpanded = !categoriesExpanded }
            ) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f).padding(end = 8.dp)) {
                        Text("Account Categories", color = MaterialTheme.colorScheme.onSurface, fontSize = 14.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Medium)
                        Text("${categories.size} available · changes are saved on this device", color = VaultMuted, fontSize = 12.sp, modifier = Modifier.padding(top = 3.dp))
                    }
                    TextButton(onClick = { categoryDialog = CategoryDialog.Add }) {
                        Text("+ Add", color = MaterialTheme.colorScheme.primary)
                    }
                }
                HorizontalDivider(Modifier.padding(vertical = 8.dp), color = MaterialTheme.colorScheme.outline)
                categories.forEach { category ->
                    val count = accounts.count { it.category.equals(category, true) || (category == "Other" && it.category.isBlank()) }
                    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(category, color = MaterialTheme.colorScheme.onSurface)
                            Text("$count accounts", color = VaultMuted, fontSize = 11.sp)
                        }
                        TextButton(onClick = { categoryDialog = CategoryDialog.Rename(category) }) { Text("Rename") }
                        TextButton(onClick = { categoryDialog = CategoryDialog.Delete(category) }) { Text("Delete") }
                    }
                }
            }
        }
        item {
            CollapsibleSettingsSection(
                title = "⚙  Password generation",
                expanded = passwordGenerationExpanded,
                onToggle = { passwordGenerationExpanded = !passwordGenerationExpanded }
            ) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f).padding(end = 8.dp)) {
                        Text("Generation Settings", color = MaterialTheme.colorScheme.onSurface, fontSize = 14.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Medium)
                        Text("Password length and character options", color = VaultMuted, fontSize = 12.sp, modifier = Modifier.padding(top = 3.dp))
                    }
                    TextButton(onClick = { generatorDialogOpen = true }) { Text("Configure") }
                }
                HorizontalDivider(Modifier.padding(vertical = 8.dp), color = MaterialTheme.colorScheme.outline)
                SettingRow("Default options", "${passwordOptions.length} characters · ${passwordOptions.selectedTypes()} types")
            }
        }
        item {
            CollapsibleSettingsSection("▣  Vault management", vaultManagementExpanded, { vaultManagementExpanded = !vaultManagementExpanded }) {
                SettingRow("Storage", "Encrypted on this device with Android Keystore")
                Text("Android backup is disabled. Use a passphrase-encrypted backup file to move your vault between devices.", color = VaultMuted, fontSize = 12.sp, modifier = Modifier.padding(top = 6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 8.dp)) {
                    OutlinedButton(onClick = { backupPassphrase = ""; backupPassphraseError = null; exportDialogOpen = true }) { Text("Create backup") }
                    OutlinedButton(onClick = onPickRestoreBackup) { Text("Restore backup") }
                }
                HorizontalDivider(Modifier.padding(vertical = 12.dp), color = MaterialTheme.colorScheme.outline)
                SettingRow("Import from another app", "CSV exports from Chrome, Firefox, Bitwarden, KeePass, 1Password or LastPass")
                OutlinedButton(onClick = onImportCsv, modifier = Modifier.padding(top = 8.dp)) { Text("Import CSV") }
                HorizontalDivider(Modifier.padding(vertical = 12.dp), color = MaterialTheme.colorScheme.outline)
                Button(onClick = { resetConfirmation = true }) { Text("Reset vault") }
                Text("NullVault Android · v${BuildConfig.VERSION_NAME} · Local account manager", color = VaultMuted, fontSize = 12.sp, modifier = Modifier.padding(top = 10.dp))
            }
        }
    }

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
                        Text("Reassign them to", color = VaultMuted, fontSize = 12.sp, modifier = Modifier.padding(top = 12.dp, bottom = 4.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            OutlinedButton(onClick = { destinationExpanded = true }) { Text(selectedDestinationLabel) }
                            DropdownMenu(expanded = destinationExpanded, onDismissRequest = { destinationExpanded = false }) {
                                destinations.forEach { (label, destination) ->
                                    DropdownMenuItem(text = { Text(label) }, onClick = {
                                        deleteDestination = destination
                                        destinationExpanded = false
                                    })
                                }
                            }
                        }
                        Text("Choosing Uncategorised leaves the category field empty.", color = VaultMuted, fontSize = 11.sp, modifier = Modifier.padding(top = 4.dp))
                    }
                } else {
                    Column {
                        OutlinedTextField(value = value, onValueChange = { value = it; validationError = null }, label = { Text("Category name") }, singleLine = true)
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
                OutlinedTextField(
                    value = backupPassphrase,
                    onValueChange = { backupPassphrase = it; backupPassphraseError = null },
                    label = { Text("Backup passphrase") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().padding(top = 10.dp)
                )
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
                OutlinedTextField(
                    value = backupPassphrase,
                    onValueChange = { backupPassphrase = it; backupPassphraseError = null },
                    label = { Text("Backup passphrase") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().padding(top = 10.dp)
                )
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

@Composable
private fun CollapsibleSettingsSection(
    title: String,
    expanded: Boolean,
    onToggle: () -> Unit,
    headerAction: (@Composable () -> Unit)? = null,
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit
) {
    Surface(
        shape = androidx.compose.foundation.shape.RoundedCornerShape(17.dp),
        color = MaterialTheme.colorScheme.surface,
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Row(
                    modifier = Modifier.weight(1f).clickable(onClick = onToggle).padding(start = 16.dp, top = 15.dp, bottom = 15.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        title,
                        modifier = Modifier.weight(1f),
                        fontSize = 17.sp,
                        fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                headerAction?.invoke()
                androidx.compose.material3.IconButton(onClick = onToggle) {
                Icon(
                    imageVector = if (expanded) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown,
                    contentDescription = if (expanded) "Collapse $title" else "Expand $title",
                    tint = VaultMuted
                )
                }
                androidx.compose.foundation.layout.Spacer(Modifier.width(4.dp))
            }
            if (expanded) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                Column(Modifier.padding(16.dp), content = content)
            }
        }
    }
}

@Composable
private fun PrivacySwitch(title: String, subtitle: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit, enabled: Boolean = true) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f).padding(end = 10.dp)) {
            Text(title, color = MaterialTheme.colorScheme.onSurface, fontSize = 14.sp)
            Text(subtitle, color = VaultMuted, fontSize = 12.sp)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange, enabled = enabled)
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
                OutlinedTextField(value = length, onValueChange = { length = it.filter(Char::isDigit).take(3) }, label = { Text("Length (8–128)") }, singleLine = true)
                listOf("Uppercase" to upper, "Lowercase" to lower, "Numbers" to numbers, "Symbols" to symbols).forEachIndexed { index, (label, checked) ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        androidx.compose.material3.Checkbox(checked, onCheckedChange = { value ->
                            when (index) { 0 -> upper = value; 1 -> lower = value; 2 -> numbers = value; else -> symbols = value }
                        })
                        Text(label)
                    }
                }
                error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = { TextButton(onClick = {
            runCatching { PasswordOptions(length.toIntOrNull() ?: 0, upper, lower, numbers, symbols).also { it.validate() } }
                .onSuccess(onSave)
                .onFailure { error = it.message }
        }) { Text("Save") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

private fun Int.label(): String = if (this == 0) "Immediately" else "$this min"
private fun PasswordOptions.selectedTypes(): Int = listOf(uppercase, lowercase, numbers, symbols).count { it }

private sealed interface CategoryDialog {
    data object Add : CategoryDialog
    data class Rename(val name: String) : CategoryDialog
    data class Delete(val name: String) : CategoryDialog
}
