package com.example.nullvault.data.model

data class Account(
    val id: Long,
    val service: String,
    val nickname: String,
    val username: String,
    val password: String,
    val url: String,
    val category: String,
    val notes: String,
    val favorite: Boolean,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = createdAt,
    /** Legacy source marker retained to round-trip older serialized vault records. */
    val demoKey: String? = null,
    /** Optional provider tags; empty for existing and non-AI accounts. */
    val aiServiceTags: List<String> = emptyList(),
    val aiUsageTrackingEnabled: Boolean = false,
    /** Monthly recurring reset day, in the range 1..31. */
    val aiResetDay: Int? = null,
    /** Local reset schedule represented as an epoch timestamp at local midnight. */
    val aiNextResetAtMillis: Long? = null,
    val aiLimitReached: Boolean = false,
    /** Optional 2FA setup: a Base32 key or an otpauth://totp link, stored as entered. */
    val totpSecret: String = "",
    /** When the password last changed; separate from [updatedAt], which any edit or favorite toggle bumps. */
    val passwordUpdatedAt: Long = createdAt,
    /** Previous passwords, newest first, at most [PasswordHistory.MAX_ENTRIES]. */
    val passwordHistory: List<PasswordHistoryEntry> = emptyList()
)

data class PasswordHistoryEntry(val password: String, val replacedAt: Long)

object PasswordHistory {
    const val MAX_ENTRIES = 10

    /**
     * Carries history and password-change time from [existing] into the edited [edited] record.
     * A changed password pushes the old one onto the history.
     */
    fun applyEdit(existing: Account?, edited: Account, now: Long = System.currentTimeMillis()): Account {
        if (existing == null) return edited.copy(passwordUpdatedAt = now, passwordHistory = emptyList())
        if (existing.password == edited.password) {
            return edited.copy(passwordUpdatedAt = existing.passwordUpdatedAt, passwordHistory = existing.passwordHistory)
        }
        val history = (listOfNotNull(existing.password.takeIf(String::isNotEmpty)?.let { PasswordHistoryEntry(it, now) }) +
            existing.passwordHistory)
            .filterNot { it.password == edited.password }
            .take(MAX_ENTRIES)
        return edited.copy(passwordUpdatedAt = now, passwordHistory = history)
    }
}
