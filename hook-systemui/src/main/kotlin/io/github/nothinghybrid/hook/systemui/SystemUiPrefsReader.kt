package io.github.nothinghybrid.hook.systemui

import android.content.SharedPreferences
import io.github.nothinghybrid.core.BlurPreset
import io.github.nothinghybrid.core.MotionConfig
import io.github.nothinghybrid.core.MotionPrefsKeys

internal object SystemUiPrefsReader {
    fun readMotion(prefs: SharedPreferences?): MotionConfig {
        if (prefs == null) return MotionConfig()
        return MotionConfig(
            cornerRadiusOverrideEnabled = prefs.getBoolean(MotionPrefsKeys.CORNER_RADIUS_OVERRIDE_ENABLED, false),
            cornerRadiusDp = prefs.getInt(MotionPrefsKeys.CORNER_RADIUS_DP, MotionConfig.DEFAULT_PHONE2A_CORNER_DP),
            animationSpeedPercent = prefs.getInt(MotionPrefsKeys.ANIMATION_SPEED_PERCENT, 100),
            blurOverrideEnabled = prefs.getBoolean(MotionPrefsKeys.BLUR_OVERRIDE_ENABLED, false),
            blurPreset = BlurPreset.fromId(prefs.getString(MotionPrefsKeys.BLUR_PRESET, BlurPreset.LUCENT.id)),
            blurRadiusPx = prefs.getInt(MotionPrefsKeys.BLUR_RADIUS_PX, 48),
            lucentAlphaPercent = prefs.getInt(MotionPrefsKeys.LUCENT_ALPHA_PERCENT, 62),
            thermalSafeBlur = prefs.getBoolean(MotionPrefsKeys.THERMAL_SAFE_BLUR, true),
            recentsRamBarEnabled = prefs.getBoolean(MotionPrefsKeys.RECENTS_RAM_BAR_ENABLED, true),
            recentsPillLockEnabled = prefs.getBoolean(MotionPrefsKeys.RECENTS_PILL_LOCK_ENABLED, false),
            recentsKillAllEnabled = prefs.getBoolean(MotionPrefsKeys.RECENTS_KILL_ALL_ENABLED, false),
        ).clamped()
    }
}
