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
    val totpSecret: String = ""
)
