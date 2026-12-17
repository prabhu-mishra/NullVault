package com.example.nullvault.navigation

import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.toSize
import androidx.compose.ui.layout.onSizeChanged
import com.example.nullvault.ui.screens.about.AboutScreen
import com.example.nullvault.ui.screens.about.AboutPage
import com.example.nullvault.ui.theme.glassColors
import com.example.nullvault.ui.theme.glassBackdrop
import com.example.nullvault.ui.theme.LocalGlass
import androidx.compose.runtime.CompositionLocalProvider
import android.app.Activity
import android.content.Intent
import android.os.Build
import android.view.autofill.AutofillManager
import android.provider.Settings as AndroidSettings
import android.util.Log
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.nullvault.AppShortcuts
import com.example.nullvault.MainActivity
import com.example.nullvault.data.model.ItemType
import com.example.nullvault.data.repository.ThemeMode
import com.example.nullvault.ui.components.BottomTab
import com.example.nullvault.ui.components.VaultBottomBar
import com.example.nullvault.ui.components.VaultIcons
import com.example.nullvault.ui.components.VaultLockOverlay
import com.example.nullvault.ui.screens.accounts.AllItemsScreen
import com.example.nullvault.ui.screens.details.AccountDetailsScreen
import com.example.nullvault.ui.screens.form.AccountFormScreen
import com.example.nullvault.ui.screens.overview.OverviewScreen
import com.example.nullvault.data.model.BackupStatus
import com.example.nullvault.ui.screens.settings.SettingsPage
import com.example.nullvault.ui.screens.settings.SettingsScreen
import com.example.nullvault.ui.screens.settings.SettingsSearchScreen
import com.example.nullvault.ui.theme.Shapes as VaultShapes
import com.example.nullvault.ui.theme.Typography as VaultTypography
import com.example.nullvault.ui.theme.vaultColors
import com.example.nullvault.ui.theme.VaultMuted
import com.example.nullvault.utils.DeviceAuthentication
import com.example.nullvault.utils.copyPasswordToClipboard
import com.example.nullvault.utils.copyToClipboard
import kotlinx.coroutines.delay

/** Navigation routes. Form and details take the account id; -1 means "new account". */
internal object Routes {
    const val OVERVIEW = "overview"
    const val ITEMS = "items"
    const val SETTINGS = "settings"
    const val SETTINGS_PAGE = "settings/{page}"
    const val SETTINGS_SEARCH = "settings-search"
    const val ABOUT = "about"
    const val ABOUT_PAGE = "about/{page}"
    const val DETAILS = "details/{id}"
    const val FORM = "form?id={id}&generator={generator}"

    fun settings(page: SettingsPage) = "settings/${page.name}"
    fun about(page: AboutPage) = "about/${page.name}"
    fun details(id: Long) = "details/$id"
    fun form(id: Long? = null, generator: Boolean = false) = "form?id=${id ?: NEW_ACCOUNT}&generator=$generator"

    const val NEW_ACCOUNT = -1L
}

private val tabs = listOf(
    BottomTab(Routes.OVERVIEW, "Overview", VaultIcons.Home),
    BottomTab(Routes.ITEMS, "All items", VaultIcons.Items),
    BottomTab(Routes.SETTINGS, "Settings", VaultIcons.Sliders)
)
private val tabRoutes = tabs.map { it.route }.toSet()

@Composable
fun AppNavigation(
    pendingShortcut: String? = null,
    onShortcutHandled: () -> Unit = {},
    vm: VaultViewModel = viewModel()
) {
    val context = LocalContext.current
    val authActivity = context as? FragmentActivity
    val mainActivity = authActivity as? MainActivity

    // ---- Startup splash (once per cold start, at least 1.5 s, tap to skip) --------------------
    var activityStarted by remember(authActivity) {
        mutableStateOf(authActivity?.lifecycle?.currentState?.isAtLeast(Lifecycle.State.STARTED) == true)
    }
    var minimumSplashTimeElapsed by rememberSaveable { mutableStateOf(mainActivity?.shouldShowStartupSplash != true) }
    LaunchedEffect(activityStarted, minimumSplashTimeElapsed) {
        if (!minimumSplashTimeElapsed && activityStarted) {
            withFrameNanos { }
            delay(1_500)
            minimumSplashTimeElapsed = true
        }
    }
    val splashFinished = minimumSplashTimeElapsed && vm.startupReady

    // ---- Lifecycle → auto-lock ----------------------------------------------------------------
    var deviceAuthRevision by remember { mutableIntStateOf(0) }
    DisposableEffect(authActivity) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_STOP -> {
                    activityStarted = false
                    vm.onActivityStopped(authActivity?.isChangingConfigurations == true)
                }
                Lifecycle.Event.ON_START -> {
                    activityStarted = true
                    vm.onActivityStarted()
                    deviceAuthRevision++
                }
                else -> Unit
            }
        }
        authActivity?.lifecycle?.addObserver(observer)
        onDispose { authActivity?.lifecycle?.removeObserver(observer) }
    }
    val biometricAvailable = remember(authActivity, deviceAuthRevision) {
        authActivity?.let(DeviceAuthentication::isAvailable) == true
    }
    val biometricsEnrolled = remember(authActivity, deviceAuthRevision) {
        authActivity?.let(DeviceAuthentication::hasEnrolledBiometrics) == true
    }
    // Re-read on every return to the app, e.g. after picking a service in system settings.
    val autofillEnabled = remember(context, deviceAuthRevision) { isOurAutofillServiceEnabled(context) }

    // ---- Backup pickers -----------------------------------------------------------------------
    val exportBackupLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/octet-stream"),
        vm::writeBackup
    )
    val restoreBackupLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
        vm::onRestoreDocumentPicked
    )
    val importCsvLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
        vm::onImportDocumentPicked
    )

    // ---- Theme --------------------------------------------------------------------------------
    val darkTheme = when (vm.themeMode) {
        ThemeMode.Dark -> true
        ThemeMode.Light -> false
        ThemeMode.System -> isSystemInDarkTheme()
    }
    val glass = if (vm.glassEnabled) vm.glassStyle else null
    val target = remember(darkTheme, vm.accent, glass) {
        val solid = vaultColors(darkTheme, vm.accent)
        if (glass == null) solid else glassColors(solid, glass, darkTheme, vm.accent)
    }
    val background by animateColorAsState(target.background, tween(260), label = "theme-background")
    val surface by animateColorAsState(target.surface, tween(260), label = "theme-surface")
    val content by animateColorAsState(target.onSurface, tween(260), label = "theme-content")
    val scheme = target.copy(background = background, surface = surface, onBackground = content, onSurface = content)
    val backdrop = if (glass == null) Modifier else Modifier.glassBackdrop(glass, darkTheme, vm.accent)
    var windowSize by remember { mutableStateOf(Size.Zero) }
    // A screen's own copy of the backdrop, given how far below the window's top edge it starts.
    val pageBackground: (Float) -> Modifier = { top ->
        if (glass == null) solidPage(background) else Modifier.glassBackdrop(glass, darkTheme, vm.accent, windowSize, Offset(0f, top))
    }

    BackHandler(enabled = vm.locked) {}

    CompositionLocalProvider(LocalGlass provides glass) {
    MaterialTheme(colorScheme = scheme, typography = VaultTypography, shapes = VaultShapes) {
        // Read outside SideEffect: reads inside an effect don't trigger recomposition,
        // so the flag would otherwise not update when the setting or lock state changes.
        val secureWindow = vm.hideInRecents || vm.locked
        SideEffect {
            (context as? Activity)?.window?.let { window ->
                if (secureWindow) {
                    window.setFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE, android.view.WindowManager.LayoutParams.FLAG_SECURE)
                } else {
                    window.clearFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE)
                }
                // Our own background runs under the system buttons; no extra strip behind them.
                if (android.os.Build.VERSION.SDK_INT >= 29) window.isNavigationBarContrastEnforced = false
                WindowCompat.getInsetsController(window, window.decorView).apply {
                    isAppearanceLightStatusBars = !darkTheme
                    isAppearanceLightNavigationBars = !darkTheme
                }
            }
        }
        Box(Modifier.fillMaxSize().then(backdrop).onSizeChanged { windowSize = it.toSize() }) {
            when {
                !splashFinished -> StartupSplash(onSkip = { if (activityStarted) minimumSplashTimeElapsed = true })
                vm.loading -> StartupLoadingScreen()
                vm.locked -> VaultLockOverlay(
                    authenticationAvailable = biometricAvailable,
                    hideInRecents = vm.hideInRecents,
                    notice = vm.authenticationNotice,
                    onUnlock = {
                        authActivity?.let { activity ->
                            DeviceAuthentication.authenticate(
                                activity,
                                onSuccess = vm::onUnlocked,
                                onUnavailable = { vm.authenticationNotice = "Authentication was cancelled or is unavailable. The vault remains locked." },
                                onFailure = { vm.authenticationNotice = "Authentication was not recognized. Try again." }
                            )
                        }
                    },
                    onOpenDeviceSecurity = { openDeviceSecuritySettings(context) }
                )
                vm.loadError != null && vm.accounts.isEmpty() -> StartupErrorScreen(vm.loadError.orEmpty(), onRetry = vm::retryLoad)
                else -> VaultContent(
                    vm = vm,
                    pendingShortcut = pendingShortcut,
                    onShortcutHandled = onShortcutHandled,
                    background = if (glass == null) background else Color.Transparent,
                    pageBackground = pageBackground,
                    biometricAvailable = biometricAvailable,
                    biometricsEnrolled = biometricsEnrolled,
                    autofillEnabled = autofillEnabled,
                    onExportBackup = { passphrase ->
                        vm.setPendingExportPassphrase(passphrase)
                        try {
                            exportBackupLauncher.launch("NullVault-Backup.nvb")
                        } catch (error: Exception) {
                            Log.e(VaultViewModel.BACKUP_LOG_TAG, "Create picker launch failed (${error.javaClass.simpleName})")
                            vm.setPendingExportPassphrase(null)
                            vm.backupError = "Could not open the system save-file picker."
                        }
                    },
                    onPickRestoreBackup = {
                        try {
                            restoreBackupLauncher.launch(arrayOf("application/octet-stream", "application/vnd.nullvault.encrypted-backup", "*/*"))
                        } catch (error: Exception) {
                            Log.e(VaultViewModel.BACKUP_LOG_TAG, "Open picker launch failed (${error.javaClass.simpleName})")
                            vm.backupError = "Could not open the system file picker."
                        }
                    },
                    onImportCsv = {
                        try {
                            importCsvLauncher.launch(arrayOf("text/csv", "text/comma-separated-values", "application/csv", "text/plain", "*/*"))
                        } catch (error: Exception) {
                            vm.importError = "Could not open the system file picker."
                        }
                    },
                    onEnableBiometric = {
                        authActivity?.let { activity ->
                            DeviceAuthentication.authenticate(
                                activity,
                                onSuccess = vm::enableBiometric,
                                onUnavailable = { vm.authenticationNotice = "Device authentication did not complete. The setting was not changed." },
                                onFailure = { vm.authenticationNotice = "Authentication was not recognized. Try again." }
                            )
                        }
                    },
                    onThemeChange = { mode ->
                        vm.setTheme(mode)
                        mainActivity?.synchronizeLaunchTheme(mode)
                    }
                )
            }
        }
    }
    }
}

/** The unlocked app. Its back stack is created fresh each session, so a lock always returns to Overview. */
@Composable
private fun VaultContent(
    vm: VaultViewModel,
    pendingShortcut: String?,
    onShortcutHandled: () -> Unit,
    background: Color,
    pageBackground: (Float) -> Modifier,
    biometricAvailable: Boolean,
    biometricsEnrolled: Boolean,
    autofillEnabled: Boolean,
    onExportBackup: (CharArray) -> Unit,
    onPickRestoreBackup: () -> Unit,
    onImportCsv: () -> Unit,
    onEnableBiometric: () -> Unit,
    onThemeChange: (ThemeMode) -> Unit
) {
    val context = LocalContext.current
    val navController = rememberNavController()
    val copyPassword: (String) -> Unit = { copyPasswordToClipboard(context, it, vm.clipboardCleanupEnabled, vm.clipboardTimeoutSeconds) }
    var searchFocusRequest by rememberSaveable { mutableIntStateOf(0) }

    // Launcher shortcuts run here, so they only act on an unlocked vault.
    LaunchedEffect(pendingShortcut) {
        when (pendingShortcut) {
            AppShortcuts.ACTION_SEARCH -> {
                navController.navigateToTab(Routes.ITEMS)
                searchFocusRequest++
            }
            AppShortcuts.ACTION_ADD_ITEM -> navController.navigate(Routes.form())
            AppShortcuts.ACTION_GENERATE -> navController.navigate(Routes.form(generator = true))
            else -> return@LaunchedEffect
        }
        onShortcutHandled()
    }

    val settingsScreen: @Composable (SettingsPage?) -> Unit = { page ->
        SettingsScreen(
            page = page,
            onOpenPage = { navController.navigate(Routes.settings(it)) },
            onOpenSearch = { navController.navigate(Routes.SETTINGS_SEARCH) },
            onOpenAbout = { navController.navigate(Routes.ABOUT) },
            onBack = { navController.popBackStack() },
            accent = vm.accent,
            onAccentChange = vm::updateAccent,
            glassEnabled = vm.glassEnabled,
            glassStyle = vm.glassStyle,
            onGlassChange = vm::updateGlass,
            onGlassStyleChange = vm::updateGlassStyle,
            lastBackupAt = vm.lastBackupAt,
            backupReminderDays = vm.backupReminderDays,
            onBackupReminderChange = vm::updateBackupReminderDays,
            passphraseOptions = vm.passphraseOptions,
            passphraseMode = vm.generatorPassphraseMode,
            onPassphrasePreferencesChange = vm::updatePassphrasePreferences,
            themeMode = vm.themeMode,
            autoLockMinutes = vm.autoLockMinutes,
            biometricEnabled = vm.biometricEnabled,
            biometricAvailable = biometricAvailable,
            biometricsEnrolled = biometricsEnrolled,
            clipboardCleanupEnabled = vm.clipboardCleanupEnabled,
            clipboardTimeoutSeconds = vm.clipboardTimeoutSeconds,
            hideInRecents = vm.hideInRecents,
            passwordOptions = vm.passwordOptions,
            categories = vm.categories,
            accounts = vm.accounts,
            restoreUri = vm.restoreUri,
            onExportBackup = onExportBackup,
            onPickRestoreBackup = onPickRestoreBackup,
            onImportCsv = onImportCsv,
            autofillSupported = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O,
            autofillEnabled = autofillEnabled,
            onSetupAutofill = { openAutofillSettings(context) },
            onRestoreBackup = vm::readBackup,
            onDismissRestoreBackup = { vm.restoreUri = null },
            onThemeChange = onThemeChange,
            onAutoLockChange = vm::setAutoLock,
            onBiometricChange = { enabled -> if (!enabled) vm.disableBiometric() else if (biometricAvailable) onEnableBiometric() },
            onOpenDeviceSecuritySettings = { openDeviceSecuritySettings(context) },
            onClipboardCleanupChange = vm::setClipboardCleanup,
            onClipboardTimeoutChange = vm::setClipboardTimeout,
            onHideInRecentsChange = vm::updateHideInRecents,
            onPasswordOptionsChange = vm::updatePasswordOptions,
            onAddCategory = vm::addCategory,
            onRenameCategory = vm::renameCategory,
            onDeleteCategory = vm::deleteCategory,
            onResetVault = vm::resetVault
        )
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = background,
        // Only the status bar: the bottom bar and the navigation buttons belong to each screen.
        contentWindowInsets = WindowInsets.statusBars
    ) { insets ->
        val top = with(LocalDensity.current) { insets.calculateTopPadding().toPx() }
        val tabBar: @Composable (String) -> Boolean = { route ->
            if (route in tabRoutes) VaultBottomBar(tabs, route, Color.Transparent) { navController.navigateToTab(it.route) }
            route in tabRoutes
        }
        CompositionLocalProvider(LocalPageBackground provides pageBackground(top), LocalTabBar provides tabBar) {
        NavHost(
            navController = navController,
            startDestination = Routes.OVERVIEW,
            // Screens are full width so they slide edge to edge; each keeps its content narrow on tablets.
            modifier = Modifier.fillMaxSize().padding(insets),
            enterTransition = { pushEnter(tabRoutes) },
            exitTransition = { pushExit(tabRoutes) },
            popEnterTransition = { popEnter(tabRoutes) },
            popExitTransition = { popExit(tabRoutes) },
            predictivePopEnterTransition = { predictivePopEnter(tabRoutes) },
            predictivePopExitTransition = { predictivePopExit(tabRoutes) }
        ) {
            page(Routes.OVERVIEW) {
                OverviewScreen(
                    accounts = vm.accounts,
                    onAddAccount = { navController.navigate(Routes.form()) },
                    onGeneratePassword = { navController.navigate(Routes.form(generator = true)) },
                    onOpenItems = { navController.navigateToTab(Routes.ITEMS) },
                    onOpenAccount = { navController.navigate(Routes.details(it.id)) },
                    onLockVault = { vm.lockVault(manual = true) },
                    onOpenAbout = { navController.navigate(Routes.ABOUT) },
                    backupReminder = when {
                        !vm.backupReminderDue -> null
                        vm.lastBackupAt <= 0L -> "You have no backup yet. Uninstalling NullVault would delete everything in it."
                        else -> "Your last backup is ${BackupStatus.daysSince(vm.lastBackupAt, System.currentTimeMillis())} days old, and items have changed since."
                    },
                    onSnoozeBackup = vm::snoozeBackupReminder,
                    onOpenBackup = { navController.navigate(Routes.settings(SettingsPage.Backup)) },
                    onEditAccount = { id -> navController.navigate(Routes.form(id)) }
                )
            }
            page(Routes.ITEMS) {
                AllItemsScreen(
                    accounts = vm.accounts,
                    filters = vm.accountFilters,
                    onFiltersChange = { vm.accountFilters = it },
                    categories = vm.categories,
                    onAddAccount = { navController.navigate(Routes.form()) },
                    onOpenAccount = { navController.navigate(Routes.details(it.id)) },
                    onToggleFavorite = { vm.toggleFavorite(it.id) },
                    focusSearchRequest = searchFocusRequest
                )
            }
            page(Routes.SETTINGS) { settingsScreen(null) }
            page(Routes.SETTINGS_PAGE, arguments = listOf(navArgument("page") { type = NavType.StringType })) { entry ->
                settingsScreen(SettingsPage.fromName(entry.arguments?.getString("page")))
            }
            page(Routes.SETTINGS_SEARCH) {
                SettingsSearchScreen(onBack = { navController.popBackStack() }, onOpenPage = { navController.navigate(Routes.settings(it)) })
            }
            page(Routes.ABOUT) {
                AboutScreen(page = null, onOpenPage = { navController.navigate(Routes.about(it)) }, onBack = { navController.popBackStack() })
            }
            page(Routes.ABOUT_PAGE, arguments = listOf(navArgument("page") { type = NavType.StringType })) { entry ->
                AboutScreen(
                    page = AboutPage.fromName(entry.arguments?.getString("page")),
                    onOpenPage = { navController.navigate(Routes.about(it)) },
                    onBack = { navController.popBackStack() }
                )
            }
            page(
                Routes.FORM,
                arguments = listOf(
                    navArgument("id") { type = NavType.LongType; defaultValue = Routes.NEW_ACCOUNT },
                    navArgument("generator") { type = NavType.BoolType; defaultValue = false }
                )
            ) { entry ->
                val id = entry.arguments?.getLong("id") ?: Routes.NEW_ACCOUNT
                val editing = if (id == Routes.NEW_ACCOUNT) null else vm.account(id)
                AccountFormScreen(
                    account = editing,
                    categories = vm.categories,
                    generatorDefaults = vm.passwordOptions,
                    passphraseDefaults = vm.passphraseOptions,
                    passphraseModeDefault = vm.generatorPassphraseMode,
                    onPassphrasePreferencesChanged = vm::updatePassphrasePreferences,
                    onPasswordOptionsChanged = vm::updatePasswordOptions,
                    openGeneratorOnLaunch = entry.arguments?.getBoolean("generator") == true,
                    onCancel = { navController.popBackStack() },
                    onCopyGenerated = copyPassword,
                    onSave = { account -> vm.saveAccount(account) { navController.popBackStack() } }
                )
            }
            page(Routes.DETAILS, arguments = listOf(navArgument("id") { type = NavType.LongType })) { entry ->
                val id = entry.arguments?.getLong("id") ?: return@page
                val account = vm.account(id)
                if (account == null) {
                    // Deleted, or no longer in the vault: leave the screen.
                    LaunchedEffect(Unit) { navController.popBackStack() }
                    return@page
                }
                var confirmDelete by rememberSaveable { mutableStateOf(false) }
                AccountDetailsScreen(
                    account = account,
                    onBack = { navController.popBackStack() },
                    onEdit = { navController.navigate(Routes.form(account.id)) },
                    onDelete = { confirmDelete = true },
                    onToggleFavorite = { vm.toggleFavorite(account.id) },
                    onCopy = { label, value -> copyToClipboard(context, value, label) },
                    onCopyPassword = copyPassword,
                    onCopyTotp = { copyPasswordToClipboard(context, it, vm.clipboardCleanupEnabled, vm.clipboardTimeoutSeconds, "Code") },
                    onCopySecret = { label, value -> copyPasswordToClipboard(context, value, vm.clipboardCleanupEnabled, vm.clipboardTimeoutSeconds, label) },
                    onClearPasswordHistory = { vm.replaceAccount(account.copy(passwordHistory = emptyList())) },
                    onUpdateTracker = vm::replaceAccount
                )
                if (confirmDelete) AlertDialog(
                    onDismissRequest = { confirmDelete = false },
                    title = { Text(if (account.itemType == ItemType.Login) "Delete account?" else "Delete ${account.itemType.label.lowercase()}?") },
                    text = { Text("${account.service}${account.nickname.takeIf(String::isNotBlank)?.let { " · $it" }.orEmpty()} will be removed from this vault.") },
                    confirmButton = {
                        TextButton(onClick = {
                            confirmDelete = false
                            vm.deleteAccount(account.id)
                        }) { Text("Delete", color = MaterialTheme.colorScheme.error) }
                    },
                    dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Cancel") } }
                )
            }
        }
        }
        // Pop rather than switch tabs: switching would save the Backup page as the Settings tab's state.
        VaultDialogs(vm, onRestored = { navController.popBackStack(Routes.OVERVIEW, inclusive = false) })
    }
}

@Composable
private fun VaultDialogs(vm: VaultViewModel, onRestored: () -> Unit) {
    vm.loadError?.let { error ->
        AlertDialog(
            onDismissRequest = {},
            title = { Text("Vault unavailable") },
            text = { Text(error) },
            confirmButton = { TextButton(onClick = vm::retryLoad) { Text("Retry") } }
        )
    }
    if (vm.backupWorking) AlertDialog(
        onDismissRequest = {},
        title = { Text("Processing encrypted backup") },
        text = { Text("NullVault is validating or writing the selected backup file.") },
        confirmButton = {}
    )
    vm.backupError?.let { error ->
        AlertDialog(
            onDismissRequest = { vm.backupError = null },
            title = { Text("Backup not completed") },
            text = { Text(error) },
            confirmButton = { TextButton(onClick = { vm.backupError = null }) { Text("OK") } }
        )
    }
    if (vm.importWorking) AlertDialog(
        onDismissRequest = {},
        title = { Text("Reading file") },
        text = { Text("NullVault is reading the selected CSV export.") },
        confirmButton = {}
    )
    vm.importError?.let { error ->
        AlertDialog(
            onDismissRequest = { vm.importError = null },
            title = { Text("Import not completed") },
            text = { Text(error) },
            confirmButton = { TextButton(onClick = { vm.importError = null }) { Text("OK") } }
        )
    }
    vm.importPreview?.let { result ->
        val byType = result.items.groupingBy { it.itemType }.eachCount()
        val skipped = buildList {
            if (result.duplicatesSkipped > 0) add("${result.duplicatesSkipped} already in your vault")
            if (result.unsupportedSkipped > 0) add("${result.unsupportedSkipped} unsupported (e.g. cards or identities)")
            if (result.emptySkipped > 0) add("${result.emptySkipped} empty")
        }
        AlertDialog(
            onDismissRequest = { vm.importPreview = null },
            title = { Text("Import ${result.items.size} items?") },
            text = {
                Text(
                    "From a ${result.sourceName} export: " +
                        byType.entries.joinToString(", ") { (type, count) -> "$count ${if (count == 1) type.label.lowercase() else type.pluralLabel.lowercase()}" } +
                        "." +
                        (if (skipped.isNotEmpty()) "\nSkipped: ${skipped.joinToString(", ")}." else "") +
                        "\n\nItems are added to your vault; nothing is replaced. Afterwards, delete the CSV file: it holds your passwords unencrypted."
                )
            },
            confirmButton = { TextButton(onClick = { vm.confirmImport(result) }) { Text("Import") } },
            dismissButton = { TextButton(onClick = { vm.importPreview = null }) { Text("Cancel") } }
        )
    }
    vm.restorePreview?.let { backup ->
        AlertDialog(
            onDismissRequest = { vm.restorePreview = null },
            title = { Text("Replace current vault?") },
            text = { Text("This validated backup contains ${backup.accounts.size} accounts and ${backup.categories.size} categories. It will replace ${vm.accounts.size} current accounts and category settings. This cannot be undone.") },
            confirmButton = { TextButton(onClick = { vm.confirmRestore(backup, onRestored) }) { Text("Replace vault") } },
            dismissButton = { TextButton(onClick = { vm.restorePreview = null }) { Text("Cancel") } }
        )
    }
}

/** Standard bottom-navigation behaviour: one copy of each tab, state saved when switching. */
private fun NavHostController.navigateToTab(route: String) {
    navigate(route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

private fun isOurAutofillServiceEnabled(context: android.content.Context): Boolean =
    Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
        runCatching { context.getSystemService(AutofillManager::class.java)?.hasEnabledAutofillServices() == true }.getOrDefault(false)

private fun openAutofillSettings(context: android.content.Context) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
    val request = Intent(AndroidSettings.ACTION_REQUEST_SET_AUTOFILL_SERVICE)
        .setData(android.net.Uri.parse("package:${context.packageName}"))
    runCatching { context.startActivity(request) }
        .onFailure { runCatching { context.startActivity(Intent(AndroidSettings.ACTION_SETTINGS)) } }
}

private fun openDeviceSecuritySettings(context: android.content.Context) {
    runCatching { context.startActivity(Intent(AndroidSettings.ACTION_SECURITY_SETTINGS)) }
        .onFailure { runCatching { context.startActivity(Intent(AndroidSettings.ACTION_SETTINGS)) } }
}
