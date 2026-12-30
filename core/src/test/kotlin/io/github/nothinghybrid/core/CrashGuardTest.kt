package io.github.nothinghybrid.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CrashGuardTest {
    @Test
    fun pausesScopeAfterThresholdWithinWindow() {
        val guard = CrashGuard(maxCrashes = 3, windowMs = 10_000L)
        assertFalse(guard.isScopeDisabled(Scopes.LAUNCHER))

        guard.recordCrash(Scopes.LAUNCHER, "boom1", nowMs = 1_000L)
        assertFalse(guard.isScopeDisabled(Scopes.LAUNCHER))

        guard.recordCrash(Scopes.LAUNCHER, "boom2", nowMs = 2_000L)
        assertFalse(guard.isScopeDisabled(Scopes.LAUNCHER))

        val state = guard.recordCrash(Scopes.LAUNCHER, "boom3", nowMs = 3_000L)
        assertTrue(state.disabled)
        assertTrue(guard.isScopeDisabled(Scopes.LAUNCHER))
        assertEquals("boom3", state.lastReason)

        guard.reset(Scopes.LAUNCHER)
        assertFalse(guard.isScopeDisabled(Scopes.LAUNCHER))
    }

    @Test
    fun resetsCounterWhenWindowExpires() {
        val guard = CrashGuard(maxCrashes = 2, windowMs = 5_000L)
        guard.recordCrash(Scopes.SYSTEM_UI, "err1", nowMs = 1_000L)
        val afterExpiry = guard.recordCrash(Scopes.SYSTEM_UI, "err2", nowMs = 10_000L)
        assertFalse(afterExpiry.disabled)
        assertEquals(1, afterExpiry.count)
    }
}
