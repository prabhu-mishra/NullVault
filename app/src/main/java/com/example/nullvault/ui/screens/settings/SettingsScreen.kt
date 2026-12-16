package com.example.nullvault.ui.screens.settings

import com.example.nullvault.ui.theme.accentFill
import com.example.nullvault.ui.theme.glassBackdrop
import com.example.nullvault.ui.theme.GlassStyle
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.border
import android.net.Uri
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.nullvault.BuildConfig
import com.example.nullvault.data.model.Account
import com.example.nullvault.data.model.BackupStatus
import com.example.nullvault.data.repository.ThemeMode
import com.example.nullvault.ui.components.ChoiceDialog
import com.example.nullvault.ui.components.ConnectedRows
import com.example.nullvault.ui.components.FootNote
import com.example.nullvault.ui.components.GroupTitle
import com.example.nullvault.ui.components.PickerField
import com.example.nullvault.ui.components.PillButton
import com.example.nullvault.ui.components.PillStyle
import com.example.nullvault.ui.components.RowIconButton
import com.example.nullvault.ui.components.RowValue
import com.example.nullvault.ui.components.ScreenHeader
import com.example.nullvault.ui.components.SegmentedTabs
import com.example.nullvault.ui.components.ShapeIconButton
import com.example.nullvault.ui.components.SwitchRow
import com.example.nullvault.ui.components.VaultCard
import com.example.nullvault.ui.components.VaultIcons
import com.example.nullvault.ui.components.VaultRow
import com.example.nullvault.ui.components.VaultTextField
import com.example.nullvault.ui.components.WavyShape
import com.example.nullvault.ui.screens.form.GeneratorPanel
import com.example.nullvault.ui.screens.form.GeneratorState
import com.example.nullvault.ui.theme.AccentColor
import com.example.nullvault.ui.theme.VaultDark
import com.example.nullvault.ui.theme.VaultMuted
import com.example.nullvault.utils.PassphraseOptions
import com.example.nullvault.utils.PasswordOptions
import java.text.DateFormat
import java.util.Date

@Composable
fun SettingsScreen(
    /** The page to show, or null for the list of pages. */
    page: SettingsPage?,
    onOpenPage: (SettingsPage) -> Unit,
    onOpenSearch: () -> Unit,
    onOpenAbout: () -> Unit,
    onBack: () -> Unit,
    accent: AccentColor,
    onAccentChange: (AccentColor) -> Unit,
    glassEnabled: Boolean,
    glassStyle: GlassStyle,
    onGlassChange: (Boolean) -> Unit,
    onGlassStyleChange: (GlassStyle) -> Unit,
    lastBackupAt: Long,
    backupReminderDays: Int,
    onBackupReminderChange: (Int) -> Unit,
    passphraseOptions: PassphraseOptions,
    passphraseMode: Boolean,
    onPassphrasePreferencesChange: (Boolean, PassphraseOptions) -> Unit,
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
    var reminderOpen by remember { mutableStateOf(false) }
    var categoryDialog by remember { mutableStateOf<CategoryDialog?>(null) }
    var resetConfirmation by remember { mutableStateOf(false) }
    var authenticationSetupConfirmation by remember { mutableStateOf(false) }
    var exportDialogOpen by remember { mutableStateOf(false) }
    var backupPassphrase by remember(restoreUri) { mutableStateOf("") }
    var backupPassphraseRepeat by remember { mutableStateOf("") }
    var backupPassphraseError by remember { mutableStateOf<String?>(null) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            if (page == null) ScreenHeader("Settings") {
                ShapeIconButton(
                    VaultIcons.Search, "Search settings", onOpenSearch, lobes = 8,
                    container = MaterialTheme.colorScheme.accentFill, tint = MaterialTheme.colorScheme.onPrimary
                )
            } else ScreenHeader(page.title, onBack = onBack)
        }
        when (page) {
            null -> {
                item {
                    ConnectedRows(SettingsPage.entries.mapIndexed { index, entry ->
                        {
                            VaultRow(
                                entry.title,
                                summary = when (entry) {
                                    SettingsPage.Appearance -> "${themeMode.name} theme, ${accent.label.lowercase()} accent"
                                    SettingsPage.Security -> if (biometricEnabled) "Unlock is on, locks ${autoLockMinutes.lockSummary()}" else "Unlock is off"
                                    SettingsPage.Autofill -> when {
                                        !autofillSupported -> "Needs Android 8 or newer"
                                        autofillEnabled -> "Autofill is on"
                                        else -> "Autofill is off"
                                    }
                                    SettingsPage.Generator -> "${passwordOptions.length} characters, ${passwordOptions.selectedTypes()} character types"
                                    SettingsPage.Categories -> "${categories.size} categories"
                                    SettingsPage.Backup -> if (lastBackupAt > 0L) "Last backup ${lastBackupAt.daysAgo()}" else "No backup yet"
                                    SettingsPage.About -> "Version ${BuildConfig.VERSION_NAME}"
                                },
                                icon = entry.icon, iconShape = index,
                                onClick = { onOpenPage(entry) }
                            ) { Icon(VaultIcons.ChevronRight, null, tint = VaultMuted) }
                        }
                    })
                }
                item { FootNote("Stored only on this device. Uninstalling NullVault deletes your vault, so keep a backup file.", Modifier.padding(top = 6.dp)) }
            }
            SettingsPage.Appearance -> {
                item {
                    SettingsGroup("Theme", {
                        SegmentedTabs(
                            listOf(ThemeMode.Dark to "Dark", ThemeMode.Light to "Light", ThemeMode.System to "System"),
                            themeMode, onThemeChange, Modifier.padding(14.dp)
                        )
                    })
                }
                item {
                    SettingsGroup("Accent color", {
                        Column(Modifier.padding(14.dp)) {
                            AccentSwatches(accent, onAccentChange)
                            Text(accent.label, Modifier.padding(start = 6.dp, top = 10.dp), style = MaterialTheme.typography.bodyMedium, color = VaultMuted)
                        }
                    })
                }
                item {
                    SettingsGroup(
                        "Glass",
                        { SwitchRow("Glass effect", "See-through cards over a soft colored background", glassEnabled, onGlassChange, VaultIcons.Layers, 1) },
                        if (glassEnabled) {
                            { GlassSwatches(glassStyle, accent, onGlassStyleChange) }
                        } else null
                    )
                }
            }
            SettingsPage.Security -> {
                item {
                    SettingsGroup(
                        "Unlock",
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
                        } else null
                    )
                }
                item {
                    SettingsGroup(
                        "Privacy",
                        { SwitchRow("Hide app preview", "Keeps account details out of the app switcher and screenshots", hideInRecents, onHideInRecentsChange, VaultIcons.EyeOff, 1) },
                        {
                    VaultRow(
                        "How your vault is protected",
                        summary = "Prototype: data is encrypted at rest with AES-GCM and an Android Keystore key. The unlock prompt gates access to the app; the key itself is not tied to each unlock. Security has not been independently reviewed. There is no cloud sync.",
                        icon = VaultIcons.Shield, iconShape = 1
                    )
                        }
                    )
                }
            }
            SettingsPage.Autofill -> {
                item {
                    SettingsGroup("Autofill", {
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
                    })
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
            }
            SettingsPage.Generator -> {
                item {
                    val generator = remember { GeneratorState(passwordOptions, passphraseOptions, passphraseMode) }
                    VaultCard(Modifier.fillMaxWidth()) {
                        GeneratorPanel(generator, showOwnText = false, onChange = {
                            generator.generate() // sets the message when the options can't work
                            onPassphrasePreferencesChange(generator.passphraseMode, generator.passphrase)
                            if (runCatching { generator.options.validate() }.isSuccess) onPasswordOptionsChange(generator.options)
                        })
                    }
                }
                item { FootNote("New passwords start with these options. You can change them again while adding an item.") }
            }
            SettingsPage.Categories -> item {
                val rows: List<@Composable () -> Unit> = categories.map { category ->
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
                val add: @Composable () -> Unit = { VaultRow("Add category", icon = VaultIcons.Plus, iconShape = 1, onClick = { categoryDialog = CategoryDialog.Add }) }
                ConnectedRows(rows + add)
            }
            SettingsPage.Backup -> {
                item {
                    ConnectedRows(listOf(
                        {
                            val changed = BackupStatus.changedSince(accounts, lastBackupAt)
                            VaultRow(
                                if (lastBackupAt > 0L) "Last backup ${lastBackupAt.daysAgo()}" else "No backup yet",
                                summary = when {
                                    lastBackupAt <= 0L -> "If NullVault is uninstalled or this device is lost, everything in it is gone."
                                    else -> DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(lastBackupAt)) +
                                        if (changed == 0) "\nYour items have not changed since" else "\n$changed ${if (changed == 1) "item" else "items"} added or changed since"
                                },
                                icon = VaultIcons.Shield, iconShape = 3
                            )
                        },
                        {
                            Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                PillButton("Restore", onPickRestoreBackup, Modifier.weight(1f), VaultIcons.Download)
                                PillButton("Back up", {
                                    backupPassphrase = ""; backupPassphraseRepeat = ""; backupPassphraseError = null; exportDialogOpen = true
                                }, Modifier.weight(1f), VaultIcons.Upload, PillStyle.Primary)
                            }
                        }
                    ))
                }
                item {
                    SettingsGroup("Reminder", {
                        VaultRow("Backup reminder", summary = "Shown on Overview when your last backup is out of date", icon = VaultIcons.Timer, iconShape = 0, onClick = { reminderOpen = true }) {
                            RowValue(backupReminderDays.reminderLabel())
                        }
                    })
                }
                item {
                    SettingsGroup("Import", {
                        VaultRow("Import CSV", summary = "From Chrome, Firefox, Bitwarden, KeePass, 1Password or LastPass", icon = VaultIcons.Import, iconShape = 1, onClick = onImportCsv)
                    })
                }
                item { FootNote("A backup is one file, encrypted with a passphrase you choose. Keep it somewhere other than this device.") }
            }
            SettingsPage.About -> {
                item {
                    ConnectedRows(listOf(
                        { VaultRow("About NullVault", summary = "Version ${BuildConfig.VERSION_NAME}. Updates, releases and documentation", icon = VaultIcons.Info, iconShape = 3, onClick = onOpenAbout) { Icon(VaultIcons.ChevronRight, null, tint = VaultMuted) } },
                        { VaultRow("Reset vault", summary = "Permanently removes every saved item from this device", icon = VaultIcons.Trash, iconShape = 2, danger = true, onClick = { resetConfirmation = true }) }
                    ))
                }
            }
        }
    }

    if (reminderOpen) ChoiceDialog(
        "Remind me when a backup is older than", BackupStatus.REMINDER_CHOICES.map { it to it.reminderLabel() }, backupReminderDays,
        onSelect = { onBackupReminderChange(it); reminderOpen = false }, onDismiss = { reminderOpen = false }
    )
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

    if (exportDialogOpen) AlertDialog(
        onDismissRequest = { exportDialogOpen = false },
        title = { Text("Encrypt backup") },
        text = {
            Column {
                Text("Choose a backup passphrase of at least 12 characters. Keep it separate; it cannot be recovered.", color = VaultMuted, fontSize = 13.sp)
                VaultTextField("Backup passphrase", backupPassphrase, { backupPassphrase = it; backupPassphraseError = null }, Modifier.padding(top = 12.dp), secret = true)
                VaultTextField("Repeat passphrase", backupPassphraseRepeat, { backupPassphraseRepeat = it; backupPassphraseError = null }, Modifier.padding(top = 8.dp), secret = true)
                backupPassphraseError?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = { TextButton(onClick = {
            if (backupPassphrase.length < 12) backupPassphraseError = "Use at least 12 characters."
            else if (backupPassphrase != backupPassphraseRepeat) backupPassphraseError = "The two passphrases are different."
            else {
                onExportBackup(backupPassphrase.toCharArray())
                backupPassphrase = ""
                backupPassphraseRepeat = ""
                exportDialogOpen = false
            }
        }) { Text("Choose destination") } },
        dismissButton = { TextButton(onClick = { exportDialogOpen = false; backupPassphrase = ""; backupPassphraseRepeat = "" }) { Text("Cancel") } }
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

/** Every accent as a dot to tap; the chosen one is larger and checked. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AccentSwatches(selected: AccentColor, onSelect: (AccentColor) -> Unit) {
    val dark = MaterialTheme.colorScheme.background.luminance() < .5f
    FlowRow(Modifier.selectableGroup(), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        AccentColor.entries.forEach { option ->
            val chosen = option == selected
            val size by animateDpAsState(if (chosen) 46.dp else 34.dp, label = "swatch")
            Box(
                Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .selectable(selected = chosen, role = Role.RadioButton, onClick = { onSelect(option) })
                    .semantics { contentDescription = option.label },
                contentAlignment = Alignment.Center
            ) {
                Box(
                    Modifier.size(size).background(if (dark) option.onDark else option.onLight, if (chosen) ChosenSwatch else CircleShape),
                    contentAlignment = Alignment.Center
                ) { if (chosen) Icon(VaultIcons.Check, null, Modifier.size(20.dp), tint = if (dark) VaultDark else Color.White) }
            }
        }
    }
}

private val ChosenSwatch = WavyShape(8)

/** A small preview of every backdrop; the chosen one has a ring. */
@Composable
private fun GlassSwatches(selected: GlassStyle, accent: AccentColor, onSelect: (GlassStyle) -> Unit) {
    val dark = MaterialTheme.colorScheme.background.luminance() < .5f
    val shape = RoundedCornerShape(16.dp)
    Column(Modifier.padding(14.dp).selectableGroup(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        GlassStyle.entries.chunked(3).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                row.forEach { style ->
                    val chosen = style == selected
                    Box(
                        Modifier
                            .weight(1f)
                            .height(72.dp)
                            .clip(shape)
                            .glassBackdrop(style, dark, accent)
                            .border(if (chosen) 2.dp else 1.dp, if (chosen) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline, shape)
                            .selectable(selected = chosen, role = Role.RadioButton, onClick = { onSelect(style) }),
                        contentAlignment = Alignment.Center
                    ) { Text(style.label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface) }
                }
            }
        }
    }
}

private fun Int.lockSummary(): String = if (this == 0) "immediately" else "after $this min"
private fun Int.reminderLabel(): String = if (this <= 0) "Off" else "$this days"
private fun Long.daysAgo(): String = when (val days = BackupStatus.daysSince(this, System.currentTimeMillis())) {
    0L -> "today"
    1L -> "1 day ago"
    else -> "$days days ago"
}
private fun Int.label(): String = if (this == 0) "Immediately" else "$this min"
private fun Int.secondsLabel(): String = if (this < 60) "$this seconds" else "${this / 60} min"
private fun PasswordOptions.selectedTypes(): Int = listOf(uppercase, lowercase, numbers, symbols).count { it }

private sealed interface CategoryDialog {
    data object Add : CategoryDialog
    data class Rename(val name: String) : CategoryDialog
    data class Delete(val name: String) : CategoryDialog
}
