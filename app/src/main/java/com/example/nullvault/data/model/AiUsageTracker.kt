package com.example.nullvault.data.model

import java.util.Calendar

object AiServiceTags {
    val providers = listOf("Gemini", "ChatGPT", "Claude Code", "Codex")

    fun normalize(tags: List<String>): List<String> = tags.mapNotNull { supplied ->
        providers.firstOrNull { it.equals(supplied.trim(), ignoreCase = true) }
    }.distinct()
}

object AiUsageTracker {
    /** Returns the next reset at local midnight, clamping days to the month's valid range. */
    fun nextResetAtMillis(
        resetDay: Int,
        fromMillis: Long = System.currentTimeMillis(),
        includeToday: Boolean = true
    ): Long {
        require(resetDay in 1..31)
        val today = Calendar.getInstance().apply {
            timeInMillis = fromMillis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val target = (today.clone() as Calendar).apply {
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.DAY_OF_MONTH, minOf(resetDay, getActualMaximum(Calendar.DAY_OF_MONTH)))
        }
        if (target.before(today) || (!includeToday && !target.after(today))) {
            target.set(Calendar.DAY_OF_MONTH, 1)
            target.add(Calendar.MONTH, 1)
            target.set(Calendar.DAY_OF_MONTH, minOf(resetDay, target.getActualMaximum(Calendar.DAY_OF_MONTH)))
        }
        return target.timeInMillis
    }

    /** Clears due status and advances the local monthly schedule once, without touching credentials. */
    fun advanceIfDue(account: Account, nowMillis: Long = System.currentTimeMillis()): Account {
        if (!account.aiUsageTrackingEnabled) return account
        val resetDay = account.aiResetDay?.takeIf { it in 1..31 } ?: return account
        val scheduledReset = account.aiNextResetAtMillis
        if (scheduledReset == null) {
            val next = nextResetAtMillis(resetDay, nowMillis)
            return if (account.aiLimitReached && nowMillis >= next) {
                account.copy(
                    aiLimitReached = false,
                    aiNextResetAtMillis = nextResetAtMillis(resetDay, nowMillis, includeToday = false)
                )
            } else {
                account.copy(aiNextResetAtMillis = next)
            }
        }
        if (nowMillis < scheduledReset) return account
        return account.copy(
            aiLimitReached = false,
            aiNextResetAtMillis = nextResetAtMillis(resetDay, nowMillis, includeToday = false)
        )
    }
}
