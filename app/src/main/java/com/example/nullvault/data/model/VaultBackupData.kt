package com.example.nullvault.data.model

data class VaultBackupData(
    val accounts: List<Account>,
    val categories: List<String>
) {
    /** Older in-process callers may still label the category configuration this way. */
    val customCategories: List<String> get() = categories
}
