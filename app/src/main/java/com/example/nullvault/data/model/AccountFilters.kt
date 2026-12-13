package com.example.nullvault.data.model

enum class AccountSort {
    RecentlyAdded,
    RecentlyUpdated,
    Name,
    Favorites
}

data class AccountFilters(
    val query: String = "",
    val category: String = "All",
    val favoritesOnly: Boolean = false,
    /** null means all item types. */
    val itemType: ItemType? = null,
    val sort: AccountSort = AccountSort.RecentlyAdded
)

fun filterAndSortAccounts(accounts: List<Account>, filters: AccountFilters): List<Account> {
    val query = filters.query.trim()
    val matching = accounts.filter { account ->
        (filters.category == "All" || account.category.ifBlank { "Other" }.equals(filters.category, true)) &&
            (!filters.favoritesOnly || account.favorite) &&
            (filters.itemType == null || account.itemType == filters.itemType) &&
            (query.isEmpty() || listOf(account.service, account.nickname, account.username, account.category)
                .any { it.contains(query, ignoreCase = true) })
    }
    return when (filters.sort) {
        AccountSort.RecentlyAdded -> matching.sortedWith(compareByDescending<Account> { it.createdAt }.thenBy { it.id })
        AccountSort.RecentlyUpdated -> matching.sortedWith(compareByDescending<Account> { it.updatedAt }.thenBy { it.id })
        AccountSort.Name -> matching.sortedWith(compareBy<Account> { it.service.lowercase() }.thenBy { it.nickname.lowercase() }.thenBy { it.id })
        AccountSort.Favorites -> matching.sortedWith(compareByDescending<Account> { it.favorite }.thenByDescending { it.updatedAt }.thenBy { it.id })
    }
}
