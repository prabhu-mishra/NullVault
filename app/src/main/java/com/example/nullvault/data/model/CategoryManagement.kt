package com.example.nullvault.data.model

data class CategoryUpdate(val categories: List<String>, val accounts: List<Account>)

/** Pure category mutations so reassignment can be validated before settings or encrypted accounts change. */
object CategoryManagement {
    fun add(categories: List<String>, name: String): List<String>? {
        val normalized = name.trim()
        if (normalized.isBlank() || categories.any { it.equals(normalized, ignoreCase = true) }) return null
        return categories + normalized
    }

    fun rename(categories: List<String>, accounts: List<Account>, oldName: String, newName: String, now: Long = System.currentTimeMillis()): CategoryUpdate? {
        val normalized = newName.trim()
        val existing = categories.firstOrNull { it.equals(oldName, ignoreCase = true) } ?: return null
        if (normalized.isBlank() || categories.any { !it.equals(existing, true) && it.equals(normalized, true) }) return null
        val renamed = categories.map { if (it.equals(existing, true)) normalized else it }
        val updatedAccounts = accounts.map { account ->
            if (matches(account, existing)) account.copy(category = normalized, updatedAt = now) else account
        }
        return CategoryUpdate(renamed, updatedAccounts)
    }

    fun delete(
        categories: List<String>,
        accounts: List<Account>,
        name: String,
        destination: String,
        now: Long = System.currentTimeMillis()
    ): CategoryUpdate? {
        val existing = categories.firstOrNull { it.equals(name, ignoreCase = true) } ?: return null
        val destinationValue = destination.trim()
        val destinationExists = destinationValue.isEmpty() || categories.any {
            !it.equals(existing, true) && it.equals(destinationValue, ignoreCase = true)
        }
        if (!destinationExists || destinationValue.equals(existing, ignoreCase = true)) return null
        val reassigned = accounts.map { account ->
            if (matches(account, existing)) account.copy(category = destinationValue, updatedAt = now) else account
        }
        return CategoryUpdate(categories.filterNot { it.equals(existing, ignoreCase = true) }, reassigned)
    }

    private fun matches(account: Account, category: String): Boolean =
        account.category.equals(category, ignoreCase = true) || (category.equals("Other", true) && account.category.isBlank())
}
