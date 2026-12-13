package com.example.nullvault

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.nullvault.data.model.Account
import com.example.nullvault.data.repository.AccountRepository
import com.example.nullvault.data.repository.VaultStorageException
import com.example.nullvault.data.repository.VaultSettingsRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.util.UUID

@RunWith(AndroidJUnit4::class)
class AccountRepositorySecurityTest {
    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext

    @Test
    fun accountCreateEditDeleteKeepsStableIdsWithDuplicateServices() {
        val preferenceName = "nullvault_crud_test_${UUID.randomUUID()}"
        val preferences = context.getSharedPreferences(preferenceName, 0)
        val repository = AccountRepository(context, preferenceName)
        val personal = Account(501, "GitHub", "Personal", "personal-user", "test-only-one", "https://github.com", "Social", "", false)
        val work = Account(502, "GitHub", "Work", "work-user", "test-only-two", "https://github.com", "Work", "", false)
        try {
            repository.saveAccounts(listOf(personal, work))
            assertEquals(setOf(501L, 502L), repository.loadAccounts().map { it.id }.toSet())

            val updatedWork = work.copy(nickname = "Engineering", password = "updated-test-only", updatedAt = 999L)
            repository.saveAccounts(repository.loadAccounts().map { if (it.id == work.id) updatedWork else it })
            assertEquals(listOf(personal, updatedWork), repository.loadAccounts())

            repository.saveAccounts(repository.loadAccounts().filterNot { it.id == personal.id })
            assertEquals(listOf(updatedWork), repository.loadAccounts())
        } finally {
            preferences.edit().clear().commit()
        }
    }

    @Test
    fun legacyAccountsMigrateOnlyAfterEncryptedReadback() {
        val preferenceName = "nullvault_migration_test_${UUID.randomUUID()}"
        val preferences = context.getSharedPreferences(preferenceName, 0)
        val legacy = """[{"id":44,"service":"Example","nickname":"Test","username":"test@example.com","password":"test-only-secret","url":"https://example.test","category":"Work","notes":"migration test","favorite":true}]"""
        preferences.edit().putString("accounts", legacy).commit()

        try {
            val repository = AccountRepository(context, preferenceName)
            val account = repository.loadAccounts().single()

            assertEquals(44L, account.id)
            assertEquals("test-only-secret", account.password)
            assertEquals("migration test", account.notes)
            assertTrue(account.favorite)
            assertTrue(account.createdAt > 0)
            val encrypted = preferences.getString("accounts_encrypted_v1", null)
            assertNotNull(encrypted)
            assertFalse(encrypted!!.contains("test-only-secret"))
            assertNull(preferences.getString("accounts", null))
            assertEquals(account, repository.loadAccounts().single())
        } finally {
            preferences.edit().clear().commit()
        }
    }

    @Test
    fun failedLegacyMigrationPreservesOriginalPlaintext() {
        val preferenceName = "nullvault_invalid_migration_test_${UUID.randomUUID()}"
        val preferences = context.getSharedPreferences(preferenceName, 0)
        val legacy = "not-json"
        preferences.edit().putString("accounts", legacy).commit()
        try {
            val error = runCatching { AccountRepository(context, preferenceName).loadAccounts() }.exceptionOrNull()
            assertTrue(error is VaultStorageException)
            assertEquals(legacy, preferences.getString("accounts", null))
            assertNull(preferences.getString("accounts_encrypted_v1", null))
        } finally {
            preferences.edit().clear().commit()
        }
    }

    @Test
    fun savedAccountFieldsAreEncryptedAndCanBeReadBack() {
        val preferenceName = "nullvault_cipher_test_${UUID.randomUUID()}"
        val preferences = context.getSharedPreferences(preferenceName, 0)
        val account = Account(73, "Example", "Personal", "username-only-for-test", "password-only-for-test", "https://example.test", "Work", "notes-only-for-test", true, 100L, 200L, totpSecret = "GEZDGNBVGY3TQOJQGEZDGNBVGY3TQOJQ",
            passwordUpdatedAt = 150L, passwordHistory = listOf(com.example.nullvault.data.model.PasswordHistoryEntry("old-password-only-for-test", 120L)),
            itemType = com.example.nullvault.data.model.ItemType.Card, cardNumber = "4111 1111 1111 1111", cardSecurityCode = "737", cardPin = "2468")
        try {
            val repository = AccountRepository(context, preferenceName)
            repository.saveAccounts(listOf(account))
            val encrypted = preferences.getString("accounts_encrypted_v1", null)
            assertNotNull(encrypted)
            assertFalse(encrypted!!.contains(account.username))
            assertFalse(encrypted.contains(account.password))
            assertFalse(encrypted.contains(account.notes))
            assertFalse(encrypted.contains(account.totpSecret))
            assertFalse(encrypted.contains("old-password-only-for-test"))
            assertFalse(encrypted.contains("4111"))
            assertEquals(account, repository.loadAccounts().single())
        } finally {
            preferences.edit().clear().commit()
        }
    }

    @Test
    fun corruptedEncryptedDataFailsClosedInsteadOfReturningAnEmptyVault() {
        val preferenceName = "nullvault_corrupt_cipher_test_${UUID.randomUUID()}"
        val preferences = context.getSharedPreferences(preferenceName, 0)
        try {
            val repository = AccountRepository(context, preferenceName)
            repository.saveAccounts(listOf(Account(81, "Example", "", "user", "secret", "", "Other", "", false)))
            preferences.edit().putString("accounts_encrypted_v1", "tampered-payload").commit()
            val error = runCatching { repository.loadAccounts() }.exceptionOrNull()
            assertTrue(error is VaultStorageException)
            assertEquals("tampered-payload", preferences.getString("accounts_encrypted_v1", null))
        } finally {
            preferences.edit().clear().commit()
        }
    }

    @Test
    fun categoryConfigurationMigratesOnceAndKeepsDeletedDefaultsDeleted() {
        val preferenceName = "nullvault_category_test_${UUID.randomUUID()}"
        val preferences = context.getSharedPreferences(preferenceName, 0)
        preferences.edit().putString("custom_categories", "[\"Study\"]").commit()
        try {
            val settings = VaultSettingsRepository(context, preferenceName)
            assertTrue(settings.categories().containsAll(listOf("Personal", "Finance", "Study")))
            assertTrue(settings.setCategories(settings.categories().filterNot { it.equals("Finance", true) }))

            val reopened = VaultSettingsRepository(context, preferenceName)
            assertFalse(reopened.categories().any { it.equals("Finance", true) })
            assertTrue(reopened.categories().contains("Study"))
        } finally {
            preferences.edit().clear().commit()
        }
    }

    @Test
    fun freshVaultStartsEmptyWithoutSampleSeeding() {
        val preferenceName = "nullvault_empty_vault_test_${UUID.randomUUID()}"
        val preferences = context.getSharedPreferences(preferenceName, 0)
        try {
            assertTrue(AccountRepository(context, preferenceName).loadAccounts().isEmpty())
        } finally {
            preferences.edit().clear().commit()
        }
    }

    @Test
    fun legacySampleMarkerRoundTripsWithoutChangingVaultAccount() {
        val preferenceName = "nullvault_legacy_marker_test_${UUID.randomUUID()}"
        val preferences = context.getSharedPreferences(preferenceName, 0)
        val previouslySavedAccount = Account(
            903, "Steam", "Demo account", "demo_steam_01", "test-only-secret", "https://store.steampowered.com",
            "Demo", "Demo data only. This is not a real account.", false, demoKey = "demo-steam"
        )
        try {
            AccountRepository(context, preferenceName).saveAccounts(listOf(previouslySavedAccount))
            assertEquals(listOf(previouslySavedAccount), AccountRepository(context, preferenceName).loadAccounts())
        } finally {
            preferences.edit().clear().commit()
        }
    }
}
