package com.example.nullvault.data.model

/** What saving a login from autofill did to the vault. */
enum class AutofillSaveOutcome { Added, PasswordUpdated, AlreadySaved }

data class AutofillSaveResult(val accounts: List<Account>, val outcome: AutofillSaveOutcome, val service: String)

/** Adds a login captured by autofill, or updates the password of the matching saved login. */
object AutofillSave {
    fun apply(
        accounts: List<Account>,
        packageName: String,
        webDomain: String?,
        appLabel: String,
        username: String,
        password: String,
        now: Long = System.currentTimeMillis()
    ): AutofillSaveResult {
        require(password.isNotEmpty()) { "Nothing to save without a password." }
        val sameUser = AutofillMatcher.match(accounts, packageName, webDomain)
            .firstOrNull { it.username.trim().equals(username.trim(), ignoreCase = true) }
        if (sameUser != null) {
            if (sameUser.password == password) return AutofillSaveResult(accounts, AutofillSaveOutcome.AlreadySaved, sameUser.service)
            val edited = PasswordHistory.applyEdit(sameUser, sameUser.copy(password = password, updatedAt = now), now)
            return AutofillSaveResult(
                accounts.map { if (it.id == sameUser.id) edited else it },
                AutofillSaveOutcome.PasswordUpdated,
                sameUser.service
            )
        }
        val domain = webDomain?.trim()?.lowercase()?.removePrefix("www.")?.takeIf(String::isNotEmpty)
        val service = domain?.let(AutofillMatcher::baseDomain) ?: appLabel.ifBlank { packageName }
        val added = PasswordHistory.applyEdit(
            null,
            Account(
                id = maxOf(now, (accounts.maxOfOrNull { it.id } ?: 0L) + 1),
                service = service,
                nickname = "",
                username = username.trim(),
                password = password,
                url = domain?.let { "https://$it" } ?: "androidapp://$packageName",
                category = "Personal",
                notes = "",
                favorite = false,
                createdAt = now,
                updatedAt = now
            ),
            now
        )
        return AutofillSaveResult(accounts + added, AutofillSaveOutcome.Added, service)
    }
}
