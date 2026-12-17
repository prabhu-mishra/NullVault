package com.example.nullvault.data.repository

import android.content.Context
import android.content.SharedPreferences
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import com.example.nullvault.data.model.Account
import com.example.nullvault.data.model.AiServiceTags
import com.example.nullvault.data.model.ItemType
import com.example.nullvault.data.model.PasswordHistoryEntry
import com.example.nullvault.data.model.VaultBackupData
import com.example.nullvault.utils.EncryptedBackup
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.nio.charset.StandardCharsets
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

class VaultStorageException(message: String, cause: Throwable? = null) : Exception(message, cause)

/** One lock for every read-modify-write of the vault in this process (app screens and autofill). */
object VaultStorageLock {
    val mutex = kotlinx.coroutines.sync.Mutex()
}

/** Account fields and notes are encrypted before they are persisted. */
class AccountRepository(
    context: Context,
    preferencesName: String = PREFERENCES_NAME
) {
    private val preferences: SharedPreferences = context.getSharedPreferences(preferencesName, Context.MODE_PRIVATE)
    private val cipher = KeystoreAccountCipher()

    @Synchronized
    @Throws(VaultStorageException::class)
    fun loadAccounts(): List<Account> {
        val encrypted = preferences.getString(KEY_ENCRYPTED_ACCOUNTS, null)
        val legacy = preferences.getString(KEY_LEGACY_ACCOUNTS, null)

        if (encrypted != null) {
            val decrypted = runCatching { cipher.decrypt(encrypted) }
            if (decrypted.isSuccess) {
                val plaintext = decrypted.getOrThrow()
                val accounts = try {
                    parseAccounts(plaintext)
                } catch (error: Exception) {
                    throw VaultStorageException("Encrypted account data is invalid. Stored data was not reset.", error)
                }
                if (legacy != null) {
                    if (!legacyDataMatches(legacy, plaintext)) throw VaultStorageException("Legacy data differs from the verified encrypted vault. No data was changed.")
                    if (!preferences.edit().remove(KEY_LEGACY_ACCOUNTS).commit()) {
                        throw VaultStorageException("Encrypted vault opened, but legacy cleanup could not be completed.")
                    }
                }
                return accounts
            }
            // An interrupted migration may still have its plaintext source to safely retry from.
            if (legacy == null) throw VaultStorageException("The encrypted vault could not be opened. Stored data was not reset.", decrypted.exceptionOrNull())
        }

        if (legacy == null) return emptyList()
        return migrateLegacyAccounts(legacy)
    }

    /** Increases on every write, so a screen holding an older copy can tell it must reload. */
    fun revision(): Long = preferences.getLong(KEY_REVISION, 0L)

    @Synchronized
    @Throws(VaultStorageException::class)
    fun saveAccounts(accounts: List<Account>) {
        val plaintext = serializeAccounts(accounts)
        val envelope = try {
            cipher.encrypt(plaintext).also { encrypted ->
                check(cipher.decrypt(encrypted) == plaintext) { "Encrypted vault read-back did not match." }
            }
        } catch (error: Exception) {
            throw VaultStorageException("Could not safely encrypt and verify the account data.", error)
        }
        if (!preferences.edit()
                .putString(KEY_ENCRYPTED_ACCOUNTS, envelope)
                .remove(KEY_LEGACY_ACCOUNTS)
                .putLong(KEY_REVISION, revision() + 1)
                .commit()
        ) {
            throw VaultStorageException("Could not save the encrypted vault. Existing data was retained.")
        }
    }

    /** Persist both parts of a validated restore in one preferences transaction. */
    @Synchronized
    @Throws(VaultStorageException::class)
    fun restoreBackup(backup: VaultBackupData) {
        val plaintext = serializeAccounts(backup.accounts)
        val envelope = try {
            cipher.encrypt(plaintext).also { encrypted ->
                check(cipher.decrypt(encrypted) == plaintext) { "Encrypted vault read-back did not match." }
            }
        } catch (error: Exception) {
            throw VaultStorageException("Could not safely encrypt and verify the restored account data.", error)
        }

        val categories = backup.categories.map(String::trim)
            .filter(String::isNotBlank)
            .distinctBy(String::lowercase)
        val categoriesJson = JSONArray().apply { categories.forEach(::put) }.toString()
        val customCategoriesJson = JSONArray().apply {
            categories.filterNot { name -> DEFAULT_CATEGORIES.any { it.equals(name, ignoreCase = true) } }
                .forEach(::put)
        }.toString()
        val committed = preferences.edit()
            .putString(KEY_ENCRYPTED_ACCOUNTS, envelope)
            .remove(KEY_LEGACY_ACCOUNTS)
            .putString(KEY_CATEGORY_CONFIGURATION, categoriesJson)
            .putString(KEY_CUSTOM_CATEGORIES, customCategoriesJson)
            .putLong(KEY_REVISION, revision() + 1)
            .commit()
        if (!committed) {
            throw VaultStorageException("Could not safely restore the backup. Existing vault data was retained.")
        }
    }

    @Synchronized
    fun createEncryptedBackup(passphrase: CharArray): ByteArray {
        val categories = try {
            val configured = preferences.getString(KEY_CATEGORY_CONFIGURATION, null)
            if (configured != null) {
                JSONArray(configured)
            } else {
                val legacy = JSONArray(preferences.getString("custom_categories", "[]"))
                JSONArray(DEFAULT_CATEGORIES.filterNot { default ->
                    (0 until legacy.length()).any { legacy.optString(it).equals(default, true) }
                } + (0 until legacy.length()).map { legacy.getString(it) })
            }
        } catch (error: Exception) {
            throw VaultStorageException("Custom category settings could not be read; backup was not created.", error)
        }
        val legacyCategories = JSONArray().apply {
            (0 until categories.length()).map { categories.getString(it) }
                .filterNot { candidate -> DEFAULT_CATEGORIES.any { it.equals(candidate, true) } }
                .forEach { put(it) }
        }
        val payload = JSONObject()
            .put("format", BACKUP_FORMAT)
            .put("accounts", JSONArray(serializeAccounts(loadAccounts())))
            .put("categories", categories)
            .put("customCategories", legacyCategories)
            .toString()
        return EncryptedBackup.encrypt(payload, passphrase)
    }

    fun readEncryptedBackup(container: ByteArray, passphrase: CharArray): VaultBackupData {
        val plaintext = try {
            EncryptedBackup.decrypt(container, passphrase)
        } catch (error: Exception) {
            throw VaultStorageException("Backup could not be decrypted. Check the passphrase and file.", error)
        }
        return try {
            val payload = JSONObject(plaintext)
            if (payload.getString("format") != BACKUP_FORMAT) throw IllegalArgumentException("Unsupported backup content.")
            val accounts = parseAccounts(payload.getJSONArray("accounts").toString(), missingTimestamp = 0L)
            require(accounts.map { it.id }.distinct().size == accounts.size) { "Backup contains duplicate account IDs." }
            val categoriesJson = if (payload.has("categories")) payload.getJSONArray("categories") else {
                val oldCustom = payload.optJSONArray("customCategories") ?: JSONArray()
                JSONArray(DEFAULT_CATEGORIES.filterNot { default ->
                    (0 until oldCustom.length()).any { oldCustom.optString(it).equals(default, true) }
                } + (0 until oldCustom.length()).map { oldCustom.getString(it) })
            }
            val categories = (0 until categoriesJson.length()).map { categoriesJson.getString(it).trim() }
                .filter(String::isNotBlank)
                .distinctBy { it.lowercase() }
            VaultBackupData(accounts, categories)
        } catch (error: Exception) {
            throw VaultStorageException("Backup content is invalid. The current vault was not changed.", error)
        }
    }

    fun loadDarkTheme(): Boolean = preferences.getBoolean(KEY_DARK_THEME, true)

    fun saveDarkTheme(isDark: Boolean) {
        preferences.edit().putBoolean(KEY_DARK_THEME, isDark).apply()
    }

    private fun migrateLegacyAccounts(legacy: String): List<Account> {
        val accounts = try {
            parseAccounts(legacy)
        } catch (error: Exception) {
            throw VaultStorageException("Legacy account data could not be read. It has been preserved for recovery.", error)
        }
        val normalized = serializeAccounts(accounts)
        val envelope = try {
            cipher.encrypt(normalized).also { encrypted ->
                check(cipher.decrypt(encrypted) == normalized) { "Legacy migration read-back did not match." }
            }
        } catch (error: Exception) {
            throw VaultStorageException("Legacy data could not be encrypted and verified. The original copy was preserved.", error)
        }
        if (!preferences.edit().putString(KEY_ENCRYPTED_ACCOUNTS, envelope).commit()) {
            throw VaultStorageException("Could not save the verified encrypted vault. The original copy was preserved.")
        }
        // Remove plaintext only after ciphertext was committed and then decrypted byte-for-byte above.
        if (!preferences.edit().remove(KEY_LEGACY_ACCOUNTS).commit()) {
            throw VaultStorageException("Encrypted data was verified, but legacy cleanup failed. Data remains recoverable.")
        }
        return accounts
    }

    private fun legacyDataMatches(legacy: String, encrypted: String): Boolean {
        val legacyJson = JSONArray(legacy)
        val hasTimestamps = (0 until legacyJson.length()).all { index ->
            legacyJson.getJSONObject(index).has("createdAt") && legacyJson.getJSONObject(index).has("updatedAt")
        }
        val legacyAccounts = parseAccounts(legacy, missingTimestamp = 0L)
        val encryptedAccounts = parseAccounts(encrypted, missingTimestamp = 0L)
        return if (hasTimestamps) legacyAccounts == encryptedAccounts else {
            legacyAccounts.map { it.copy(createdAt = 0L, updatedAt = 0L) } ==
                encryptedAccounts.map { it.copy(createdAt = 0L, updatedAt = 0L) }
        }
    }

    private fun parseAccounts(raw: String, missingTimestamp: Long = System.currentTimeMillis()): List<Account> {
        val json = JSONArray(raw)
        return (0 until json.length()).map { index ->
            val item = json.getJSONObject(index)
            val createdAt = item.optLong("createdAt", missingTimestamp)
            val aiServiceTags = AiServiceTags.normalize(
                item.optJSONArray("aiServiceTags")?.let { tags ->
                    (0 until tags.length()).mapNotNull { tags.optString(it).takeIf(String::isNotBlank) }
                }.orEmpty()
            )
            Account(
                id = item.getLong("id"),
                service = item.getString("service"),
                nickname = item.optString("nickname"),
                username = item.optString("username"),
                password = item.optString("password"),
                url = item.optString("url"),
                category = item.optString("category").ifBlank { "Other" },
                notes = item.optString("notes"),
                favorite = item.optBoolean("favorite"),
                createdAt = createdAt,
                updatedAt = item.optLong("updatedAt", createdAt),
                demoKey = item.optString("demoKey").takeUnless { it.isBlank() || it == "null" },
                aiServiceTags = aiServiceTags,
                aiUsageTrackingEnabled = item.optBoolean("aiUsageTrackingEnabled", false) && aiServiceTags.isNotEmpty(),
                aiResetDay = if (item.isNull("aiResetDay")) null else item.optInt("aiResetDay").takeIf { it in 1..31 },
                aiNextResetAtMillis = if (item.isNull("aiNextResetAtMillis")) null else item.optLong("aiNextResetAtMillis"),
                aiLimitReached = item.optBoolean("aiLimitReached", false),
                totpSecret = item.optString("totpSecret"),
                passwordUpdatedAt = item.optLong("passwordUpdatedAt", createdAt),
                passwordHistory = item.optJSONArray("passwordHistory")?.let { history ->
                    (0 until history.length()).mapNotNull { history.optJSONObject(it) }.map { entry ->
                        PasswordHistoryEntry(entry.getString("password"), entry.optLong("replacedAt", 0L))
                    }
                }.orEmpty(),
                itemType = ItemType.fromName(item.optString("itemType").takeIf(String::isNotBlank)),
                cardholderName = item.optString("cardholderName"),
                cardNumber = item.optString("cardNumber"),
                cardExpiry = item.optString("cardExpiry"),
                cardSecurityCode = item.optString("cardSecurityCode"),
                cardPin = item.optString("cardPin"),
                wifiSecurity = item.optString("wifiSecurity")
            )
        }
    }

    private fun serializeAccounts(accounts: List<Account>): String = JSONArray().apply {
        accounts.forEach { account ->
            put(
                JSONObject()
                    .put("id", account.id)
                    .put("service", account.service)
                    .put("nickname", account.nickname)
                    .put("username", account.username)
                    .put("password", account.password)
                    .put("url", account.url)
                    .put("category", account.category)
                    .put("notes", account.notes)
                    .put("favorite", account.favorite)
                    .put("createdAt", account.createdAt)
                    .put("updatedAt", account.updatedAt)
                    .put("demoKey", account.demoKey ?: JSONObject.NULL)
                    .put("aiServiceTags", JSONArray(AiServiceTags.normalize(account.aiServiceTags)))
                    .put("aiUsageTrackingEnabled", account.aiUsageTrackingEnabled)
                    .put("aiResetDay", account.aiResetDay ?: JSONObject.NULL)
                    .put("aiNextResetAtMillis", account.aiNextResetAtMillis ?: JSONObject.NULL)
                    .put("aiLimitReached", account.aiLimitReached)
                    .put("totpSecret", account.totpSecret)
                    .put("passwordUpdatedAt", account.passwordUpdatedAt)
                    .put("itemType", account.itemType.name)
                    .put("cardholderName", account.cardholderName)
                    .put("cardNumber", account.cardNumber)
                    .put("cardExpiry", account.cardExpiry)
                    .put("cardSecurityCode", account.cardSecurityCode)
                    .put("cardPin", account.cardPin)
                    .put("wifiSecurity", account.wifiSecurity)
                    .put("passwordHistory", JSONArray().apply {
                        account.passwordHistory.forEach { entry ->
                            put(JSONObject().put("password", entry.password).put("replacedAt", entry.replacedAt))
                        }
                    })
            )
        }
    }.toString()

    private class KeystoreAccountCipher {
        fun encrypt(plaintext: String): String {
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
            cipher.updateAAD(AAD)
            val encrypted = cipher.doFinal(plaintext.toByteArray(StandardCharsets.UTF_8))
            val envelope = ByteArrayOutputStream().apply {
                write(cipher.iv)
                write(encrypted)
            }.toByteArray()
            return Base64.encodeToString(envelope, Base64.NO_WRAP)
        }

        fun decrypt(encoded: String): String {
            val envelope = Base64.decode(encoded, Base64.NO_WRAP)
            if (envelope.size <= GCM_IV_LENGTH + GCM_TAG_LENGTH / 8) throw IllegalArgumentException("Encrypted vault payload is truncated.")
            val iv = envelope.copyOfRange(0, GCM_IV_LENGTH)
            val encrypted = envelope.copyOfRange(GCM_IV_LENGTH, envelope.size)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(GCM_TAG_LENGTH, iv))
            cipher.updateAAD(AAD)
            return String(cipher.doFinal(encrypted), StandardCharsets.UTF_8)
        }

        private fun getOrCreateKey(): SecretKey {
            val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
            val existing = keyStore.getKey(KEY_ALIAS, null) as? SecretKey
            if (existing != null) return existing
            val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
            generator.init(
                KeyGenParameterSpec.Builder(KEY_ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                    .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                    .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                    .setKeySize(256)
                    .setRandomizedEncryptionRequired(true)
                    .build()
            )
            return generator.generateKey()
        }

        private companion object {
            const val ANDROID_KEYSTORE = "AndroidKeyStore"
            const val KEY_ALIAS = "nullvault_account_data_v1"
            const val TRANSFORMATION = "AES/GCM/NoPadding"
            const val GCM_IV_LENGTH = 12
            const val GCM_TAG_LENGTH = 128
            // Stable on purpose: changing this breaks decryption of existing encrypted vaults. It names
            // the app's first application ID and does not follow later changes to it.
            val AAD = "com.example.nullvauilt:accounts:v1".toByteArray(StandardCharsets.UTF_8)
        }
    }

    private companion object {
        const val PREFERENCES_NAME = "nullvault"
        const val KEY_ENCRYPTED_ACCOUNTS = "accounts_encrypted_v1"
        const val KEY_LEGACY_ACCOUNTS = "accounts"
        const val KEY_CATEGORY_CONFIGURATION = "category_configuration_v1"
        const val KEY_CUSTOM_CATEGORIES = "custom_categories"
        const val KEY_DARK_THEME = "dark"
        const val KEY_REVISION = "accounts_revision"
        const val BACKUP_FORMAT = "nullvault-backup-v1"
        val DEFAULT_CATEGORIES = listOf("Personal", "Work", "Social", "Finance", "Shopping", "Gaming", "Other")
    }
}
