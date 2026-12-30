package io.github.nothinghybrid.core

import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.roundToInt

/**
 * RemotePreferences keys for Phase 5 Phone (2a) Extras:
 * Live Updates -> Glyph Bridge, Per-App Refresh Rate & Away Time Focus integration.
 */
object ExtrasPrefsKeys {
    const val GLYPH_BRIDGE_ENABLED = "extras_glyph_bridge_enabled"
    const val GLYPH_MAX_BRIGHTNESS_PERCENT = "extras_glyph_max_brightness_pct"
    const val GLYPH_QUIET_HOURS_ENABLED = "extras_glyph_quiet_enabled"
    const val GLYPH_QUIET_START_HOUR = "extras_glyph_quiet_start_hour"
    const val GLYPH_QUIET_END_HOUR = "extras_glyph_quiet_end_hour"
    const val GLYPH_MIRROR_PROGRESS = "extras_glyph_mirror_progress"
    const val GLYPH_MIRROR_CHARGING = "extras_glyph_mirror_charging"

    const val REFRESH_OVERRIDE_ENABLED = "extras_refresh_override_enabled"
    const val AWAY_TIME_FOCUS_ACTIVE = "extras_away_time_focus_active"
    const val AWAY_TIME_TARGET_HZ = "extras_away_time_target_hz"
    const val REFRESH_RULES_JSON = "extras_refresh_rules_json"
}

enum class RefreshHz(val hz: Int, val label: String) {
    HZ_60(60, "60 Hz"),
    HZ_90(90, "90 Hz"),
    HZ_120(120, "120 Hz");

    companion object {
        fun fromHz(value: Int): RefreshHz =
            entries.firstOrNull { it.hz == value } ?: HZ_120
    }
}

data class RefreshRule(
    val packageName: String,
    val targetHz: Int,
)

data class ExtrasConfig(
    val glyphBridgeEnabled: Boolean = false,
    val glyphMaxBrightnessPercent: Int = 65,
    val glyphQuietHoursEnabled: Boolean = true,
    val glyphQuietStartHour: Int = 23,
    val glyphQuietEndHour: Int = 7,
    val glyphMirrorProgress: Boolean = true,
    val glyphMirrorCharging: Boolean = true,
    val refreshOverrideEnabled: Boolean = false,
    val awayTimeFocusActive: Boolean = false,
    val awayTimeTargetHz: Int = RefreshHz.HZ_60.hz,
    val refreshRules: List<RefreshRule> = emptyList(),
) {
    fun clamped(): ExtrasConfig = copy(
        glyphMaxBrightnessPercent = glyphMaxBrightnessPercent.coerceIn(10, 100),
        glyphQuietStartHour = glyphQuietStartHour.coerceIn(0, 23),
        glyphQuietEndHour = glyphQuietEndHour.coerceIn(0, 23),
        awayTimeTargetHz = RefreshHz.fromHz(awayTimeTargetHz).hz,
        refreshRules = refreshRules
            .filter { it.packageName.isNotBlank() }
            .distinctBy { it.packageName }
            .map { it.copy(targetHz = RefreshHz.fromHz(it.targetHz).hz) },
    )
}

object RefreshRuleCodec {
    fun encode(rules: List<RefreshRule>): String {
        val array = JSONArray()
        for (rule in rules) {
            array.put(
                JSONObject()
                    .put("packageName", rule.packageName.trim())
                    .put("targetHz", RefreshHz.fromHz(rule.targetHz).hz),
            )
        }
        return array.toString()
    }

    fun decode(raw: String?): List<RefreshRule> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    val pkg = obj.optString("packageName").trim()
                    if (pkg.isBlank()) continue
                    val hz = RefreshHz.fromHz(obj.optInt("targetHz", 120)).hz
                    add(RefreshRule(packageName = pkg, targetHz = hz))
                }
            }
        }.getOrDefault(emptyList())
    }
}

/**
 * Pure JVM-testable helpers for Phone (2a) Glyph progress strip mapping and refresh rate resolution.
 */
object GlyphMath {
    const val PHONE_2A_C1_SEGMENTS = 24
    const val ACTION_GLYPH_PROGRESS = "io.github.nothinghybrid.action.GLYPH_PROGRESS"

    fun progressToSegments(progress: Int, max: Int, totalSegments: Int = PHONE_2A_C1_SEGMENTS): Int {
        if (max <= 0 || totalSegments <= 0) return 0
        val ratio = (progress.toDouble() / max.toDouble()).coerceIn(0.0, 1.0)
        return (ratio * totalSegments).roundToInt().coerceIn(0, totalSegments)
    }

    fun isWithinQuietHours(hourOfDay: Int, startHour: Int, endHour: Int): Boolean {
        val h = hourOfDay.coerceIn(0, 23)
        val s = startHour.coerceIn(0, 23)
        val e = endHour.coerceIn(0, 23)
        return when {
            s == e -> false
            s < e -> h in s until e
            else -> h >= s || h < e // overnight span e.g. 23 -> 7
        }
    }

    fun resolveTargetRefreshHz(packageName: String?, config: ExtrasConfig): Int? {
        if (!config.refreshOverrideEnabled) return null
        if (config.awayTimeFocusActive) return RefreshHz.fromHz(config.awayTimeTargetHz).hz
        if (packageName.isNullOrBlank()) return null
        return config.refreshRules.firstOrNull { it.packageName == packageName }?.targetHz
    }
}
