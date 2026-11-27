package com.example.nullvault

import com.example.nullvault.data.model.AutoLockPolicy
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AutoLockPolicyTest {
    @Test fun immediateTimeoutLocks() {
        assertTrue(AutoLockPolicy.shouldLock(1_000L, 1_001L, 0))
    }

    @Test fun returnBeforeTimeoutKeepsVaultOpen() {
        assertFalse(AutoLockPolicy.shouldLock(1_000L, 60_999L, 1))
    }

    @Test fun elapsedTimeoutLocks() {
        assertTrue(AutoLockPolicy.shouldLock(1_000L, 61_000L, 1))
    }

    @Test fun missingBackgroundTimestampLocksConservatively() {
        assertTrue(AutoLockPolicy.shouldLock(0L, 10_000L, 5))
    }

    @Test fun resetMonotonicClockLocksConservatively() {
        assertTrue(AutoLockPolicy.shouldLock(50_000L, 1_000L, 5))
    }
}
