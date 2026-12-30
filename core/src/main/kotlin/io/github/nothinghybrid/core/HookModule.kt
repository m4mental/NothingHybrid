package io.github.nothinghybrid.core

import android.content.SharedPreferences
import io.github.libxposed.api.XposedInterface

enum class HookStatus(val label: String) {
    DISABLED("Disabled"),
    SKIPPED_CRASH_GUARD("Paused (Crash Guard)"),
    AWAITING_MAPPING("Needs OS 5.0 Mapping"),
    INSTALLED("Active"),
    FAILED("Failed"),
}

data class HookReport(
    val featureId: String,
    val scope: String,
    val status: HookStatus,
    val detail: String = "",
    val timestampMs: Long = System.currentTimeMillis(),
)

/**
 * Runtime context passed to every [HookModule] when its target process loads.
 */
data class HookContext(
    val xposed: XposedInterface,
    val packageName: String,
    val processName: String,
    val classLoader: ClassLoader,
    val prefs: SharedPreferences?,
    val logger: HookLogger,
)

/**
 * Contract for every isolated feature plugin inside NothingHybrid.
 */
interface HookModule {
    val spec: FeatureSpec

    /**
     * Installs hooks into [context.classLoader].
     * Return [HookStatus.INSTALLED] on success, [HookStatus.AWAITING_MAPPING] when waiting
     * for exact Phone (2a) Nothing OS 5.0 class/method signatures, or throw on unexpected errors.
     */
    fun install(context: HookContext): HookReport
}
