package com.example.nullvault

import com.example.nullvault.data.model.Account
import com.example.nullvault.data.model.AiServiceTags
import com.example.nullvault.data.model.AiUsageTracker
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class AiUsageTrackerTest {
    @Test
    fun providerTagsAreCanonicalAndUniquePerAccount() {
        assertEquals(
            listOf("ChatGPT", "Codex"),
            AiServiceTags.normalize(listOf("chatgpt", "ChatGPT", "Codex", "unknown"))
        )
        val first = account(1).copy(aiServiceTags = AiServiceTags.normalize(listOf("Gemini")))
        val second = account(2).copy(aiServiceTags = AiServiceTags.normalize(listOf("Gemini")))
        assertEquals(listOf("Gemini"), first.aiServiceTags)
        assertEquals(first.aiServiceTags, second.aiServiceTags)
        assertTrue(account(3).aiServiceTags.isEmpty())
    }

    @Test
    fun resetDayThirtyOneClampsToFebruaryEnd() {
        val from = localDate(2025, Calendar.FEBRUARY, 1)
        val next = Calendar.getInstance().apply { timeInMillis = AiUsageTracker.nextResetAtMillis(31, from) }
        assertEquals(Calendar.FEBRUARY, next.get(Calendar.MONTH))
        assertEquals(28, next.get(Calendar.DAY_OF_MONTH))
    }

    @Test
    fun dueLimitClearsAndAdvancesToNextMonth() {
        val scheduledReset = AiUsageTracker.nextResetAtMillis(15, localDate(2025, Calendar.JANUARY, 1))
        val dueAccount = account(4).copy(
            aiServiceTags = listOf("Claude Code"),
            aiUsageTrackingEnabled = true,
            aiResetDay = 15,
            aiNextResetAtMillis = scheduledReset,
            aiLimitReached = true
        )
        val now = localDate(2025, Calendar.FEBRUARY, 16)

        val updated = AiUsageTracker.advanceIfDue(dueAccount, now)
        val nextReset = Calendar.getInstance().apply { timeInMillis = requireNotNull(updated.aiNextResetAtMillis) }

        assertFalse(updated.aiLimitReached)
        assertEquals(Calendar.MARCH, nextReset.get(Calendar.MONTH))
        assertEquals(15, nextReset.get(Calendar.DAY_OF_MONTH))
        assertEquals(dueAccount.password, updated.password)
        assertEquals(dueAccount.id, updated.id)
    }

    @Test
    fun limitRemainsUntilScheduledDateAndTrackingCanBeDisabled() {
        val scheduledReset = AiUsageTracker.nextResetAtMillis(20, localDate(2025, Calendar.JANUARY, 1))
        val tracked = account(5).copy(
            aiUsageTrackingEnabled = true,
            aiResetDay = 20,
            aiNextResetAtMillis = scheduledReset,
            aiLimitReached = true
        )
        assertTrue(AiUsageTracker.advanceIfDue(tracked, localDate(2025, Calendar.JANUARY, 19)).aiLimitReached)
        val disabled = tracked.copy(aiUsageTrackingEnabled = false)
        assertEquals(disabled, AiUsageTracker.advanceIfDue(disabled, localDate(2025, Calendar.JANUARY, 21)))
    }

    private fun localDate(year: Int, month: Int, day: Int): Long = Calendar.getInstance().apply {
        clear()
        set(year, month, day, 12, 0, 0)
    }.timeInMillis

    private fun account(id: Long) = Account(
        id = id,
        service = "Example AI",
        nickname = "",
        username = "test-user",
        password = "test-only-password",
        url = "",
        category = "Other",
        notes = "",
        favorite = false
    )
}
