package io.github.nothinghybrid.hook.systemui

import android.content.SharedPreferences
import io.github.nothinghybrid.core.BlurPreset
import io.github.nothinghybrid.core.ClockStyle
import io.github.nothinghybrid.core.ExtrasConfig
import io.github.nothinghybrid.core.ExtrasPrefsKeys
import io.github.nothinghybrid.core.MotionConfig
import io.github.nothinghybrid.core.MotionPrefsKeys
import io.github.nothinghybrid.core.RefreshHz
import io.github.nothinghybrid.core.RefreshRuleCodec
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

    fun readExtras(prefs: SharedPreferences?): ExtrasConfig {
        if (prefs == null) return ExtrasConfig()
        return ExtrasConfig(
            glyphBridgeEnabled = prefs.getBoolean(ExtrasPrefsKeys.GLYPH_BRIDGE_ENABLED, false),
            glyphMaxBrightnessPercent = prefs.getInt(ExtrasPrefsKeys.GLYPH_MAX_BRIGHTNESS_PERCENT, 65),
            glyphQuietHoursEnabled = prefs.getBoolean(ExtrasPrefsKeys.GLYPH_QUIET_HOURS_ENABLED, true),
            glyphQuietStartHour = prefs.getInt(ExtrasPrefsKeys.GLYPH_QUIET_START_HOUR, 23),
            glyphQuietEndHour = prefs.getInt(ExtrasPrefsKeys.GLYPH_QUIET_END_HOUR, 7),
            glyphMirrorProgress = prefs.getBoolean(ExtrasPrefsKeys.GLYPH_MIRROR_PROGRESS, true),
            glyphMirrorCharging = prefs.getBoolean(ExtrasPrefsKeys.GLYPH_MIRROR_CHARGING, true),
            refreshOverrideEnabled = prefs.getBoolean(ExtrasPrefsKeys.REFRESH_OVERRIDE_ENABLED, false),
            awayTimeFocusActive = prefs.getBoolean(ExtrasPrefsKeys.AWAY_TIME_FOCUS_ACTIVE, false),
            awayTimeTargetHz = prefs.getInt(ExtrasPrefsKeys.AWAY_TIME_TARGET_HZ, RefreshHz.HZ_60.hz),
            refreshRules = RefreshRuleCodec.decode(prefs.getString(ExtrasPrefsKeys.REFRESH_RULES_JSON, null)),
        ).clamped()
    }
}
