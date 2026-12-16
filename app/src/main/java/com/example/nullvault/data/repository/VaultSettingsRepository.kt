package com.example.nullvault.data.repository

import android.content.Context
import android.content.SharedPreferences
import com.example.nullvault.data.model.Account
import com.example.nullvault.data.model.BackupStatus
import com.example.nullvault.utils.PassphraseOptions
import com.example.nullvault.utils.PasswordOptions
import org.json.JSONArray

enum class ThemeMode { Dark, Light, System }

class VaultSettingsRepository(context: Context, preferencesName: String = "nullvault") {
    private val preferences: SharedPreferences = context.getSharedPreferences(preferencesName, Context.MODE_PRIVATE)

    /** Note: SharedPreferences keeps only a weak reference; the caller must hold [listener]. */
    fun registerListener(listener: SharedPreferences.OnSharedPreferenceChangeListener) =
        preferences.registerOnSharedPreferenceChangeListener(listener)

    fun unregisterListener(listener: SharedPreferences.OnSharedPreferenceChangeListener) =
        preferences.unregisterOnSharedPreferenceChangeListener(listener)

    fun themeMode(): ThemeMode = when (preferences.getString(KEY_THEME_MODE, null)) {
        ThemeMode.Light.name -> ThemeMode.Light
        ThemeMode.System.name -> ThemeMode.System
        ThemeMode.Dark.name -> ThemeMode.Dark
        else -> if (preferences.getBoolean("dark", true)) ThemeMode.Dark else ThemeMode.Light
    }

    fun setThemeMode(mode: ThemeMode) {
        preferences.edit().putString(KEY_THEME_MODE, mode.name).putBoolean("dark", mode != ThemeMode.Light).apply()
    }

    fun accentName(): String? = preferences.getString(KEY_ACCENT, null)
    fun setAccentName(value: String) { preferences.edit().putString(KEY_ACCENT, value).apply() }

    fun glassEnabled(): Boolean = preferences.getBoolean(KEY_GLASS, false)
    fun setGlassEnabled(value: Boolean) { preferences.edit().putBoolean(KEY_GLASS, value).apply() }

    fun glassStyleName(): String? = preferences.getString(KEY_GLASS_STYLE, null)
    fun setGlassStyleName(value: String) { preferences.edit().putString(KEY_GLASS_STYLE, value).apply() }

    /** When a backup file was last written, or 0. */
    fun lastBackupAt(): Long = preferences.getLong(KEY_LAST_BACKUP_AT, 0L)
    fun setLastBackupAt(value: Long) { preferences.edit().putLong(KEY_LAST_BACKUP_AT, value).apply() }

    fun backupReminderDays(): Int = preferences.getInt(KEY_BACKUP_REMINDER_DAYS, BackupStatus.DEFAULT_REMINDER_DAYS).coerceAtLeast(0)
    fun setBackupReminderDays(value: Int) { preferences.edit().putInt(KEY_BACKUP_REMINDER_DAYS, value).apply() }

    fun backupReminderSnoozedUntil(): Long = preferences.getLong(KEY_BACKUP_SNOOZED_UNTIL, 0L)
    fun setBackupReminderSnoozedUntil(value: Long) { preferences.edit().putLong(KEY_BACKUP_SNOOZED_UNTIL, value).apply() }

    fun autoLockMinutes(): Int = preferences.getInt(KEY_AUTO_LOCK_MINUTES, 5).coerceIn(0, 60)
    fun setAutoLockMinutes(value: Int) { preferences.edit().putInt(KEY_AUTO_LOCK_MINUTES, value.coerceIn(0, 60)).apply() }

    /** Persisted so a process recreation cannot erase the time spent outside the app. */
    fun backgroundedAtMillis(): Long = preferences.getLong(KEY_BACKGROUNDED_AT, 0L)
    fun setBackgroundedAtMillis(value: Long) {
        preferences.edit().putLong(KEY_BACKGROUNDED_AT, value.coerceAtLeast(0L)).commit()
    }

    fun biometricUnlockEnabled(): Boolean = preferences.getBoolean(KEY_BIOMETRIC_UNLOCK, false)
    fun setBiometricUnlockEnabled(value: Boolean) { preferences.edit().putBoolean(KEY_BIOMETRIC_UNLOCK, value).apply() }

    fun manualLockRequired(): Boolean = preferences.getBoolean(KEY_MANUAL_LOCK_REQUIRED, false)
    fun setManualLockRequired(value: Boolean) { preferences.edit().putBoolean(KEY_MANUAL_LOCK_REQUIRED, value).commit() }

    fun clipboardCleanupEnabled(): Boolean = preferences.getBoolean(KEY_CLIPBOARD_CLEANUP, true)
    fun setClipboardCleanupEnabled(value: Boolean) { preferences.edit().putBoolean(KEY_CLIPBOARD_CLEANUP, value).apply() }

    fun clipboardTimeoutSeconds(): Int = preferences.getInt(KEY_CLIPBOARD_TIMEOUT_SECONDS, 60).coerceIn(15, 600)
    fun setClipboardTimeoutSeconds(value: Int) { preferences.edit().putInt(KEY_CLIPBOARD_TIMEOUT_SECONDS, value.coerceIn(15, 600)).apply() }

    fun hideInRecents(): Boolean = preferences.getBoolean(KEY_HIDE_IN_RECENTS, true)
    fun setHideInRecents(value: Boolean) { preferences.edit().putBoolean(KEY_HIDE_IN_RECENTS, value).apply() }

    fun passwordOptions(): PasswordOptions = PasswordOptions(
        length = preferences.getInt(KEY_PASSWORD_LENGTH, 20).coerceIn(8, 128),
        uppercase = preferences.getBoolean(KEY_PASSWORD_UPPER, true),
        lowercase = preferences.getBoolean(KEY_PASSWORD_LOWER, true),
        numbers = preferences.getBoolean(KEY_PASSWORD_NUMBERS, true),
        symbols = preferences.getBoolean(KEY_PASSWORD_SYMBOLS, true),
        symbolSet = PasswordOptions.cleanSymbols(preferences.getString(KEY_PASSWORD_SYMBOL_SET, null).orEmpty())
            .ifEmpty { PasswordOptions.DEFAULT_SYMBOLS }
    )

    fun passphraseOptions(): PassphraseOptions {
        val separator = preferences.getString(KEY_PASSPHRASE_SEPARATOR, null)
        return PassphraseOptions(
            wordCount = preferences.getInt(KEY_PASSPHRASE_WORDS, 5).coerceIn(PassphraseOptions.MIN_WORDS, PassphraseOptions.MAX_WORDS),
            separator = separator?.takeIf { it in PassphraseOptions.SEPARATORS } ?: "-",
            capitalize = preferences.getBoolean(KEY_PASSPHRASE_CAPITALIZE, true),
            includeNumber = preferences.getBoolean(KEY_PASSPHRASE_NUMBER, true)
        )
    }

    /** Whether the generator last produced a passphrase rather than a password. */
    fun generatorPassphraseMode(): Boolean = preferences.getBoolean(KEY_GENERATOR_PASSPHRASE_MODE, false)

    fun setPassphrasePreferences(passphraseMode: Boolean, options: PassphraseOptions) {
        options.validate()
        preferences.edit()
            .putBoolean(KEY_GENERATOR_PASSPHRASE_MODE, passphraseMode)
            .putInt(KEY_PASSPHRASE_WORDS, options.wordCount)
            .putString(KEY_PASSPHRASE_SEPARATOR, options.separator)
            .putBoolean(KEY_PASSPHRASE_CAPITALIZE, options.capitalize)
            .putBoolean(KEY_PASSPHRASE_NUMBER, options.includeNumber)
            .apply()
    }

    fun setPasswordOptions(options: PasswordOptions) {
        options.validate()
        preferences.edit()
            .putInt(KEY_PASSWORD_LENGTH, options.length)
            .putBoolean(KEY_PASSWORD_UPPER, options.uppercase)
            .putBoolean(KEY_PASSWORD_LOWER, options.lowercase)
            .putBoolean(KEY_PASSWORD_NUMBERS, options.numbers)
            .putBoolean(KEY_PASSWORD_SYMBOLS, options.symbols)
            .putString(KEY_PASSWORD_SYMBOL_SET, options.symbolSet)
            .apply()
    }

    /** Full user-managed category configuration. Existing defaults/custom categories migrate once. */
    @Synchronized
    fun categories(): List<String> {
        val saved = preferences.getString(KEY_CATEGORY_CONFIGURATION, null)
        if (saved != null) return parseCategoryList(saved) ?: emptyList()

        val legacyCustom = preferences.getString(KEY_CUSTOM_CATEGORIES, "[]")
        val migrated = (DEFAULT_CATEGORIES + (parseCategoryList(legacyCustom) ?: emptyList()))
            .distinctBy { it.lowercase() }
        setCategories(migrated)
        return migrated
    }

    fun categoriesFor(accounts: List<Account>): List<String> {
        val inUse = accounts.map { it.category.trim() }.filter(String::isNotBlank)
        return (categories() + inUse).distinctBy { it.lowercase() }
    }

    @Synchronized
    fun setCategories(categories: List<String>): Boolean {
        val values = categories.map(String::trim).filter(String::isNotBlank).distinctBy { it.lowercase() }
        val json = JSONArray().apply { values.forEach { put(it) } }
        return preferences.edit()
            .putString(KEY_CATEGORY_CONFIGURATION, json.toString())
            .putString(KEY_CUSTOM_CATEGORIES, JSONArray().apply {
                values.filterNot { name -> DEFAULT_CATEGORIES.any { it.equals(name, true) } }.forEach { put(it) }
            }.toString())
            .commit()
    }

    /** Compatibility entry point for existing call sites and older backup metadata. */
    fun customCategories(): List<String> = categories().filterNot { name -> DEFAULT_CATEGORIES.any { it.equals(name, true) } }

    fun setCustomCategories(categories: List<String>): Boolean {
        return setCategories(DEFAULT_CATEGORIES.filterNot { default -> categories.any { it.equals(default, true) } } + categories)
    }

    private fun parseCategoryList(raw: String?): List<String>? = runCatching {
        val values = JSONArray(raw ?: "[]")
        (0 until values.length()).map { values.getString(it).trim() }
            .filter(String::isNotBlank)
            .distinctBy { it.lowercase() }
    }.getOrNull()

    companion object {
        const val KEY_MANUAL_LOCK_REQUIRED = "manual_lock_required"
        private val DEFAULT_CATEGORIES = listOf("Personal", "Work", "Social", "Finance", "Shopping", "Gaming", "Other")
        private const val KEY_THEME_MODE = "theme_mode"
        private const val KEY_ACCENT = "accent_color"
        private const val KEY_GLASS = "glass_effect"
        private const val KEY_GLASS_STYLE = "glass_style"
        private const val KEY_LAST_BACKUP_AT = "last_backup_at"
        private const val KEY_BACKUP_REMINDER_DAYS = "backup_reminder_days"
        private const val KEY_BACKUP_SNOOZED_UNTIL = "backup_reminder_snoozed_until"
        private const val KEY_AUTO_LOCK_MINUTES = "auto_lock_minutes"
        private const val KEY_BACKGROUNDED_AT = "backgrounded_at_millis"
        private const val KEY_BIOMETRIC_UNLOCK = "biometric_unlock"
        private const val KEY_CLIPBOARD_CLEANUP = "clipboard_cleanup"
        private const val KEY_CLIPBOARD_TIMEOUT_SECONDS = "clipboard_timeout_seconds"
        private const val KEY_HIDE_IN_RECENTS = "hide_in_recents"
        private const val KEY_PASSWORD_LENGTH = "password_length"
        private const val KEY_PASSWORD_UPPER = "password_upper"
        private const val KEY_PASSWORD_LOWER = "password_lower"
        private const val KEY_PASSWORD_NUMBERS = "password_numbers"
        private const val KEY_PASSWORD_SYMBOLS = "password_symbols"
        private const val KEY_PASSWORD_SYMBOL_SET = "password_symbol_set"
        private const val KEY_GENERATOR_PASSPHRASE_MODE = "generator_passphrase_mode"
        private const val KEY_PASSPHRASE_WORDS = "passphrase_words"
        private const val KEY_PASSPHRASE_SEPARATOR = "passphrase_separator"
        private const val KEY_PASSPHRASE_CAPITALIZE = "passphrase_capitalize"
        private const val KEY_PASSPHRASE_NUMBER = "passphrase_number"
        private const val KEY_CUSTOM_CATEGORIES = "custom_categories"
        private const val KEY_CATEGORY_CONFIGURATION = "category_configuration_v1"
    }
}
