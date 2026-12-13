package com.example.nullvault.navigation

import android.app.Activity
import android.content.Intent
import android.provider.OpenableColumns
import android.provider.Settings as AndroidSettings
import android.net.Uri
import android.os.SystemClock
import android.util.Log
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.BackHandler
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.DisposableEffect
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.core.tween
import androidx.compose.animation.togetherWith
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.font.FontWeight
import androidx.core.view.WindowCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.example.nullvault.data.model.Account
import com.example.nullvault.data.model.AiUsageTracker
import com.example.nullvault.data.model.AutoLockPolicy
import com.example.nullvault.data.model.AccountFilters
import com.example.nullvault.data.model.CategoryManagement
import com.example.nullvault.data.model.VaultBackupData
import com.example.nullvault.data.repository.AccountRepository
import com.example.nullvault.data.repository.ThemeMode
import com.example.nullvault.data.repository.VaultSettingsRepository
import com.example.nullvault.MainActivity
import com.example.nullvault.ui.screens.accounts.AllItemsScreen
import com.example.nullvault.ui.screens.details.AccountDetailsScreen
import com.example.nullvault.ui.screens.form.AccountFormScreen
import com.example.nullvault.ui.screens.overview.OverviewScreen
import com.example.nullvault.ui.screens.settings.SettingsScreen
import com.example.nullvault.ui.components.VaultLockOverlay
import com.example.nullvault.ui.components.EmptyVaultIllustration
import com.example.nullvault.ui.theme.Shapes as VaultShapes
import com.example.nullvault.ui.theme.Typography as VaultTypography
import com.example.nullvault.ui.theme.VaultDark
import com.example.nullvault.ui.theme.VaultLight
import com.example.nullvault.ui.theme.VaultLightOutline
import com.example.nullvault.ui.theme.VaultLightMuted
import com.example.nullvault.ui.theme.VaultLightSurface
import com.example.nullvault.ui.theme.VaultLightText
import com.example.nullvault.ui.theme.VaultMuted
import com.example.nullvault.ui.theme.VaultOutline
import com.example.nullvault.ui.theme.VaultRed
import com.example.nullvault.ui.theme.VaultSurface
import com.example.nullvault.ui.theme.VaultSurfaceRaised
import com.example.nullvault.ui.theme.VaultText
import com.example.nullvault.utils.copyToClipboard
import com.example.nullvault.utils.copyPasswordToClipboard
import com.example.nullvault.utils.clearExpiredPasswordClip
import com.example.nullvault.utils.clearPendingPasswordClip
import com.example.nullvault.utils.DeviceAuthentication
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.InputStream

private enum class Destination { Overview, AllItems, Settings, Form, Details }

@Composable
fun AppNavigation() {
    val context = LocalContext.current
    val repository = remember(context) { AccountRepository(context.applicationContext) }
    val accountStorageMutex = remember(repository) { Mutex() }
    val settings = remember(context) { VaultSettingsRepository(context.applicationContext) }
    val authActivity = context as? FragmentActivity
    val mainActivity = authActivity as? MainActivity
    val initialLockState = remember(settings) {
        settings.manualLockRequired() || (
            settings.biometricUnlockEnabled() &&
                !(mainActivity?.wasUnlockedAcrossConfigurationChange == true && settings.backgroundedAtMillis() == 0L) &&
                AutoLockPolicy.shouldLock(settings.backgroundedAtMillis(), SystemClock.elapsedRealtime(), settings.autoLockMinutes())
            )
    }
    var accounts by remember { mutableStateOf(emptyList<Account>()) }
    var persistedAccounts by remember { mutableStateOf(emptyList<Account>()) }
    var accountWriteVersion by remember { mutableIntStateOf(0) }
    var pendingAccountWrites by remember { mutableIntStateOf(0) }
    var pendingManualLock by remember { mutableStateOf<Boolean?>(null) }
    var loadError by remember { mutableStateOf<String?>(null) }
    var biometricEnabled by remember(settings) { mutableStateOf(settings.biometricUnlockEnabled()) }
    var locked by remember(settings) { mutableStateOf(initialLockState) }
    var loading by remember(settings) { mutableStateOf(!initialLockState) }
    var startupReady by remember { mutableStateOf(false) }
    var startupSplashFinished by remember(mainActivity) {
        mutableStateOf(mainActivity?.shouldShowStartupSplash != true)
    }
    var minimumSplashTimeElapsed by remember(mainActivity) {
        mutableStateOf(mainActivity?.shouldShowStartupSplash != true)
    }
    var activityStarted by remember(authActivity) {
        mutableStateOf(authActivity?.lifecycle?.currentState?.isAtLeast(Lifecycle.State.STARTED) == true)
    }
    var authenticationNotice by remember { mutableStateOf<String?>(null) }
    var reloadVersion by remember { mutableStateOf(0) }
    var themeMode by remember { mutableStateOf(settings.themeMode()) }
    var autoLockMinutes by remember { mutableStateOf(settings.autoLockMinutes()) }
    var clipboardCleanupEnabled by remember { mutableStateOf(settings.clipboardCleanupEnabled()) }
    var clipboardTimeoutSeconds by remember { mutableStateOf(settings.clipboardTimeoutSeconds()) }
    var hideInRecents by remember { mutableStateOf(settings.hideInRecents()) }
    var passwordOptions by remember { mutableStateOf(settings.passwordOptions()) }
    var deviceAuthRevision by remember { mutableIntStateOf(0) }
    val darkTheme = when (themeMode) {
        ThemeMode.Dark -> true
        ThemeMode.Light -> false
        ThemeMode.System -> isSystemInDarkTheme()
    }
    LaunchedEffect(mainActivity, activityStarted, minimumSplashTimeElapsed) {
        if (mainActivity?.shouldShowStartupSplash != true) {
            minimumSplashTimeElapsed = true
        } else if (!minimumSplashTimeElapsed && activityStarted) {
            withFrameNanos { }
            delay(1_500)
            minimumSplashTimeElapsed = true
        }
    }
    LaunchedEffect(startupReady, minimumSplashTimeElapsed) {
        if (startupReady && minimumSplashTimeElapsed) startupSplashFinished = true
    }
    val biometricAvailable = remember(authActivity, deviceAuthRevision) {
        authActivity?.let(DeviceAuthentication::isAvailable) == true
    }
    val biometricsEnrolled = remember(authActivity, deviceAuthRevision) {
        authActivity?.let(DeviceAuthentication::hasEnrolledBiometrics) == true
    }
    var destination by remember { mutableStateOf(Destination.Overview) }
    var editingAccount by remember { mutableStateOf<Account?>(null) }
    var openGeneratorOnForm by remember { mutableStateOf(false) }
    var selectedAccountId by remember { mutableStateOf<Long?>(null) }
    var accountFilters by remember { mutableStateOf(AccountFilters()) }
    var deleteTarget by remember { mutableStateOf<Account?>(null) }
    var categoryRevision by remember { mutableIntStateOf(0) }
    val categories = remember(accounts, categoryRevision) { settings.categoriesFor(accounts) }
    val coroutineScope = rememberCoroutineScope()
    var restoreUri by remember { mutableStateOf<Uri?>(null) }
    var restorePreview by remember { mutableStateOf<VaultBackupData?>(null) }
    var backupError by remember { mutableStateOf<String?>(null) }
    var backupWorking by remember { mutableStateOf(false) }
    var pendingExportPassphrase by remember { mutableStateOf<CharArray?>(null) }

    fun performLockVault(manualLock: Boolean) {
        if (biometricEnabled || manualLock) {
            if (manualLock) {
                settings.setManualLockRequired(true)
                settings.setBackgroundedAtMillis(0L)
                clearPendingPasswordClip(context)
            }
            locked = true
            mainActivity?.reportVaultUnlocked(false)
            accounts = emptyList()
            persistedAccounts = emptyList()
            destination = Destination.Overview
            editingAccount = null
            selectedAccountId = null
            accountFilters = AccountFilters()
            openGeneratorOnForm = false
            deleteTarget = null
            restorePreview = null
            restoreUri = null
            loadError = null
            backupError = null
            pendingExportPassphrase?.fill('\u0000')
            pendingExportPassphrase = null
            authenticationNotice = null
        }
    }
    val lockVault: (Boolean) -> Unit = { manualLock ->
        if (pendingAccountWrites > 0) {
            pendingManualLock = pendingManualLock == true || manualLock
        } else {
            performLockVault(manualLock)
        }
    }
    val activeBiometricEnabled by rememberUpdatedState(biometricEnabled)
    val activeAutoLockMinutes by rememberUpdatedState(autoLockMinutes)
    val currentLockVault by rememberUpdatedState(lockVault)
    val exportBackupLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { uri ->
        Log.i(BACKUP_LOG_TAG, if (uri == null) "Create picker returned cancel" else "Create picker returned document")
        val passphrase = pendingExportPassphrase
        pendingExportPassphrase = null
        if (uri == null || passphrase == null) {
            passphrase?.fill('\u0000')
        } else {
            coroutineScope.launch(Dispatchers.IO) { logBackupDocumentMetadata(context, "create", uri) }
            backupWorking = true
            coroutineScope.launch {
                var stage = "encrypting backup"
                try {
                    val encrypted = accountStorageMutex.withLock {
                        withContext(Dispatchers.IO) { repository.createEncryptedBackup(passphrase) }
                    }
                    stage = "opening destination stream"
                    withContext(Dispatchers.IO) {
                        context.contentResolver.openOutputStream(uri)?.use { it.write(encrypted) }
                            ?: throw IllegalStateException("The selected backup destination could not be opened.")
                    }
                    Log.i(BACKUP_LOG_TAG, "Create backup completed; bytes=${encrypted.size}")
                    Toast.makeText(context, "Encrypted backup saved", Toast.LENGTH_SHORT).show()
                } catch (error: Exception) {
                    Log.e(BACKUP_LOG_TAG, "Create backup failed at $stage (${error.javaClass.simpleName})")
                    backupError = error.message ?: "Could not create encrypted backup."
                } finally {
                    passphrase.fill('\u0000')
                    backupWorking = false
                }
            }
        }
    }
    val restoreBackupLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        Log.i(BACKUP_LOG_TAG, if (uri == null) "Open picker returned cancel" else "Open picker returned document; scheme=${uri.scheme ?: "unknown"}")
        if (uri != null) coroutineScope.launch(Dispatchers.IO) { logBackupDocumentMetadata(context, "restore", uri) }
        restoreUri = uri
    }

    LaunchedEffect(repository, reloadVersion, locked) {
        if (locked) {
            loading = false
            startupReady = true
            return@LaunchedEffect
        }
        loading = true
        runCatching {
            accountStorageMutex.withLock {
                withContext(Dispatchers.IO) {
                    val loaded = repository.loadAccounts()
                    val now = System.currentTimeMillis()
                    val normalized = loaded.map { AiUsageTracker.advanceIfDue(it, now) }
                    if (normalized != loaded) repository.saveAccounts(normalized)
                    normalized
                }
            }
        }.onSuccess {
            accounts = it
            persistedAccounts = it
            loadError = null
        }.onFailure {
            loadError = it.message ?: "The vault could not be opened. Stored data was not reset."
        }
        loading = false
        startupReady = true
    }

    DisposableEffect(authActivity, settings) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_STOP -> {
                    activityStarted = false
                    if (authActivity?.isChangingConfigurations == true) return@LifecycleEventObserver
                    settings.setBackgroundedAtMillis(SystemClock.elapsedRealtime())
                    if (activeBiometricEnabled && activeAutoLockMinutes == 0) currentLockVault(false)
                }
                Lifecycle.Event.ON_START -> {
                    activityStarted = true
                    clearExpiredPasswordClip(context)
                    val backgroundedAt = settings.backgroundedAtMillis()
                    if (activeBiometricEnabled && backgroundedAt > 0L &&
                        AutoLockPolicy.shouldLock(backgroundedAt, SystemClock.elapsedRealtime(), activeAutoLockMinutes)
                    ) currentLockVault(false)
                    settings.setBackgroundedAtMillis(0L)
                    deviceAuthRevision++
                }
                else -> Unit
            }
        }
        authActivity?.lifecycle?.addObserver(observer)
        onDispose { authActivity?.lifecycle?.removeObserver(observer) }
    }

    val background by animateColorAsState(if (darkTheme) VaultDark else VaultLight, tween(260), label = "theme-background")
    val surface by animateColorAsState(if (darkTheme) VaultSurface else VaultLightSurface, tween(260), label = "theme-surface")
    val content by animateColorAsState(if (darkTheme) VaultText else VaultLightText, tween(260), label = "theme-content")
    val scheme = if (darkTheme) {
        darkColorScheme(primary = VaultRed, secondary = VaultMuted, background = background, surface = surface, surfaceVariant = VaultSurfaceRaised, outline = VaultOutline, onBackground = content, onSurface = content, onPrimary = VaultDark)
    } else {
        lightColorScheme(primary = VaultRed, secondary = VaultLightMuted, background = background, surface = surface, surfaceVariant = Color(0xFFE9E9E6), outline = VaultLightOutline, onBackground = content, onSurface = content, onPrimary = Color.White)
    }
    val selectedAccount = accounts.firstOrNull { it.id == selectedAccountId }

    fun updateAccounts(updated: List<Account>, onSaved: () -> Unit = {}) {
        if (pendingManualLock != null) return
        accountWriteVersion++
        val writeVersion = accountWriteVersion
        pendingAccountWrites++
        accounts = updated
        coroutineScope.launch {
            try {
                accountStorageMutex.withLock {
                    withContext(Dispatchers.IO) { repository.saveAccounts(updated) }
                }
                persistedAccounts = updated
                if (!locked && writeVersion == accountWriteVersion) loadError = null
                if (!locked) onSaved()
            } catch (error: Exception) {
                if (!locked && writeVersion == accountWriteVersion) accounts = persistedAccounts
                if (!locked) loadError = error.message ?: "The vault could not be saved. Existing data was retained."
            } finally {
                pendingAccountWrites--
                if (pendingAccountWrites == 0) {
                    pendingManualLock?.let { manualLock ->
                        pendingManualLock = null
                        performLockVault(manualLock)
                    }
                }
            }
        }
    }

    BackHandler(enabled = locked) {}
    BackHandler(enabled = destination == Destination.Details || destination == Destination.Form) {
        destination = if (destination == Destination.Form && editingAccount != null) Destination.Details else Destination.AllItems
    }

    MaterialTheme(colorScheme = scheme, typography = VaultTypography, shapes = VaultShapes) {
        SideEffect {
            mainActivity?.reportVaultUnlocked(!locked)
            (context as? Activity)?.window?.let { window ->
                if (hideInRecents || locked) window.setFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE, android.view.WindowManager.LayoutParams.FLAG_SECURE)
                else window.clearFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE)
                WindowCompat.getInsetsController(window, window.decorView).apply {
                    isAppearanceLightStatusBars = !darkTheme
                    isAppearanceLightNavigationBars = !darkTheme
                }
            }
        }
        Box(Modifier.fillMaxSize()) {
        if (!startupSplashFinished) {
            StartupSplash(
                onSkip = {
                    if (activityStarted && !startupSplashFinished) minimumSplashTimeElapsed = true
                }
            )
        } else if (!startupReady || loading) {
            StartupLoadingScreen()
        } else if (locked) {
            VaultLockOverlay(
                authenticationAvailable = biometricAvailable,
                hideInRecents = hideInRecents,
                notice = authenticationNotice,
                onUnlock = {
                    authActivity?.let { activity ->
                        DeviceAuthentication.authenticate(
                            activity,
                            onSuccess = {
                                settings.setBackgroundedAtMillis(0L)
                                settings.setManualLockRequired(false)
                                loading = true
                                destination = Destination.Overview
                                locked = false
                                mainActivity?.reportVaultUnlocked(true)
                                authenticationNotice = null
                            },
                            onUnavailable = { authenticationNotice = "Authentication was cancelled or is unavailable. The vault remains locked." },
                            onFailure = { authenticationNotice = "Authentication was not recognized. Try again." }
                        )
                    }
                },
                onOpenDeviceSecurity = { openDeviceSecuritySettings(context) }
            )
        } else if (loadError != null && accounts.isEmpty() && persistedAccounts.isEmpty()) {
            StartupErrorScreen(
                message = loadError.orEmpty(),
                onRetry = {
                    loadError = null
                    loading = true
                    reloadVersion++
                }
            )
        } else {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = background,
            bottomBar = {
                if (destination != Destination.Form && destination != Destination.Details) {
                    NavigationBar(containerColor = surface) {
                        listOf(Destination.Overview, Destination.AllItems, Destination.Settings).forEach { item ->
                            val label = when (item) {
                                Destination.Overview -> "Overview"
                                Destination.AllItems -> "All Items"
                                else -> "Settings"
                            }
                            NavigationBarItem(
                                selected = destination == item,
                                onClick = { destination = item },
                                icon = {
                                    Icon(
                                        imageVector = when (item) {
                                            Destination.Overview -> Icons.Filled.Home
                                            Destination.AllItems -> Icons.AutoMirrored.Filled.List
                                            Destination.Settings -> Icons.Filled.Settings
                                            else -> Icons.Filled.Home
                                        },
                                        contentDescription = null,
                                        modifier = Modifier.size(24.dp)
                                    )
                                },
                                label = { Text(label) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = VaultRed,
                                    selectedTextColor = VaultRed,
                                    indicatorColor = VaultRed.copy(alpha = .14f),
                                    unselectedIconColor = VaultMuted,
                                    unselectedTextColor = VaultMuted
                                )
                            )
                        }
                    }
                }
            }
        ) { insets ->
            AnimatedContent(
                targetState = destination,
                modifier = Modifier.fillMaxSize().padding(insets),
                transitionSpec = { fadeIn(tween(210)) + slideInVertically(tween(210)) { it / 32 } togetherWith fadeOut(tween(140)) },
                label = "screen-transition"
            ) { current ->
                when (current) {
                    Destination.Overview -> OverviewScreen(
                        accounts = accounts,
                        onAddAccount = { editingAccount = null; openGeneratorOnForm = false; destination = Destination.Form },
                        onGeneratePassword = { editingAccount = null; openGeneratorOnForm = true; destination = Destination.Form },
                        onOpenItems = { destination = Destination.AllItems },
                        onOpenAccount = { selectedAccountId = it.id; destination = Destination.Details },
                        onLockVault = { lockVault(true) },
                        onEditAccount = { id ->
                            accounts.firstOrNull { it.id == id }?.let { editingAccount = it; openGeneratorOnForm = false; destination = Destination.Form }
                        }
                    )
                    Destination.AllItems -> AllItemsScreen(
                        accounts = accounts,
                        filters = accountFilters,
                        onFiltersChange = { accountFilters = it },
                        categories = categories,
                        onAddAccount = { editingAccount = null; openGeneratorOnForm = false; destination = Destination.Form },
                        onOpenAccount = { selectedAccountId = it.id; destination = Destination.Details },
                        onToggleFavorite = { item -> updateAccounts(accounts.map { if (it.id == item.id) it.copy(favorite = !it.favorite, updatedAt = System.currentTimeMillis()) else it }) }
                    )
                    Destination.Settings -> SettingsScreen(
                        themeMode = themeMode,
                        autoLockMinutes = autoLockMinutes,
                        biometricEnabled = biometricEnabled,
                        biometricAvailable = biometricAvailable,
                        biometricsEnrolled = biometricsEnrolled,
                        clipboardCleanupEnabled = clipboardCleanupEnabled,
                        clipboardTimeoutSeconds = clipboardTimeoutSeconds,
                        hideInRecents = hideInRecents,
                        passwordOptions = passwordOptions,
                        categories = categories,
                        accounts = accounts,
                        restoreUri = restoreUri,
                        onExportBackup = { passphrase ->
                            pendingExportPassphrase?.fill('\u0000')
                            pendingExportPassphrase = passphrase
                            Log.i(BACKUP_LOG_TAG, "Launching create-document picker")
                            try {
                                exportBackupLauncher.launch("NullVault-Backup.nvb")
                            } catch (error: Exception) {
                                Log.e(BACKUP_LOG_TAG, "Create picker launch failed (${error.javaClass.simpleName})")
                                passphrase.fill('\u0000')
                                pendingExportPassphrase = null
                                backupError = "Could not open the system save-file picker."
                            }
                        },
                        onPickRestoreBackup = {
                            Log.i(BACKUP_LOG_TAG, "Launching open-document picker")
                            try {
                                restoreBackupLauncher.launch(arrayOf("application/octet-stream", "application/vnd.nullvault.encrypted-backup", "*/*"))
                            } catch (error: Exception) {
                                Log.e(BACKUP_LOG_TAG, "Open picker launch failed (${error.javaClass.simpleName})")
                                backupError = "Could not open the system file picker."
                            }
                        },
                        onRestoreBackup = { uri, passphrase ->
                            restoreUri = null
                            backupWorking = true
                            coroutineScope.launch {
                                var stage = "opening selected document"
                                try {
                                    val backup = withContext(Dispatchers.IO) {
                                        val input = context.contentResolver.openInputStream(uri)
                                            ?: throw IllegalStateException("The selected backup file could not be opened.")
                                        Log.i(BACKUP_LOG_TAG, "Restore input stream opened")
                                        val bytes = input.use { it.readAtMost(MAX_BACKUP_SIZE_BYTES) }
                                        Log.i(BACKUP_LOG_TAG, "Restore file read; bytes=${bytes.size}")
                                        stage = "decrypting and validating backup"
                                        repository.readEncryptedBackup(bytes, passphrase)
                                    }
                                    restorePreview = backup
                                    backupError = null
                                    Log.i(BACKUP_LOG_TAG, "Restore backup validated")
                                } catch (error: Exception) {
                                    Log.e(BACKUP_LOG_TAG, "Restore backup failed at $stage (${error.javaClass.simpleName})")
                                    backupError = error.message ?: "Could not validate this encrypted backup."
                                } finally {
                                    passphrase.fill('\u0000')
                                    backupWorking = false
                                }
                            }
                        },
                        onDismissRestoreBackup = { restoreUri = null },
                        onThemeChange = {
                            themeMode = it
                            settings.setThemeMode(it)
                            mainActivity?.synchronizeLaunchTheme(it)
                        },
                        onAutoLockChange = { settings.setAutoLockMinutes(it); autoLockMinutes = it },
                        onBiometricChange = { enabled ->
                            if (!enabled) {
                                settings.setBiometricUnlockEnabled(false)
                                biometricEnabled = false
                            } else if (biometricAvailable) {
                                authActivity?.let { activity ->
                                    DeviceAuthentication.authenticate(
                                        activity,
                                        onSuccess = {
                                            settings.setBiometricUnlockEnabled(true)
                                            settings.setBackgroundedAtMillis(0L)
                                            biometricEnabled = true
                            mainActivity?.reportVaultUnlocked(true)
                                            authenticationNotice = null
                                        },
                                        onUnavailable = { authenticationNotice = "Device authentication did not complete. The setting was not changed." },
                                        onFailure = { authenticationNotice = "Authentication was not recognized. Try again." }
                                    )
                                }
                            }
                        },
                        onOpenDeviceSecuritySettings = { openDeviceSecuritySettings(context) },
                        onClipboardCleanupChange = { settings.setClipboardCleanupEnabled(it); clipboardCleanupEnabled = it },
                        onClipboardTimeoutChange = { settings.setClipboardTimeoutSeconds(it); clipboardTimeoutSeconds = it },
                        onHideInRecentsChange = { settings.setHideInRecents(it); hideInRecents = it },
                        onPasswordOptionsChange = { settings.setPasswordOptions(it); passwordOptions = it },
                        onAddCategory = { name ->
                            val updated = CategoryManagement.add(categories, name)
                            if (updated != null) {
                                if (settings.setCategories(updated)) categoryRevision++
                                else loadError = "Category settings could not be saved."
                            }
                        },
                        onRenameCategory = { old, new ->
                            val update = CategoryManagement.rename(categories, accounts, old, new)
                            if (update != null) updateAccounts(update.accounts) {
                                if (settings.setCategories(update.categories)) categoryRevision++
                                else loadError = "Category name changed for accounts, but the category list could not be saved."
                            }
                        },
                        onDeleteCategory = { name, destinationCategory ->
                            val update = CategoryManagement.delete(categories, accounts, name, destinationCategory)
                            if (update != null) updateAccounts(update.accounts) {
                                if (settings.setCategories(update.categories)) categoryRevision++
                                else loadError = "Accounts were reassigned, but the updated category list could not be saved."
                            }
                        },
                        onResetVault = {
                            updateAccounts(emptyList()) {
                                if (settings.setCustomCategories(emptyList())) categoryRevision++
                            }
                        }
                    )
                    Destination.Form -> AccountFormScreen(
                        account = editingAccount,
                        categories = categories,
                        generatorDefaults = passwordOptions,
                        openGeneratorOnLaunch = openGeneratorOnForm,
                        onCancel = { openGeneratorOnForm = false; destination = if (editingAccount == null) Destination.AllItems else Destination.Details },
                        onCopyGenerated = { copyPasswordToClipboard(context, it, clipboardCleanupEnabled, clipboardTimeoutSeconds) },
                        onSave = { account ->
                            val nextAccounts = if (editingAccount == null) accounts + account else accounts.map { if (it.id == account.id) account else it }
                            updateAccounts(nextAccounts) { openGeneratorOnForm = false; destination = Destination.AllItems }
                        }
                    )
                    Destination.Details -> selectedAccount?.let { account ->
                        AccountDetailsScreen(
                            account = account,
                            onBack = { destination = Destination.AllItems },
                            onEdit = { editingAccount = account; openGeneratorOnForm = false; destination = Destination.Form },
                            onDelete = { deleteTarget = account },
                            onToggleFavorite = { updateAccounts(accounts.map { if (it.id == account.id) it.copy(favorite = !it.favorite, updatedAt = System.currentTimeMillis()) else it }) },
                            onCopy = { label, value -> copyToClipboard(context, value, label) },
                            onCopyPassword = { copyPasswordToClipboard(context, it, clipboardCleanupEnabled, clipboardTimeoutSeconds) },
                            onCopyTotp = { copyPasswordToClipboard(context, it, clipboardCleanupEnabled, clipboardTimeoutSeconds, "Code") },
                            onUpdateTracker = { updated -> updateAccounts(accounts.map { if (it.id == updated.id) updated else it }) }
                        )
                    }
                }
            }
            if (!locked) {
            deleteTarget?.let { account ->
                AlertDialog(
                    onDismissRequest = { deleteTarget = null },
                    title = { Text("Delete account?") },
                    text = { Text("${account.service} · ${account.nickname} will be removed from this prototype vault.") },
                    confirmButton = {
                        TextButton(onClick = {
                            updateAccounts(accounts.filterNot { it.id == account.id }) {
                                deleteTarget = null
                                selectedAccountId = null
                                destination = Destination.AllItems
                            }
                        }) { Text("Delete", color = VaultRed) }
                    },
                    dismissButton = { TextButton(onClick = { deleteTarget = null }) { Text("Cancel") } }
                )
            }
            loadError?.let { error ->
                AlertDialog(
                    onDismissRequest = {},
                    title = { Text("Vault unavailable") },
                    text = { Text(error) },
                    confirmButton = { TextButton(onClick = { reloadVersion++ }) { Text("Retry") } }
                )
            }
            if (backupWorking) AlertDialog(
                onDismissRequest = {},
                title = { Text("Processing encrypted backup") },
                text = { Text("NullVault is validating or writing the selected backup file.") },
                confirmButton = {}
            )
            backupError?.let { error ->
                AlertDialog(
                    onDismissRequest = { backupError = null },
                    title = { Text("Backup not completed") },
                    text = { Text(error) },
                    confirmButton = { TextButton(onClick = { backupError = null }) { Text("OK") } }
                )
            }
            restorePreview?.let { backup ->
                AlertDialog(
                    onDismissRequest = { restorePreview = null },
                    title = { Text("Replace current vault?") },
                    text = { Text("This validated backup contains ${backup.accounts.size} accounts and ${backup.categories.size} categories. It will replace ${accounts.size} current accounts and category settings. This cannot be undone.") },
                    confirmButton = {
                        TextButton(onClick = {
                            backupWorking = true
                            coroutineScope.launch {
                                try {
                                    accountStorageMutex.withLock {
                                        withContext(Dispatchers.IO) { repository.restoreBackup(backup) }
                                    }
                                    accounts = backup.accounts
                                    persistedAccounts = backup.accounts
                                    accountWriteVersion++
                                    categoryRevision++
                                    restorePreview = null
                                    backupError = null
                                    destination = Destination.Overview
                                } catch (error: Exception) {
                                    backupError = error.message ?: "Could not restore this backup. Existing vault data was retained."
                                } finally {
                                    backupWorking = false
                                }
                            }
                        }) { Text("Replace vault") }
                    },
                    dismissButton = { TextButton(onClick = { restorePreview = null }) { Text("Cancel") } }
                )
            }
            }
        }
        }
        }
    }
}

@Composable
private fun StartupLoadingScreen() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
            CircularProgressIndicator(color = VaultRed)
            Text("Opening encrypted vault", color = MaterialTheme.colorScheme.onBackground)
        }
    }
}

@Composable
private fun StartupErrorScreen(message: String, onRetry: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Vault unavailable", color = MaterialTheme.colorScheme.onBackground, fontWeight = FontWeight.SemiBold)
            Text(message, color = MaterialTheme.colorScheme.secondary)
            TextButton(onClick = onRetry) { Text("Retry") }
        }
    }
}

@Composable
private fun StartupSplash(onSkip: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onSkip
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            EmptyVaultIllustration(illustrationHeight = 280.dp)
            Text(
                text = "Secure • Local • Private",
                color = MaterialTheme.colorScheme.secondary,
                fontSize = 13.sp
            )
        }
    }
}

private fun openDeviceSecuritySettings(context: android.content.Context) {
    val intent = Intent(AndroidSettings.ACTION_SECURITY_SETTINGS)
    runCatching { context.startActivity(intent) }
        .onFailure { runCatching { context.startActivity(Intent(AndroidSettings.ACTION_SETTINGS)) } }
}

private const val MAX_BACKUP_SIZE_BYTES = 16 * 1024 * 1024
private const val BACKUP_LOG_TAG = "NullVaultBackup"

/** Logs picker metadata without retaining or writing the user's full filename or URI. */
private fun logBackupDocumentMetadata(context: android.content.Context, operation: String, uri: Uri) {
    val resolver = context.contentResolver
    val mimeType = runCatching { resolver.getType(uri) }.getOrNull() ?: "unknown"
    var extension = "unknown"
    var size = "unknown"
    runCatching {
        resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)
            ?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameColumn = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (nameColumn >= 0) {
                        val name = cursor.getString(nameColumn).orEmpty()
                        extension = name.substringAfterLast('.', "").take(12).lowercase().ifBlank { "none" }
                    }
                    val sizeColumn = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (sizeColumn >= 0 && !cursor.isNull(sizeColumn)) size = cursor.getLong(sizeColumn).toString()
                }
            }
    }.onFailure { error ->
        Log.w(BACKUP_LOG_TAG, "$operation document metadata unavailable (${error.javaClass.simpleName})")
    }
    Log.i(BACKUP_LOG_TAG, "$operation document metadata: mime=$mimeType, extension=$extension, size=$size bytes")
}

private fun InputStream.readAtMost(maxBytes: Int): ByteArray {
    val output = ByteArrayOutputStream()
    val buffer = ByteArray(8192)
    var total = 0
    while (true) {
        val count = read(buffer)
        if (count < 0) break
        total += count
        if (total > maxBytes) throw IllegalArgumentException("Backup file is larger than the 16 MB limit.")
        output.write(buffer, 0, count)
    }
    return output.toByteArray()
}
