package com.example.nullvault.navigation

import com.example.nullvault.ui.theme.GlassStyle
import com.example.nullvault.ui.theme.AccentColor
import com.example.nullvault.data.model.BackupStatus
import android.app.Application
import android.content.SharedPreferences
import android.net.Uri
import android.os.SystemClock
import android.provider.OpenableColumns
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.nullvault.data.model.Account
import com.example.nullvault.data.model.AccountFilters
import com.example.nullvault.data.model.AiUsageTracker
import com.example.nullvault.data.model.AutoLockPolicy
import com.example.nullvault.data.model.CategoryManagement
import com.example.nullvault.data.model.CsvImportException
import com.example.nullvault.data.model.CsvImportResult
import com.example.nullvault.data.model.CsvImporter
import com.example.nullvault.data.model.PasswordHistory
import com.example.nullvault.data.model.VaultBackupData
import com.example.nullvault.data.repository.AccountRepository
import com.example.nullvault.data.repository.ThemeMode
import com.example.nullvault.data.repository.VaultSettingsRepository
import com.example.nullvault.data.repository.VaultStorageLock
import com.example.nullvault.utils.PassphraseOptions
import com.example.nullvault.utils.PasswordOptions
import com.example.nullvault.utils.clearExpiredPasswordClip
import com.example.nullvault.utils.clearPendingPasswordClip
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.InputStream

/**
 * Owns vault state and persistence. Survives configuration changes, so a rotation never
 * re-locks or reloads the vault; process death starts from the persisted lock policy.
 */
class VaultViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = AccountRepository(application)
    private val settings = VaultSettingsRepository(application)
    private val storageMutex = VaultStorageLock.mutex
    /** The repository revision this ViewModel's accounts were loaded from or last saved as. */
    private var loadedRevision = -1L

    // ---- Vault state -------------------------------------------------------------------------

    var accounts by mutableStateOf(emptyList<Account>())
        private set
    var categories by mutableStateOf(emptyList<String>())
        private set
    var locked by mutableStateOf(initialLockState())
        private set
    var loading by mutableStateOf(!locked)
        private set
    var startupReady by mutableStateOf(false)
        private set
    var loadError by mutableStateOf<String?>(null)
        private set
    var authenticationNotice by mutableStateOf<String?>(null)

    /** Changes on every lock and unlock so UI-held state (back stack, dialogs) starts fresh. */
    var sessionId by mutableIntStateOf(0)
        private set

    var accountFilters by mutableStateOf(AccountFilters())

    private var persistedAccounts = emptyList<Account>()
    private var accountWriteVersion = 0
    private var pendingAccountWrites = 0
    private var pendingManualLock: Boolean? = null

    // ---- Settings ----------------------------------------------------------------------------

    var themeMode by mutableStateOf(settings.themeMode())
        private set
    var biometricEnabled by mutableStateOf(settings.biometricUnlockEnabled())
        private set
    var autoLockMinutes by mutableStateOf(settings.autoLockMinutes())
        private set
    var clipboardCleanupEnabled by mutableStateOf(settings.clipboardCleanupEnabled())
        private set
    var clipboardTimeoutSeconds by mutableStateOf(settings.clipboardTimeoutSeconds())
        private set
    var hideInRecents by mutableStateOf(settings.hideInRecents())
        private set
    var passwordOptions by mutableStateOf(settings.passwordOptions())
        private set

    var accent by mutableStateOf(AccentColor.fromName(settings.accentName()))
        private set
    var glassEnabled by mutableStateOf(settings.glassEnabled())
        private set
    var glassStyle by mutableStateOf(GlassStyle.fromName(settings.glassStyleName()))
        private set

    // ---- Backup ------------------------------------------------------------------------------

    var restoreUri by mutableStateOf<Uri?>(null)
    var restorePreview by mutableStateOf<VaultBackupData?>(null)
    var backupError by mutableStateOf<String?>(null)
    var backupWorking by mutableStateOf(false)
        private set
    private var pendingExportPassphrase: CharArray? = null
    var lastBackupAt by mutableStateOf(settings.lastBackupAt())
        private set
    var backupReminderDays by mutableStateOf(settings.backupReminderDays())
        private set
    private var backupSnoozedUntil by mutableStateOf(settings.backupReminderSnoozedUntil())
    val backupReminderDue: Boolean
        get() = BackupStatus.reminderDue(accounts, lastBackupAt, backupReminderDays, backupSnoozedUntil, System.currentTimeMillis())

    // ---- CSV import --------------------------------------------------------------------------

    var importPreview by mutableStateOf<CsvImportResult?>(null)
    var importError by mutableStateOf<String?>(null)
    var importWorking by mutableStateOf(false)
        private set

    /** Locks the vault when another component (e.g. the Quick Settings tile) requests it. */
    private val manualLockListener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
        if (key == VaultSettingsRepository.KEY_MANUAL_LOCK_REQUIRED && settings.manualLockRequired() && !locked) {
            lockVault(manual = true)
        }
    }

    init {
        settings.registerListener(manualLockListener)
        refreshCategories()
        if (locked) startupReady = true else reload()
    }

    override fun onCleared() {
        settings.unregisterListener(manualLockListener)
        pendingExportPassphrase?.fill('\u0000')
    }

    private fun initialLockState(): Boolean = settings.manualLockRequired() || (
        settings.biometricUnlockEnabled() &&
            AutoLockPolicy.shouldLock(settings.backgroundedAtMillis(), SystemClock.elapsedRealtime(), settings.autoLockMinutes())
        )

    private fun refreshCategories() {
        categories = settings.categoriesFor(accounts)
    }

    // ---- Loading -----------------------------------------------------------------------------

    fun reload() {
        if (locked) {
            loading = false
            startupReady = true
            return
        }
        loading = true
        viewModelScope.launch {
            runCatching {
                storageMutex.withLock {
                    withContext(Dispatchers.IO) {
                        val loaded = repository.loadAccounts()
                        val now = System.currentTimeMillis()
                        val normalized = loaded.map { AiUsageTracker.advanceIfDue(it, now) }
                        if (normalized != loaded) repository.saveAccounts(normalized)
                        loadedRevision = repository.revision()
                        normalized
                    }
                }
            }.onSuccess {
                if (!locked) {
                    accounts = it
                    persistedAccounts = it
                    loadError = null
                    refreshCategories()
                }
            }.onFailure {
                loadError = it.message ?: "The vault could not be opened. Stored data was not reset."
            }
            loading = false
            startupReady = true
        }
    }

    fun retryLoad() {
        loadError = null
        reload()
    }

    // ---- Account changes ---------------------------------------------------------------------

    /** Optimistically shows [updated], persists it, and rolls back if encryption or storage fails. */
    fun updateAccounts(updated: List<Account>, onSaved: () -> Unit = {}) {
        if (pendingManualLock != null) return
        val writeVersion = ++accountWriteVersion
        pendingAccountWrites++
        accounts = updated
        refreshCategories()
        viewModelScope.launch {
            try {
                storageMutex.withLock {
                    withContext(Dispatchers.IO) {
                        repository.saveAccounts(updated)
                        loadedRevision = repository.revision()
                    }
                }
                persistedAccounts = updated
                if (!locked && writeVersion == accountWriteVersion) loadError = null
                if (!locked) onSaved()
            } catch (error: Exception) {
                if (!locked && writeVersion == accountWriteVersion) {
                    accounts = persistedAccounts
                    refreshCategories()
                }
                if (!locked) loadError = error.message ?: "The vault could not be saved. Existing data was retained."
            } finally {
                pendingAccountWrites--
                if (pendingAccountWrites == 0) {
                    pendingManualLock?.let { manual ->
                        pendingManualLock = null
                        performLock(manual)
                    }
                }
            }
        }
    }

    fun account(id: Long): Account? = accounts.firstOrNull { it.id == id }

    /** Saves a form edit; password history and change time are derived from the stored record. */
    fun saveAccount(account: Account, onSaved: () -> Unit = {}) {
        val existing = account(account.id)
        val prepared = PasswordHistory.applyEdit(existing, account)
        updateAccounts(if (existing != null) accounts.map { if (it.id == account.id) prepared else it } else accounts + prepared, onSaved)
    }

    fun replaceAccount(updated: Account) = updateAccounts(accounts.map { if (it.id == updated.id) updated else it })

    fun deleteAccount(id: Long, onDeleted: () -> Unit = {}) = updateAccounts(accounts.filterNot { it.id == id }, onDeleted)

    fun toggleFavorite(id: Long) = updateAccounts(accounts.map {
        if (it.id == id) it.copy(favorite = !it.favorite, updatedAt = System.currentTimeMillis()) else it
    })

    /** Adds imported accounts in one write. */
    fun addAccounts(newAccounts: List<Account>, onSaved: () -> Unit = {}) {
        if (newAccounts.isNotEmpty()) updateAccounts(accounts + newAccounts, onSaved)
    }

    // ---- Locking -----------------------------------------------------------------------------

    fun lockVault(manual: Boolean) {
        if (pendingAccountWrites > 0) pendingManualLock = pendingManualLock == true || manual
        else performLock(manual)
    }

    private fun performLock(manual: Boolean) {
        if (!biometricEnabled && !manual) return
        // Set first so listeners triggered by the settings writes below see the vault as locked.
        locked = true
        if (manual) {
            settings.setManualLockRequired(true)
            settings.setBackgroundedAtMillis(0L)
            clearPendingPasswordClip(getApplication())
        }
        accounts = emptyList()
        persistedAccounts = emptyList()
        accountFilters = AccountFilters()
        restorePreview = null
        restoreUri = null
        importPreview = null
        importError = null
        loadError = null
        backupError = null
        pendingExportPassphrase?.fill('\u0000')
        pendingExportPassphrase = null
        authenticationNotice = null
        sessionId++
    }

    fun onUnlocked() {
        settings.setBackgroundedAtMillis(0L)
        settings.setManualLockRequired(false)
        authenticationNotice = null
        locked = false
        sessionId++
        reload()
    }

    fun onActivityStopped(changingConfigurations: Boolean) {
        if (changingConfigurations) return
        settings.setBackgroundedAtMillis(SystemClock.elapsedRealtime())
        if (biometricEnabled && autoLockMinutes == 0) lockVault(manual = false)
    }

    fun onActivityStarted() {
        clearExpiredPasswordClip(getApplication())
        if (!locked && settings.manualLockRequired()) lockVault(manual = true)
        val backgroundedAt = settings.backgroundedAtMillis()
        if (biometricEnabled && backgroundedAt > 0L &&
            AutoLockPolicy.shouldLock(backgroundedAt, SystemClock.elapsedRealtime(), autoLockMinutes)
        ) lockVault(manual = false)
        settings.setBackgroundedAtMillis(0L)
        // Autofill may have saved a login while the app was in the background.
        if (!locked && !loading && pendingAccountWrites == 0 && loadedRevision >= 0 && repository.revision() != loadedRevision) reload()
    }

    // ---- Settings ----------------------------------------------------------------------------

    fun setTheme(mode: ThemeMode) {
        themeMode = mode
        settings.setThemeMode(mode)
    }

    fun setAutoLock(minutes: Int) {
        settings.setAutoLockMinutes(minutes)
        autoLockMinutes = settings.autoLockMinutes()
    }

    /** Call only after the user has authenticated successfully. */
    fun enableBiometric() {
        settings.setBiometricUnlockEnabled(true)
        settings.setBackgroundedAtMillis(0L)
        biometricEnabled = true
        authenticationNotice = null
    }

    fun disableBiometric() {
        settings.setBiometricUnlockEnabled(false)
        biometricEnabled = false
    }

    fun setClipboardCleanup(enabled: Boolean) {
        settings.setClipboardCleanupEnabled(enabled)
        clipboardCleanupEnabled = enabled
    }

    fun setClipboardTimeout(seconds: Int) {
        settings.setClipboardTimeoutSeconds(seconds)
        clipboardTimeoutSeconds = settings.clipboardTimeoutSeconds()
    }

    fun updateAccent(value: AccentColor) {
        settings.setAccentName(value.name)
        accent = value
    }

    fun updateGlass(enabled: Boolean) {
        settings.setGlassEnabled(enabled)
        glassEnabled = enabled
    }

    fun updateGlassStyle(value: GlassStyle) {
        settings.setGlassStyleName(value.name)
        glassStyle = value
    }

    fun updateBackupReminderDays(days: Int) {
        settings.setBackupReminderDays(days)
        backupReminderDays = days
    }

    fun snoozeBackupReminder() {
        backupSnoozedUntil = System.currentTimeMillis() + java.util.concurrent.TimeUnit.DAYS.toMillis(BackupStatus.SNOOZE_DAYS)
        settings.setBackupReminderSnoozedUntil(backupSnoozedUntil)
    }

    private fun markBackedUpAt(time: Long) {
        settings.setLastBackupAt(time)
        lastBackupAt = time
    }

    fun updateHideInRecents(enabled: Boolean) {
        settings.setHideInRecents(enabled)
        hideInRecents = enabled
    }

    var passphraseOptions by mutableStateOf(settings.passphraseOptions())
        private set
    var generatorPassphraseMode by mutableStateOf(settings.generatorPassphraseMode())
        private set

    fun updatePassphrasePreferences(passphraseMode: Boolean, options: PassphraseOptions) {
        runCatching { settings.setPassphrasePreferences(passphraseMode, options) }.onSuccess {
            generatorPassphraseMode = passphraseMode
            passphraseOptions = options
        }
    }

    fun updatePasswordOptions(options: PasswordOptions) {
        settings.setPasswordOptions(options)
        passwordOptions = options
    }

    // ---- Categories --------------------------------------------------------------------------

    fun addCategory(name: String) {
        val updated = CategoryManagement.add(categories, name) ?: return
        if (settings.setCategories(updated)) refreshCategories()
        else loadError = "Category settings could not be saved."
    }

    fun renameCategory(old: String, new: String) {
        val update = CategoryManagement.rename(categories, accounts, old, new) ?: return
        updateAccounts(update.accounts) {
            if (settings.setCategories(update.categories)) refreshCategories()
            else loadError = "Category name changed for accounts, but the category list could not be saved."
        }
    }

    fun deleteCategory(name: String, destination: String) {
        val update = CategoryManagement.delete(categories, accounts, name, destination) ?: return
        updateAccounts(update.accounts) {
            if (settings.setCategories(update.categories)) refreshCategories()
            else loadError = "Accounts were reassigned, but the updated category list could not be saved."
        }
    }

    fun resetVault() {
        updateAccounts(emptyList()) {
            if (settings.setCustomCategories(emptyList())) refreshCategories()
            markBackedUpAt(0L)
        }
    }

    // ---- Encrypted backup --------------------------------------------------------------------

    fun setPendingExportPassphrase(passphrase: CharArray?) {
        pendingExportPassphrase?.fill('\u0000')
        pendingExportPassphrase = passphrase
    }

    /** Called with the picker result; always consumes and wipes the pending passphrase. */
    fun writeBackup(uri: Uri?) {
        val passphrase = pendingExportPassphrase
        pendingExportPassphrase = null
        if (uri == null || passphrase == null) {
            passphrase?.fill('\u0000')
            return
        }
        logDocumentMetadata("create", uri)
        backupWorking = true
        viewModelScope.launch {
            var stage = "encrypting backup"
            // Taken first, so an edit made while the file is written still counts as not backed up.
            val startedAt = System.currentTimeMillis()
            try {
                val encrypted = storageMutex.withLock {
                    withContext(Dispatchers.IO) { repository.createEncryptedBackup(passphrase) }
                }
                stage = "opening destination stream"
                withContext(Dispatchers.IO) {
                    getApplication<Application>().contentResolver.openOutputStream(uri)?.use { it.write(encrypted) }
                        ?: throw IllegalStateException("The selected backup destination could not be opened.")
                }
                markBackedUpAt(startedAt)
                Log.i(BACKUP_LOG_TAG, "Create backup completed; bytes=${encrypted.size}")
                android.widget.Toast.makeText(getApplication(), "Encrypted backup saved", android.widget.Toast.LENGTH_SHORT).show()
            } catch (error: Exception) {
                Log.e(BACKUP_LOG_TAG, "Create backup failed at $stage (${error.javaClass.simpleName})")
                backupError = error.message ?: "Could not create encrypted backup."
            } finally {
                passphrase.fill('\u0000')
                backupWorking = false
            }
        }
    }

    fun onRestoreDocumentPicked(uri: Uri?) {
        if (uri != null) logDocumentMetadata("restore", uri)
        restoreUri = uri
    }

    fun readBackup(uri: Uri, passphrase: CharArray) {
        restoreUri = null
        backupWorking = true
        viewModelScope.launch {
            var stage = "opening selected document"
            try {
                val backup = withContext(Dispatchers.IO) {
                    val bytes = readDocument(uri, MAX_BACKUP_SIZE_BYTES)
                    stage = "decrypting and validating backup"
                    repository.readEncryptedBackup(bytes, passphrase)
                }
                restorePreview = backup
                backupError = null
            } catch (error: Exception) {
                Log.e(BACKUP_LOG_TAG, "Restore backup failed at $stage (${error.javaClass.simpleName})")
                backupError = error.message ?: "Could not validate this encrypted backup."
            } finally {
                passphrase.fill('\u0000')
                backupWorking = false
            }
        }
    }

    fun confirmRestore(backup: VaultBackupData, onRestored: () -> Unit) {
        backupWorking = true
        viewModelScope.launch {
            try {
                storageMutex.withLock {
                    withContext(Dispatchers.IO) {
                        repository.restoreBackup(backup)
                        loadedRevision = repository.revision()
                    }
                }
                accounts = backup.accounts
                persistedAccounts = backup.accounts
                accountWriteVersion++
                refreshCategories()
                restorePreview = null
                backupError = null
                onRestored()
            } catch (error: Exception) {
                backupError = error.message ?: "Could not restore this backup. Existing vault data was retained."
            } finally {
                backupWorking = false
            }
        }
    }

    fun onImportDocumentPicked(uri: Uri?) {
        if (uri == null || locked) return
        val snapshot = accounts
        val knownCategories = categories
        importWorking = true
        viewModelScope.launch {
            try {
                val result = withContext(Dispatchers.IO) {
                    val text = String(readDocument(uri, MAX_IMPORT_SIZE_BYTES), Charsets.UTF_8)
                    CsvImporter.import(text, snapshot, knownCategories)
                }
                if (result.items.isEmpty()) {
                    importError = "No new items were found in this file." +
                        (if (result.duplicatesSkipped > 0) " ${result.duplicatesSkipped} were already in your vault." else "")
                } else if (!locked) {
                    importPreview = result
                }
            } catch (error: CsvImportException) {
                importError = error.message
            } catch (error: Exception) {
                Log.e(BACKUP_LOG_TAG, "CSV import failed (${error.javaClass.simpleName})")
                importError = error.message ?: "The file could not be read."
            } finally {
                importWorking = false
            }
        }
    }

    fun confirmImport(result: CsvImportResult) {
        importPreview = null
        addAccounts(result.items) {
            android.widget.Toast.makeText(getApplication(), "Imported ${result.items.size} items", android.widget.Toast.LENGTH_SHORT).show()
        }
    }

    /** Reads a picked document on the IO dispatcher, refusing anything over [maxBytes]. */
    internal fun readDocument(uri: Uri, maxBytes: Int): ByteArray {
        val input = getApplication<Application>().contentResolver.openInputStream(uri)
            ?: throw IllegalStateException("The selected file could not be opened.")
        return input.use { it.readAtMost(maxBytes) }
    }

    /** Logs picker metadata without retaining or writing the user's full filename or URI. */
    private fun logDocumentMetadata(operation: String, uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            val resolver = getApplication<Application>().contentResolver
            val mimeType = runCatching { resolver.getType(uri) }.getOrNull() ?: "unknown"
            var extension = "unknown"
            var size = "unknown"
            runCatching {
                resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val nameColumn = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (nameColumn >= 0) {
                            extension = cursor.getString(nameColumn).orEmpty()
                                .substringAfterLast('.', "").take(12).lowercase().ifBlank { "none" }
                        }
                        val sizeColumn = cursor.getColumnIndex(OpenableColumns.SIZE)
                        if (sizeColumn >= 0 && !cursor.isNull(sizeColumn)) size = cursor.getLong(sizeColumn).toString()
                    }
                }
            }
            Log.i(BACKUP_LOG_TAG, "$operation document metadata: mime=$mimeType, extension=$extension, size=$size bytes")
        }
    }

    companion object {
        const val MAX_BACKUP_SIZE_BYTES = 16 * 1024 * 1024
        const val MAX_IMPORT_SIZE_BYTES = 8 * 1024 * 1024
        const val BACKUP_LOG_TAG = "NullVaultBackup"
    }
}

private fun InputStream.readAtMost(maxBytes: Int): ByteArray {
    val output = ByteArrayOutputStream()
    val buffer = ByteArray(8192)
    var total = 0
    while (true) {
        val count = read(buffer)
        if (count < 0) break
        total += count
        if (total > maxBytes) throw IllegalArgumentException("The selected file is larger than the ${maxBytes / (1024 * 1024)} MB limit.")
        output.write(buffer, 0, count)
    }
    return output.toByteArray()
}
