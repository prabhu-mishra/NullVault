package com.example.nullvault.data.model

/** Pure timeout policy shared by startup and lifecycle handling. */
object AutoLockPolicy {
    private const val MILLIS_PER_MINUTE = 60_000L

    fun shouldLock(backgroundedAtMillis: Long, nowMillis: Long, timeoutMinutes: Int): Boolean {
        if (backgroundedAtMillis <= 0L || timeoutMinutes <= 0 || nowMillis < backgroundedAtMillis) return true
        val elapsed = nowMillis - backgroundedAtMillis
        return elapsed >= timeoutMinutes.coerceAtMost(60).toLong() * MILLIS_PER_MINUTE
    }
}
