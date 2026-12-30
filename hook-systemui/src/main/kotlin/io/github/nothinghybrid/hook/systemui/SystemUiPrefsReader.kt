package io.github.nothinghybrid.hook.systemui

import android.content.SharedPreferences
import io.github.nothinghybrid.core.BlurPreset
import io.github.nothinghybrid.core.ClockStyle
import io.github.nothinghybrid.core.MotionConfig
import io.github.nothinghybrid.core.MotionPrefsKeys
import io.github.nothinghybrid.core.StatusBarIconSlot
import io.github.nothinghybrid.core.SystemUiConfig
import io.github.nothinghybrid.core.SystemUiPrefsKeys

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

    fun readSystemUi(prefs: SharedPreferences?): SystemUiConfig {
        if (prefs == null) return SystemUiConfig()
        return SystemUiConfig(
            splitShadeNotifRatioPercent = prefs.getInt(
                SystemUiPrefsKeys.SPLIT_SHADE_RATIO_PERCENT,
                SystemUiConfig.DEFAULT_SPLIT_NOTIF_RATIO_PCT,
            ),
            splitShadeSwipePolish = prefs.getBoolean(SystemUiPrefsKeys.SPLIT_SHADE_SWIPE_POLISH, true),
            hiddenIconSlots = StatusBarIconSlot.decodeCsv(
                prefs.getString(SystemUiPrefsKeys.HIDDEN_ICON_SLOTS, null),
            ),
            nothingEarbudIcon = prefs.getBoolean(SystemUiPrefsKeys.NOTHING_EARBUD_ICON, true),
            hybridClockEnabled = prefs.getBoolean(SystemUiPrefsKeys.HYBRID_CLOCK_ENABLED, false),
            clockStyle = ClockStyle.fromId(
                prefs.getString(SystemUiPrefsKeys.CLOCK_STYLE, ClockStyle.NDOT_HYBRID.id),
            ),
            clockShowSeconds = prefs.getBoolean(SystemUiPrefsKeys.CLOCK_SHOW_SECONDS, false),
            monoNotifIconsEnabled = prefs.getBoolean(SystemUiPrefsKeys.MONO_NOTIF_ICONS_ENABLED, false),
            monoNotifContrastPercent = prefs.getInt(SystemUiPrefsKeys.MONO_NOTIF_CONTRAST_PERCENT, 115),
            settingsShortcutEnabled = prefs.getBoolean(SystemUiPrefsKeys.SETTINGS_SHORTCUT_ENABLED, true),
        ).clamped()
    }
}
