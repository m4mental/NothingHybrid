package io.github.nothinghybrid.core

import org.json.JSONArray
import org.json.JSONObject

/**
 * Strongly-typed configuration models and preference keys for Phase 2 Nothing Launcher hooks.
 * Stored cleanly in libxposed RemotePreferences (API 101/102).
 */
object LauncherPrefsKeys {
    const val GRID_OVERRIDE_ENABLED = "launcher_grid_override_enabled"
    const val GRID_ROWS = "launcher_grid_rows"
    const val GRID_COLS = "launcher_grid_cols"
    const val ICON_SCALE_PERCENT = "launcher_icon_scale_pct"
    const val HIDE_HOME_LABELS = "launcher_hide_home_labels"
    const val HIDE_DRAWER_LABELS = "launcher_hide_drawer_labels"

    const val DOUBLE_TAP_ACTION = "launcher_double_tap_action"
    const val SWIPE_DOWN_ACTION = "launcher_swipe_down_action"
    const val LANDSCAPE_MODE = "launcher_landscape_mode"

    const val MONO_SATURATION_PERCENT = "launcher_mono_sat_pct"
    const val MONO_CONTRAST_PERCENT = "launcher_mono_contrast_pct"
    const val MONO_FORCE_ALL_ICONS = "launcher_mono_force_all"

    const val DRAWER_FOLDERS_JSON = "launcher_drawer_folders_json"
    const val WIDGET_STACK_SHOW_DOTS = "launcher_widget_stack_dots"
}

enum class GestureAction(val id: String, val label: String) {
    NONE("none", "Disabled"),
    NOTIFICATIONS("notifications", "Notifications"),
    QUICK_SETTINGS("quick_settings", "Quick Settings"),
    SEARCH("search", "Global Search"),
    OPEN_MODULE("open_module", "Open NothingHybrid");

    companion object {
        fun fromId(raw: String?): GestureAction =
            entries.firstOrNull { it.id == raw } ?: NONE
    }
}

enum class LandscapeMode(val id: String, val label: String) {
    STOCK("stock", "Stock (Portrait)"),
    FULL_SENSOR("full_sensor", "Full Sensor"),
    SENSOR("sensor", "Landscape & Portrait");

    companion object {
        fun fromId(raw: String?): LandscapeMode =
            entries.firstOrNull { it.id == raw } ?: FULL_SENSOR
    }
}

data class CustomDrawerFolder(
    val id: String,
    val title: String,
    val coverEmoji: String = "✦",
    val packages: List<String> = emptyList(),
)

data class LauncherConfig(
    val gridOverrideEnabled: Boolean = false,
    val gridRows: Int = DEFAULT_GRID_ROWS,
    val gridCols: Int = DEFAULT_GRID_COLS,
    val iconScalePercent: Int = 100,
    val hideHomeLabels: Boolean = false,
    val hideDrawerLabels: Boolean = false,
    val doubleTapAction: GestureAction = GestureAction.NONE,
    val swipeDownAction: GestureAction = GestureAction.NOTIFICATIONS,
    val landscapeMode: LandscapeMode = LandscapeMode.FULL_SENSOR,
    val monoSaturationPercent: Int = 0,
    val monoContrastPercent: Int = 115,
    val monoForceAllIcons: Boolean = false,
    val drawerFolders: List<CustomDrawerFolder> = emptyList(),
    val widgetStackShowDots: Boolean = true,
) {
    fun clamped(): LauncherConfig = copy(
        gridRows = gridRows.coerceIn(MIN_GRID, MAX_GRID),
        gridCols = gridCols.coerceIn(MIN_GRID, MAX_GRID),
        iconScalePercent = iconScalePercent.coerceIn(MIN_ICON_SCALE, MAX_ICON_SCALE),
        monoSaturationPercent = monoSaturationPercent.coerceIn(0, 100),
        monoContrastPercent = monoContrastPercent.coerceIn(80, 160),
    )

    companion object {
        const val MIN_GRID = 4
        const val MAX_GRID = 7
        const val DEFAULT_GRID_ROWS = 5
        const val DEFAULT_GRID_COLS = 5
        const val MIN_ICON_SCALE = 75
        const val MAX_ICON_SCALE = 125
    }
}

object DrawerFolderCodec {
    fun encode(folders: List<CustomDrawerFolder>): String {
        val array = JSONArray()
        for (folder in folders) {
            val obj = JSONObject()
                .put("id", folder.id)
                .put("title", folder.title)
                .put("coverEmoji", folder.coverEmoji)
                .put("packages", JSONArray(folder.packages))
            array.put(obj)
        }
        return array.toString()
    }

    fun decode(raw: String?): List<CustomDrawerFolder> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    val id = obj.optString("id")
                    val title = obj.optString("title")
                    if (id.isBlank() || title.isBlank()) continue
                    val emoji = obj.optString("coverEmoji", "✦").ifBlank { "✦" }
                    val pkgsJson = obj.optJSONArray("packages")
                    val pkgs = buildList {
                        if (pkgsJson != null) {
                            for (j in 0 until pkgsJson.length()) {
                                val pkg = pkgsJson.optString(j)
                                if (pkg.isNotBlank()) add(pkg)
                            }
                        }
                    }
                    add(CustomDrawerFolder(id = id, title = title, coverEmoji = emoji, packages = pkgs))
                }
            }
        }.getOrDefault(emptyList())
    }
}

/**
 * Pure math helpers for generating Nothing-style monochrome + contrast 4x5 color matrices
 * without depending on Android framework classes (making them directly JVM unit-testable).
 */
object MonoMatrixMath {
    /**
     * Returns a 20-float Android ColorMatrix array applying [saturation] (0f..1f)
     * followed by linear [contrast] scaling (0.8f..1.6f).
     */
    fun build(saturation: Float, contrast: Float): FloatArray {
        val s = saturation.coerceIn(0f, 1f)
        val c = contrast.coerceIn(0.8f, 1.6f)
        val inv = 1f - s

        // ITU-R BT.709 luminance weights matching Android ColorMatrix.setSaturation
        val r = 0.213f * inv
        val g = 0.715f * inv
        val b = 0.072f * inv

        val t = (1f - c) * 127.5f

        return floatArrayOf(
            (r + s) * c, g * c,       b * c,       0f, t,
            r * c,       (g + s) * c, b * c,       0f, t,
            r * c,       g * c,       (b + s) * c, 0f, t,
            0f,          0f,          0f,          1f, 0f,
        )
    }
}
