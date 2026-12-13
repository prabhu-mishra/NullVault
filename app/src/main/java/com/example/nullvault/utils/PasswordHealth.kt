package com.example.nullvault.utils

import com.example.nullvault.data.model.Account
import kotlin.math.log2

/** Results contain account labels and reasons only; password values remain local to this calculation. */
data class PasswordHealthAccount(
    val id: Long,
    val service: String,
    val nickname: String,
    val reasons: List<String>
)

data class ReusedPasswordGroup(val accounts: List<PasswordHealthAccount>)

data class PasswordHealthReport(
    val totalChecked: Int,
    val strongCount: Int,
    val weakAccounts: List<PasswordHealthAccount>,
    val reusedGroups: List<ReusedPasswordGroup>,
    val attentionAccounts: List<PasswordHealthAccount>,
    /** Passwords not changed for more than [PasswordHealthAnalyzer.OLD_PASSWORD_DAYS] days. */
    val oldAccounts: List<PasswordHealthAccount> = emptyList()
) {
    val oldCount: Int get() = oldAccounts.size
    val weakCount: Int get() = weakAccounts.size
    val reusedCount: Int get() = reusedGroups.sumOf { it.accounts.size }
    val overallStatus: String
        get() = when {
            totalChecked == 0 -> "No accounts to check"
            attentionAccounts.isNotEmpty() -> "Needs attention"
            else -> "No local concerns detected"
        }
}

/** Local heuristic only. It does not check for known breaches or prove a password is secure. */
object PasswordHealthAnalyzer {
    private val commonPasswords = setOf(
        "password", "password1", "123456", "12345678", "123456789", "1234567890",
        "qwerty", "qwerty123", "letmein", "admin", "welcome", "iloveyou", "abc123",
        "monkey", "dragon", "passw0rd", "changeme", "111111", "000000"
    )
    private val keyboardRuns = listOf("qwerty", "asdfgh", "zxcvbn", "123456", "654321")

    fun strengthLabel(password: String): String {
        if (password.isEmpty()) return "Not set"
        val assessment = assess(password)
        return when {
            assessment.isWeak -> "Weak"
            assessment.score < 85.0 -> "Medium"
            else -> "Strong"
        }
    }

    const val OLD_PASSWORD_DAYS = 365
    private const val DAY_MILLIS = 24L * 60 * 60 * 1000

    fun isOld(account: Account, now: Long = System.currentTimeMillis()): Boolean =
        account.hasCheckablePassword && account.password.isNotEmpty() && now - account.passwordUpdatedAt > OLD_PASSWORD_DAYS * DAY_MILLIS

    fun analyze(allItems: List<Account>, now: Long = System.currentTimeMillis()): PasswordHealthReport {
        val accounts = allItems.filter(Account::hasCheckablePassword)
        val quality = accounts.associate { it.id to assess(it.password) }
        val weak = accounts.filter { quality.getValue(it.id).isWeak }
        val reusedGroups = accounts.asSequence()
            .filter { it.password.isNotEmpty() }
            .groupBy { it.password }
            .values
            .filter { it.size > 1 }
            .map { group -> ReusedPasswordGroup(group.map(::identity)) }
            .sortedByDescending { it.accounts.size }

        val reuseReasons = mutableMapOf<Long, String>()
        reusedGroups.forEach { group ->
            val peers = group.accounts.joinToString(", ") { account ->
                account.nickname.takeIf(String::isNotBlank)?.let { "${account.service} · $it" } ?: account.service
            }
            val reason = "Same password is used by ${group.accounts.size} accounts: $peers"
            group.accounts.forEach { reuseReasons[it.id] = reason }
        }

        val weakById = weak.associateBy { it.id }
        val old = accounts.filter { isOld(it, now) }
        val oldReason = { account: Account ->
            "Password not changed for ${(now - account.passwordUpdatedAt) / DAY_MILLIS / 30} months"
        }
        val oldIds = old.map { it.id }.toSet()
        val attention = accounts.mapNotNull { account ->
            val weakResult = weakById[account.id]?.let { quality.getValue(it.id) }
            val reasons = buildList {
                if (weakResult != null) addAll(weakResult.reasons)
                reuseReasons[account.id]?.let(::add)
                if (account.id in oldIds) add(oldReason(account))
            }
            if (reasons.isEmpty()) null else identity(account, reasons)
        }

        return PasswordHealthReport(
            totalChecked = accounts.size,
            strongCount = accounts.count { !quality.getValue(it.id).isWeak },
            weakAccounts = weak.map { identity(it, quality.getValue(it.id).reasons) },
            reusedGroups = reusedGroups,
            attentionAccounts = attention,
            oldAccounts = old.map { identity(it, listOf(oldReason(it))) }
        )
    }

    private data class Assessment(val isWeak: Boolean, val reasons: List<String>, val score: Double)

    private fun assess(password: String): Assessment {
        val reasons = mutableListOf<String>()
        val normalized = password.lowercase()
        val common = normalized in commonPasswords || commonPasswords.any { it.length >= 7 && normalized.contains(it) }
        val simplePattern = hasSimplePattern(normalized)
        val allSame = password.length >= 4 && password.toSet().size == 1
        val alphabetSize = (if (password.any(Char::isLowerCase)) 26 else 0) +
            (if (password.any(Char::isUpperCase)) 26 else 0) +
            (if (password.any(Char::isDigit)) 10 else 0) +
            (if (password.any { !it.isLetterOrDigit() }) 33 else 0)
        val estimatedBits = if (password.isEmpty() || alphabetSize == 0) 0.0 else password.length * log2(alphabetSize.toDouble())

        when {
            password.isEmpty() -> reasons += "Password is empty"
            password.length < 8 -> reasons += "Use at least 8 characters"
            password.length < 12 && alphabetSize < 60 -> reasons += "Consider a longer password with more character variety"
        }
        if (common) reasons += "Matches a common or predictable password pattern"
        if (allSame || simplePattern) reasons += "Contains a repeated or simple sequence"

        val penalties = (if (common) 60 else 0) + (if (allSame) 45 else if (simplePattern) 24 else 0)
        val score = estimatedBits - penalties
        val isWeak = password.isEmpty() || password.length < 8 || common || allSame || simplePattern || score < 60.0
        if (isWeak && reasons.isEmpty()) reasons += "Local strength estimate is low; consider a longer, less predictable password"
        return Assessment(isWeak, reasons, score)
    }

    private fun hasSimplePattern(value: String): Boolean {
        if (value.length < 4) return false
        if (keyboardRuns.any { run -> value.contains(run) || value.contains(run.reversed()) }) return true
        if (value.length >= 6 && value.length % 2 == 0) {
            val half = value.substring(0, value.length / 2)
            if (half.isNotEmpty() && value == half + half) return true
        }
        var increasing = 1
        var decreasing = 1
        for (index in 1 until value.length) {
            val difference = value[index].code - value[index - 1].code
            increasing = if (difference == 1) increasing + 1 else 1
            decreasing = if (difference == -1) decreasing + 1 else 1
            if (increasing >= 4 || decreasing >= 4) return true
        }
        return false
    }

    private fun identity(account: Account, reasons: List<String> = emptyList()) =
        PasswordHealthAccount(account.id, account.service, account.nickname, reasons)
}
