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
    val passwordHistory: List<PasswordHistoryEntry> = emptyList(),
    /** What kind of item this is; records saved before item types existed are logins. */
    val itemType: ItemType = ItemType.Login,
    val cardholderName: String = "",
    val cardNumber: String = "",
    /** MM/YY as entered. */
    val cardExpiry: String = "",
    val cardSecurityCode: String = "",
    val cardPin: String = "",
    /** Wi-Fi security label, e.g. "WPA/WPA2/WPA3". The network name is [service]; the key is [password]. */
    val wifiSecurity: String = ""
) {
    /** Whether [password] is a secret the health checks should look at. */
    val hasCheckablePassword: Boolean get() = itemType == ItemType.Login || itemType == ItemType.Wifi
}

enum class ItemType(val label: String, val pluralLabel: String) {
    Login("Login", "Logins"),
    Note("Secure note", "Notes"),
    Card("Card", "Cards"),
    Wifi("Wi-Fi", "Wi-Fi");

    companion object {
        fun fromName(name: String?): ItemType = entries.firstOrNull { it.name == name } ?: Login
    }
}

object CardNumbers {
    fun digits(number: String): String = number.filter(Char::isDigit)

    fun lastFour(number: String): String = digits(number).takeLast(4)

    /** Groups of four for display, e.g. "4111 1111 1111 1111". */
    fun formatted(number: String): String = digits(number).chunked(4).joinToString(" ")

    /** Luhn checksum, used only to warn about typos. */
    fun isValid(number: String): Boolean {
        val digits = digits(number)
        if (digits.length !in 12..19) return false
        val sum = digits.reversed().mapIndexed { index, char ->
            val value = char - '0'
            if (index % 2 == 1) (value * 2).let { if (it > 9) it - 9 else it } else value
        }.sum()
        return sum % 10 == 0
    }

    fun isValidExpiry(expiry: String): Boolean =
        Regex("^(0[1-9]|1[0-2])/\\d{2}$").matches(expiry.trim())
}

object WifiSecurity {
    val options = listOf("WPA/WPA2/WPA3", "WEP", "None")
}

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
