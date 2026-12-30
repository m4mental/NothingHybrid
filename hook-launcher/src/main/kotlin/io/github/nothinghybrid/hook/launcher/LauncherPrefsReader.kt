package io.github.nothinghybrid.hook.launcher

import android.content.SharedPreferences
import io.github.nothinghybrid.core.DrawerFolderCodec
import io.github.nothinghybrid.core.GestureAction
import io.github.nothinghybrid.core.LandscapeMode
import io.github.nothinghybrid.core.LauncherConfig
import io.github.nothinghybrid.core.LauncherPrefsKeys

internal object LauncherPrefsReader {
    fun read(prefs: SharedPreferences?): LauncherConfig {
        if (prefs == null) return LauncherConfig()
        return LauncherConfig(
            gridOverrideEnabled = prefs.getBoolean(LauncherPrefsKeys.GRID_OVERRIDE_ENABLED, false),
            gridRows = prefs.getInt(LauncherPrefsKeys.GRID_ROWS, LauncherConfig.DEFAULT_GRID_ROWS),
            gridCols = prefs.getInt(LauncherPrefsKeys.GRID_COLS, LauncherConfig.DEFAULT_GRID_COLS),
            iconScalePercent = prefs.getInt(LauncherPrefsKeys.ICON_SCALE_PERCENT, 100),
            hideHomeLabels = prefs.getBoolean(LauncherPrefsKeys.HIDE_HOME_LABELS, false),
            hideDrawerLabels = prefs.getBoolean(LauncherPrefsKeys.HIDE_DRAWER_LABELS, false),
            doubleTapAction = GestureAction.fromId(prefs.getString(LauncherPrefsKeys.DOUBLE_TAP_ACTION, null)),
            swipeDownAction = GestureAction.fromId(
                prefs.getString(LauncherPrefsKeys.SWIPE_DOWN_ACTION, GestureAction.NOTIFICATIONS.id),
            ),
            landscapeMode = LandscapeMode.fromId(
                prefs.getString(LauncherPrefsKeys.LANDSCAPE_MODE, LandscapeMode.FULL_SENSOR.id),
            ),
            monoSaturationPercent = prefs.getInt(LauncherPrefsKeys.MONO_SATURATION_PERCENT, 0),
            monoContrastPercent = prefs.getInt(LauncherPrefsKeys.MONO_CONTRAST_PERCENT, 115),
            monoForceAllIcons = prefs.getBoolean(LauncherPrefsKeys.MONO_FORCE_ALL_ICONS, false),
            drawerFolders = DrawerFolderCodec.decode(prefs.getString(LauncherPrefsKeys.DRAWER_FOLDERS_JSON, null)),
            widgetStackShowDots = prefs.getBoolean(LauncherPrefsKeys.WIDGET_STACK_SHOW_DOTS, true),
        ).clamped()
    }
}
