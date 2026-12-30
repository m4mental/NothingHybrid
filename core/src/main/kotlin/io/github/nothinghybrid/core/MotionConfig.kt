package io.github.nothinghybrid.core

import kotlin.math.roundToInt

/**
 * RemotePreferences keys for Phase 3 Recents, Phone (2a) corner radius, and Blur/Lucent hooks.
 */
object MotionPrefsKeys {
    const val CORNER_RADIUS_OVERRIDE_ENABLED = "motion_corner_override_enabled"
    const val CORNER_RADIUS_DP = "motion_corner_radius_dp"
    const val ANIMATION_SPEED_PERCENT = "motion_anim_speed_pct"

    const val BLUR_OVERRIDE_ENABLED = "ui_blur_override_enabled"
    const val BLUR_RADIUS_PX = "ui_blur_radius_px"
    const val BLUR_PRESET = "ui_blur_preset"
    const val LUCENT_ALPHA_PERCENT = "ui_lucent_alpha_pct"
    const val THERMAL_SAFE_BLUR = "ui_thermal_safe_blur"

    const val RECENTS_RAM_BAR_ENABLED = "recents_ram_bar_enabled"
    const val RECENTS_PILL_LOCK_ENABLED = "recents_pill_lock_enabled"
    const val RECENTS_KILL_ALL_ENABLED = "recents_kill_all_enabled"
}

enum class BlurPreset(val id: String, val label: String, val radiusPx: Int, val lucentAlphaPercent: Int) {
    STOCK("stock", "Stock", 0, 80),
    CRISP("crisp", "Crisp", 32, 72),
    LUCENT("lucent", "Lucent Glass", 56, 58),
    HEAVY("heavy", "Deep Frosted", 80, 48);

    companion object {
        fun fromId(raw: String?): BlurPreset =
            entries.firstOrNull { it.id == raw } ?: LUCENT
    }
}

data class MotionConfig(
    val cornerRadiusOverrideEnabled: Boolean = false,
    // Calibrated starting point for Nothing Phone (2a) physical bezel curves (tunable in UI).
    val cornerRadiusDp: Int = DEFAULT_PHONE2A_CORNER_DP,
    val animationSpeedPercent: Int = 100,
    val blurOverrideEnabled: Boolean = false,
    val blurPreset: BlurPreset = BlurPreset.LUCENT,
    val blurRadiusPx: Int = 48,
    val lucentAlphaPercent: Int = 62,
    val thermalSafeBlur: Boolean = true,
    val recentsRamBarEnabled: Boolean = true,
    val recentsPillLockEnabled: Boolean = false,
    val recentsKillAllEnabled: Boolean = false,
) {
    fun clamped(): MotionConfig = copy(
        cornerRadiusDp = cornerRadiusDp.coerceIn(MIN_CORNER_DP, MAX_CORNER_DP),
        animationSpeedPercent = animationSpeedPercent.coerceIn(MIN_ANIM_SPEED_PCT, MAX_ANIM_SPEED_PCT),
        blurRadiusPx = blurRadiusPx.coerceIn(0, MAX_BLUR_RADIUS_PX),
        lucentAlphaPercent = lucentAlphaPercent.coerceIn(MIN_LUCENT_ALPHA_PCT, 100),
    )

    companion object {
        const val MIN_CORNER_DP = 16
        const val MAX_CORNER_DP = 56
        const val DEFAULT_PHONE2A_CORNER_DP = 34
        const val MIN_ANIM_SPEED_PCT = 50
        const val MAX_ANIM_SPEED_PCT = 150
        const val MAX_BLUR_RADIUS_PX = 100
        const val THERMAL_SAFE_BLUR_CAP_PX = 52
        const val MIN_LUCENT_ALPHA_PCT = 25
    }
}

/**
 * Pure JVM-testable math helpers for corner radius conversion, thermal-capped blur radius,
 * animation duration scaling, and Recents RAM pill formatting.
 */
object MotionMath {
    fun dpToPx(dp: Int, density: Float): Int =
        (dp.coerceAtLeast(0) * density.coerceAtLeast(0.5f)).roundToInt()

    fun effectiveBlurRadius(requestedPx: Int, thermalSafe: Boolean): Int {
        val clamped = requestedPx.coerceIn(0, MotionConfig.MAX_BLUR_RADIUS_PX)
        return if (thermalSafe) clamped.coerceAtMost(MotionConfig.THERMAL_SAFE_BLUR_CAP_PX) else clamped
    }

    fun scaleDurationMs(baseDurationMs: Long, speedPercent: Int): Long {
        if (baseDurationMs <= 0L) return baseDurationMs
        val clampedSpeed = speedPercent.coerceIn(
            MotionConfig.MIN_ANIM_SPEED_PCT,
            MotionConfig.MAX_ANIM_SPEED_PCT,
        )
        // 100% = stock duration, 150% = faster (shorter duration), 50% = slower.
        return (baseDurationMs * 100.0 / clampedSpeed).roundToInt().toLong().coerceAtLeast(1L)
    }

    fun formatRamUsage(availableBytes: Long, totalBytes: Long): String {
        if (totalBytes <= 0L) return "RAM --"
        val used = (totalBytes - availableBytes).coerceAtLeast(0L)
        val usedGb = used / (1024.0 * 1024.0 * 1024.0)
        val totalGb = totalBytes / (1024.0 * 1024.0 * 1024.0)
        return String.format("%.1f / %.1f GB", usedGb, totalGb)
    }
}
