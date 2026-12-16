package com.example.nullvault.data.model

import java.util.concurrent.TimeUnit

/** How far the last backup is behind the vault. Uninstalling deletes the vault, so this matters. */
object BackupStatus {
    const val DEFAULT_REMINDER_DAYS = 30
    /** 0 turns the reminder off. */
    val REMINDER_CHOICES = listOf(7, 30, 90, 0)
    const val SNOOZE_DAYS = 7L

    fun daysSince(then: Long, now: Long): Long = TimeUnit.MILLISECONDS.toDays((now - then).coerceAtLeast(0))

    /** Items added or edited after the last backup. */
    fun changedSince(accounts: List<Account>, lastBackupAt: Long): Int = accounts.count { maxOf(it.createdAt, it.updatedAt) > lastBackupAt }

    /** Whether to remind: there is something to lose, and the backup is missing or old and behind. */
    fun reminderDue(accounts: List<Account>, lastBackupAt: Long, reminderDays: Int, snoozedUntil: Long, now: Long): Boolean = when {
        accounts.isEmpty() || reminderDays <= 0 || now < snoozedUntil -> false
        lastBackupAt <= 0L -> true
        else -> daysSince(lastBackupAt, now) >= reminderDays && changedSince(accounts, lastBackupAt) > 0
    }
}
