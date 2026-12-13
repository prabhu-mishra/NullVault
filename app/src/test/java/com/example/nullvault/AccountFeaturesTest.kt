package com.example.nullvault

import com.example.nullvault.data.model.Account
import com.example.nullvault.data.model.AccountFilters
import com.example.nullvault.data.model.AccountSort
import com.example.nullvault.data.model.CategoryManagement
import com.example.nullvault.data.model.filterAndSortAccounts
import com.example.nullvault.utils.PasswordGenerator
import com.example.nullvault.utils.PasswordOptions
import com.example.nullvault.utils.EncryptedBackup
import com.example.nullvault.utils.PasswordHealthAnalyzer
import com.example.nullvault.ui.components.ServiceIconKind
import com.example.nullvault.ui.components.resolveServiceIconKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.security.SecureRandom

class AccountFeaturesTest {
    private val accounts = listOf(
        Account(1, "GitHub", "Personal", "octo", "", "", "Developer tools", "", true, 10, 30),
        Account(2, "GitHub", "Work", "octo-work", "", "", "Developer tools", "", false, 20, 25),
        Account(3, "Mail", "Home", "person@example.com", "", "", "Email", "", true, 15, 40)
    )

    @Test fun searchMatchesNicknameUsernameAndCategoryWithoutDeduplicatingServices() {
        assertEquals(listOf(2L), filterAndSortAccounts(accounts, AccountFilters(query = "work")).map { it.id })
        assertEquals(listOf(3L), filterAndSortAccounts(accounts, AccountFilters(query = "example.com")).map { it.id })
        assertEquals(listOf(2L, 1L), filterAndSortAccounts(accounts, AccountFilters(query = "developer")).map { it.id })
    }

    @Test fun combinedCategoryFavoritesAndSortingAreApplied() {
        val result = filterAndSortAccounts(
            accounts,
            AccountFilters(category = "Developer tools", favoritesOnly = true, sort = AccountSort.RecentlyUpdated)
        )
        assertEquals(listOf(1L), result.map { it.id })
        assertEquals(listOf(2L, 3L, 1L), filterAndSortAccounts(accounts, AccountFilters(sort = AccountSort.RecentlyAdded)).map { it.id })
        assertEquals(listOf(1L, 2L, 3L), filterAndSortAccounts(accounts, AccountFilters(sort = AccountSort.Name)).map { it.id })
    }

    @Test fun largeAccountCollectionCanBeFilteredAndSortedWithoutSensitiveData() {
        val largeCollection = List(5_000) { index ->
            Account(
                id = index.toLong(),
                service = "Service ${index % 100}",
                nickname = "Account $index",
                username = if (index == 40) "unique-user-needle" else "user$index",
                password = "",
                url = "",
                category = if (index % 2 == 0) "Personal" else "Work",
                notes = "",
                favorite = index % 5 == 0,
                createdAt = index.toLong(),
                updatedAt = (index * 2L)
            )
        }

        val startedAt = System.nanoTime()
        val result = filterAndSortAccounts(
            largeCollection,
            AccountFilters(query = "unique-user-needle", category = "Personal", favoritesOnly = true, sort = AccountSort.RecentlyUpdated)
        )
        val elapsedMillis = (System.nanoTime() - startedAt) / 1_000_000

        assertTrue(result.isNotEmpty())
        assertTrue(result.all { it.password.isEmpty() && it.service == "Service 40" && it.category == "Personal" && it.favorite })
        assertEquals(result.sortedWith(compareByDescending<Account> { it.updatedAt }.thenBy { it.id }), result)
        println("5,000 synthetic account filter/sort: ${elapsedMillis}ms")
    }

    @Test fun passwordGeneratorHonorsLengthAndSelectedCharacterTypes() {
        val password = PasswordGenerator.generate(PasswordOptions(length = 32, uppercase = false, lowercase = false, numbers = true, symbols = false), SecureRandom())
        assertEquals(32, password.length)
        assertTrue(password.any { it.isDigit() })
        assertFalse(password.any { it.isLetter() || "!@#$%^&*()-_=+[]{}".contains(it) })
    }

    @Test fun passwordGeneratorRejectsEmptyCharacterSet() {
        val error = runCatching { PasswordGenerator.generate(PasswordOptions(uppercase = false, lowercase = false, numbers = false, symbols = false)) }.exceptionOrNull()
        assertTrue(error is IllegalArgumentException)
    }

    @Test fun passwordGeneratorIncludesEverySelectedCharacterGroup() {
        val password = PasswordGenerator.generate(PasswordOptions(length = 40), SecureRandom())
        assertTrue(password.any(Char::isUpperCase))
        assertTrue(password.any(Char::isLowerCase))
        assertTrue(password.any(Char::isDigit))
        assertTrue(password.any { "!@#$%^&*()-_=+[]{}".contains(it) })
    }

    @Test fun favoritesSortPutsFavoritesBeforeOtherAccounts() {
        val result = filterAndSortAccounts(accounts, AccountFilters(sort = AccountSort.Favorites))
        assertEquals(listOf(true, true, false), result.map { it.favorite })
        assertEquals(listOf(3L, 1L, 2L), result.map { it.id })
    }

    @Test fun encryptedBackupRoundTripsAndRejectsChanges() {
        val secretPayload = "account-secret-json"
        val passphrase = "long test-only backup phrase".toCharArray()
        val encrypted = EncryptedBackup.encrypt(secretPayload, passphrase)
        assertFalse(String(encrypted, Charsets.ISO_8859_1).contains(secretPayload))
        assertEquals(secretPayload, EncryptedBackup.decrypt(encrypted, "long test-only backup phrase".toCharArray()))

        val tampered = encrypted.copyOf().apply { this[this.lastIndex] = (this.last().toInt() xor 1).toByte() }
        assertTrue(runCatching { EncryptedBackup.decrypt(tampered, "long test-only backup phrase".toCharArray()) }.isFailure)
        assertTrue(runCatching { EncryptedBackup.decrypt(encrypted, "incorrect backup phrase".toCharArray()) }.isFailure)
    }

    @Test fun encryptedBackupRejectsTruncatedFilesAndClearsPassphrase() {
        val passphrase = "long test-only backup phrase".toCharArray()

        assertTrue(runCatching { EncryptedBackup.decrypt(byteArrayOf(1, 2, 3), passphrase) }.isFailure)
        assertTrue(passphrase.all { it == '\u0000' })
    }

    @Test fun passwordHealthHandlesEmptyWeakAndLongLowercasePasswordsLocally() {
        assertEquals("No accounts to check", PasswordHealthAnalyzer.analyze(emptyList()).overallStatus)
        val report = PasswordHealthAnalyzer.analyze(listOf(
            accounts[0].copy(password = "password1"),
            accounts[1].copy(password = "orchid meadow river stone"),
            accounts[2].copy(password = "t".repeat(24))
        ), now = RECENT)
        assertEquals(3, report.totalChecked)
        assertEquals(2, report.weakCount)
        assertEquals(1, report.strongCount)
        assertTrue(report.weakAccounts.first { it.id == 1L }.reasons.any { it.contains("common", true) })
        assertEquals(2, report.attentionAccounts.size)
        assertFalse(report.toString().contains("password1"))
    }

    @Test fun reusedWeakPasswordAppearsOnlyOnceInCombinedAttentionListAndUpdatesWithData() {
        val current = listOf(
            accounts[0].copy(password = "password1"),
            accounts[1].copy(password = "password1"),
            accounts[2].copy(password = "Violet-Compass-42!River")
        )
        val initial = PasswordHealthAnalyzer.analyze(current, now = RECENT)
        assertEquals(2, initial.weakCount)
        assertEquals(2, initial.reusedCount)
        assertEquals(2, initial.attentionAccounts.size)
        assertTrue(initial.attentionAccounts.first { it.id == 1L }.reasons.size >= 2)

        val passwordEdited = current.map { if (it.id == 2L) it.copy(password = "New-Private-Harbor-83!") else it }
        val afterEdit = PasswordHealthAnalyzer.analyze(passwordEdited)
        assertEquals(0, afterEdit.reusedCount)
        assertEquals(1, afterEdit.weakCount)
        val afterDelete = PasswordHealthAnalyzer.analyze(passwordEdited.filterNot { it.id == 1L })
        assertEquals(2, afterDelete.totalChecked)
        assertEquals(0, afterDelete.reusedCount)
    }

    @Test fun categoryChangesRenameAndDeleteDefaultWithoutLosingAccounts() {
        val categoryNames = listOf("Personal", "Work", "Other")
        val workAccount = accounts[1].copy(category = "Work", id = 20L)
        val personalAccount = accounts[0].copy(category = "Personal", id = 21L)

        assertEquals(listOf("Personal", "Work", "Other", "Study"), CategoryManagement.add(categoryNames, " Study "))
        assertEquals(null, CategoryManagement.add(categoryNames, "work"))

        val renamed = CategoryManagement.rename(categoryNames, listOf(workAccount), "Work", "Studio", now = 99L)!!
        assertEquals(listOf("Personal", "Studio", "Other"), renamed.categories)
        assertEquals("Studio", renamed.accounts.single().category)
        assertEquals(20L, renamed.accounts.single().id)
        assertEquals(99L, renamed.accounts.single().updatedAt)

        val deletedDefault = CategoryManagement.delete(categoryNames, listOf(workAccount, personalAccount), "Personal", "Work", now = 100L)!!
        assertEquals(listOf("Work", "Other"), deletedDefault.categories)
        assertEquals(listOf("Work", "Work"), deletedDefault.accounts.map { it.category })
        assertEquals(listOf(20L, 21L), deletedDefault.accounts.map { it.id })

        val noDestination = CategoryManagement.delete(listOf("Solo"), listOf(workAccount.copy(category = "Solo")), "Solo", "", now = 101L)!!
        assertTrue(noDestination.categories.isEmpty())
        assertEquals("", noDestination.accounts.single().category)
    }

    @Test fun serviceIconMappingSupportsAliasesAndAvoidsSubstringFalseMatches() {
        assertEquals(ServiceIconKind.Instagram, resolveServiceIconKind("InStA", ""))
        assertEquals(ServiceIconKind.Facebook, resolveServiceIconKind("FB", ""))
        assertEquals(ServiceIconKind.Google, resolveServiceIconKind("Google Account", ""))
        assertEquals(ServiceIconKind.Google, resolveServiceIconKind("gOoGlE", ""))
        assertEquals(ServiceIconKind.Gmail, resolveServiceIconKind("GMAIL", ""))
        assertEquals(ServiceIconKind.Codex, resolveServiceIconKind("Codex", ""))
        assertEquals(ServiceIconKind.Codex, resolveServiceIconKind("OpenAI Codex", ""))
        assertEquals(ServiceIconKind.ChatGPT, resolveServiceIconKind("ChatGPT", ""))
        assertEquals(ServiceIconKind.OpenAI, resolveServiceIconKind("OpenAI", ""))
        assertEquals(ServiceIconKind.Claude, resolveServiceIconKind("Claude", ""))
        assertEquals(ServiceIconKind.ClaudeCode, resolveServiceIconKind("Claude Code", ""))
        assertEquals(ServiceIconKind.Discord, resolveServiceIconKind("Discord", ""))
        assertEquals(ServiceIconKind.ChatGPT, resolveServiceIconKind("", "https://chatgpt.com/account"))
        assertEquals(ServiceIconKind.OpenAI, resolveServiceIconKind("", "https://www.openai.com/"))
        assertEquals(ServiceIconKind.Claude, resolveServiceIconKind("", "claude.ai"))
        assertEquals(ServiceIconKind.ClaudeCode, resolveServiceIconKind("Claude Code", "claude.ai"))
        assertEquals(ServiceIconKind.Discord, resolveServiceIconKind("", "discord.com"))
        assertEquals(ServiceIconKind.Google, resolveServiceIconKind("", "accounts.google.com"))
        assertEquals(ServiceIconKind.Gmail, resolveServiceIconKind("", "gmail.com"))
        assertEquals(ServiceIconKind.PlayStation, resolveServiceIconKind("PSN", ""))
        assertEquals(ServiceIconKind.GenericGaming, resolveServiceIconKind("Gaming", ""))
        assertEquals(ServiceIconKind.GenericWebsite, resolveServiceIconKind("Unknown service", "https://news.example"))
        assertEquals(ServiceIconKind.Generic, resolveServiceIconKind("My Instagram helper", ""))
        assertEquals(ServiceIconKind.Generic, resolveServiceIconKind("UnrelatedOpenAIProject", ""))
        assertEquals(ServiceIconKind.GenericWebsite, resolveServiceIconKind("Unrelated", "https://notinstagram.example"))
    }


    private companion object {
        /** Shortly after the fixtures' creation times, so the age check does not flag them. */
        const val RECENT = 1_000L
    }
}
