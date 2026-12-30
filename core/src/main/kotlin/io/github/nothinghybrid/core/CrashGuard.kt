package io.github.nothinghybrid.core

/**
 * Tracks repeated crashes within a short rolling window per target scope.
 * If [maxCrashes] occur within [windowMs], the scope is flagged as paused until
 * the user resets it from the Hook Health screen.
 */
class CrashGuard(
    private val maxCrashes: Int = DEFAULT_MAX_CRASHES,
    private val windowMs: Long = DEFAULT_WINDOW_MS,
) {
    data class ScopeState(
        val count: Int = 0,
        val windowStartMs: Long = 0L,
        val disabled: Boolean = false,
        val lastReason: String = "",
    )

    private val states = mutableMapOf<String, ScopeState>()

    @Synchronized
    fun isScopeDisabled(scope: String): Boolean = states[scope]?.disabled == true

    @Synchronized
    fun stateOf(scope: String): ScopeState = states[scope] ?: ScopeState()

    @Synchronized
    fun recordCrash(scope: String, reason: String, nowMs: Long = System.currentTimeMillis()): ScopeState {
        val prev = states[scope] ?: ScopeState()
        val expired = prev.windowStartMs == 0L || (nowMs - prev.windowStartMs) > windowMs
        val newStart = if (expired) nowMs else prev.windowStartMs
        val newCount = if (expired) 1 else prev.count + 1
        val shouldDisable = prev.disabled || newCount >= maxCrashes
        val updated = ScopeState(
            count = newCount,
            windowStartMs = newStart,
            disabled = shouldDisable,
            lastReason = reason,
        )
        states[scope] = updated
        return updated
    }

    @Synchronized
    fun reset(scope: String) {
        states.remove(scope)
    }

    companion object {
        const val DEFAULT_MAX_CRASHES = 3
        const val DEFAULT_WINDOW_MS = 120_000L
    }
}
