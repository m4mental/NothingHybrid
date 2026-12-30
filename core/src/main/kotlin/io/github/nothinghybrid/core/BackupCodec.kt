package io.github.nothinghybrid.core

import org.json.JSONArray
import org.json.JSONObject

/**
 * Full versioned configuration snapshot used by Phase 6 Backup Export / Import.
 */
data class BackupSnapshot(
    val schemaVersion: Int = CURRENT_SCHEMA_VERSION,
    val exportedAtMs: Long = System.currentTimeMillis(),
    val masterEnabled: Boolean,
    val categoryEnabled: Map<String, Boolean>,
    val featureEnabled: Map<String, Boolean>,
    val launcherConfig: LauncherConfig,
    val motionConfig: MotionConfig,
    val systemUiConfig: SystemUiConfig,
    val extrasConfig: ExtrasConfig,
) {
    companion object {
        const val CURRENT_SCHEMA_VERSION = 1
    }
}

object BackupCodec {
    fun encode(snapshot: BackupSnapshot): String {
        val root = JSONObject()
            .put("schemaVersion", snapshot.schemaVersion)
            .put("exportedAtMs", snapshot.exportedAtMs)
            .put("masterEnabled", snapshot.masterEnabled)
            .put("categories", mapToJson(snapshot.categoryEnabled))
            .put("features", mapToJson(snapshot.featureEnabled))
            .put("launcher", JSONObject()
                .put("gridOverrideEnabled", snapshot.launcherConfig.gridOverrideEnabled)
                .put("gridRows", snapshot.launcherConfig.gridRows)
                .put("gridCols", snapshot.launcherConfig.gridCols)
                .put("iconScalePercent", snapshot.launcherConfig.iconScalePercent)
                .put("hideHomeLabels", snapshot.launcherConfig.hideHomeLabels)
                .put("hideDrawerLabels", snapshot.launcherConfig.hideDrawerLabels)
                .put("doubleTapAction", snapshot.launcherConfig.doubleTapAction.id)
                .put("swipeDownAction", snapshot.launcherConfig.swipeDownAction.id)
                .put("landscapeMode", snapshot.launcherConfig.landscapeMode.id)
                .put("monoSaturationPercent", snapshot.launcherConfig.monoSaturationPercent)
                .put("monoContrastPercent", snapshot.launcherConfig.monoContrastPercent)
                .put("monoForceAllIcons", snapshot.launcherConfig.monoForceAllIcons)
                .put("drawerFolders", JSONArray(DrawerFolderCodec.encode(snapshot.launcherConfig.drawerFolders)))
                .put("widgetStackShowDots", snapshot.launcherConfig.widgetStackShowDots))
            .put("motion", JSONObject()
                .put("cornerRadiusOverrideEnabled", snapshot.motionConfig.cornerRadiusOverrideEnabled)
                .put("cornerRadiusDp", snapshot.motionConfig.cornerRadiusDp)
                .put("animationSpeedPercent", snapshot.motionConfig.animationSpeedPercent)
                .put("blurOverrideEnabled", snapshot.motionConfig.blurOverrideEnabled)
                .put("blurPreset", snapshot.motionConfig.blurPreset.id)
                .put("blurRadiusPx", snapshot.motionConfig.blurRadiusPx)
                .put("lucentAlphaPercent", snapshot.motionConfig.lucentAlphaPercent)
                .put("thermalSafeBlur", snapshot.motionConfig.thermalSafeBlur)
                .put("recentsRamBarEnabled", snapshot.motionConfig.recentsRamBarEnabled)
                .put("recentsPillLockEnabled", snapshot.motionConfig.recentsPillLockEnabled)
                .put("recentsKillAllEnabled", snapshot.motionConfig.recentsKillAllEnabled))
            .put("systemUi", JSONObject()
                .put("splitShadeNotifRatioPercent", snapshot.systemUiConfig.splitShadeNotifRatioPercent)
                .put("splitShadeSwipePolish", snapshot.systemUiConfig.splitShadeSwipePolish)
                .put("hiddenIconSlots", StatusBarIconSlot.encodeCsv(snapshot.systemUiConfig.hiddenIconSlots))
                .put("nothingEarbudIcon", snapshot.systemUiConfig.nothingEarbudIcon)
                .put("hybridClockEnabled", snapshot.systemUiConfig.hybridClockEnabled)
                .put("clockStyle", snapshot.systemUiConfig.clockStyle.id)
                .put("clockShowSeconds", snapshot.systemUiConfig.clockShowSeconds)
                .put("monoNotifIconsEnabled", snapshot.systemUiConfig.monoNotifIconsEnabled)
                .put("monoNotifContrastPercent", snapshot.systemUiConfig.monoNotifContrastPercent)
                .put("settingsShortcutEnabled", snapshot.systemUiConfig.settingsShortcutEnabled))
            .put("extras", JSONObject()
                .put("glyphBridgeEnabled", snapshot.extrasConfig.glyphBridgeEnabled)
                .put("glyphMaxBrightnessPercent", snapshot.extrasConfig.glyphMaxBrightnessPercent)
                .put("glyphQuietHoursEnabled", snapshot.extrasConfig.glyphQuietHoursEnabled)
                .put("glyphQuietStartHour", snapshot.extrasConfig.glyphQuietStartHour)
                .put("glyphQuietEndHour", snapshot.extrasConfig.glyphQuietEndHour)
                .put("glyphMirrorProgress", snapshot.extrasConfig.glyphMirrorProgress)
                .put("glyphMirrorCharging", snapshot.extrasConfig.glyphMirrorCharging)
                .put("refreshOverrideEnabled", snapshot.extrasConfig.refreshOverrideEnabled)
                .put("awayTimeFocusActive", snapshot.extrasConfig.awayTimeFocusActive)
                .put("awayTimeTargetHz", snapshot.extrasConfig.awayTimeTargetHz)
                .put("refreshRules", JSONArray(RefreshRuleCodec.encode(snapshot.extrasConfig.refreshRules))))
        return root.toString(2)
    }

    fun decode(raw: String): Result<BackupSnapshot> = runCatching {
        val root = JSONObject(raw)
        val version = root.optInt("schemaVersion", 0)
        require(version in 1..BackupSnapshot.CURRENT_SCHEMA_VERSION) {
            "Unsupported backup schemaVersion=$version"
        }

        val l = root.optJSONObject("launcher") ?: JSONObject()
        val m = root.optJSONObject("motion") ?: JSONObject()
        val s = root.optJSONObject("systemUi") ?: JSONObject()
        val e = root.optJSONObject("extras") ?: JSONObject()

        BackupSnapshot(
            schemaVersion = version,
            exportedAtMs = root.optLong("exportedAtMs", 0L),
            masterEnabled = root.optBoolean("masterEnabled", true),
            categoryEnabled = jsonToMap(root.optJSONObject("categories")),
            featureEnabled = jsonToMap(root.optJSONObject("features")),
            launcherConfig = LauncherConfig(
                gridOverrideEnabled = l.optBoolean("gridOverrideEnabled", false),
                gridRows = l.optInt("gridRows", LauncherConfig.DEFAULT_GRID_ROWS),
                gridCols = l.optInt("gridCols", LauncherConfig.DEFAULT_GRID_COLS),
                iconScalePercent = l.optInt("iconScalePercent", 100),
                hideHomeLabels = l.optBoolean("hideHomeLabels", false),
                hideDrawerLabels = l.optBoolean("hideDrawerLabels", false),
                doubleTapAction = GestureAction.fromId(l.optString("doubleTapAction", null)),
                swipeDownAction = GestureAction.fromId(l.optString("swipeDownAction", GestureAction.NOTIFICATIONS.id)),
                landscapeMode = LandscapeMode.fromId(l.optString("landscapeMode", LandscapeMode.FULL_SENSOR.id)),
                monoSaturationPercent = l.optInt("monoSaturationPercent", 0),
                monoContrastPercent = l.optInt("monoContrastPercent", 115),
                monoForceAllIcons = l.optBoolean("monoForceAllIcons", false),
                drawerFolders = DrawerFolderCodec.decode(l.optJSONArray("drawerFolders")?.toString()),
                widgetStackShowDots = l.optBoolean("widgetStackShowDots", true),
            ).clamped(),
            motionConfig = MotionConfig(
                cornerRadiusOverrideEnabled = m.optBoolean("cornerRadiusOverrideEnabled", false),
                cornerRadiusDp = m.optInt("cornerRadiusDp", MotionConfig.DEFAULT_PHONE2A_CORNER_DP),
                animationSpeedPercent = m.optInt("animationSpeedPercent", 100),
                blurOverrideEnabled = m.optBoolean("blurOverrideEnabled", false),
                blurPreset = BlurPreset.fromId(m.optString("blurPreset", BlurPreset.LUCENT.id)),
                blurRadiusPx = m.optInt("blurRadiusPx", 48),
                lucentAlphaPercent = m.optInt("lucentAlphaPercent", 62),
                thermalSafeBlur = m.optBoolean("thermalSafeBlur", true),
                recentsRamBarEnabled = m.optBoolean("recentsRamBarEnabled", true),
                recentsPillLockEnabled = m.optBoolean("recentsPillLockEnabled", false),
                recentsKillAllEnabled = m.optBoolean("recentsKillAllEnabled", false),
            ).clamped(),
            systemUiConfig = SystemUiConfig(
                splitShadeNotifRatioPercent = s.optInt(
                    "splitShadeNotifRatioPercent",
                    SystemUiConfig.DEFAULT_SPLIT_NOTIF_RATIO_PCT,
                ),
                splitShadeSwipePolish = s.optBoolean("splitShadeSwipePolish", true),
                hiddenIconSlots = StatusBarIconSlot.decodeCsv(s.optString("hiddenIconSlots", null)),
                nothingEarbudIcon = s.optBoolean("nothingEarbudIcon", true),
                hybridClockEnabled = s.optBoolean("hybridClockEnabled", false),
                clockStyle = ClockStyle.fromId(s.optString("clockStyle", ClockStyle.NDOT_HYBRID.id)),
                clockShowSeconds = s.optBoolean("clockShowSeconds", false),
                monoNotifIconsEnabled = s.optBoolean("monoNotifIconsEnabled", false),
                monoNotifContrastPercent = s.optInt("monoNotifContrastPercent", 115),
                settingsShortcutEnabled = s.optBoolean("settingsShortcutEnabled", true),
            ).clamped(),
            extrasConfig = ExtrasConfig(
                glyphBridgeEnabled = e.optBoolean("glyphBridgeEnabled", false),
                glyphMaxBrightnessPercent = e.optInt("glyphMaxBrightnessPercent", 65),
                glyphQuietHoursEnabled = e.optBoolean("glyphQuietHoursEnabled", true),
                glyphQuietStartHour = e.optInt("glyphQuietStartHour", 23),
                glyphQuietEndHour = e.optInt("glyphQuietEndHour", 7),
                glyphMirrorProgress = e.optBoolean("glyphMirrorProgress", true),
                glyphMirrorCharging = e.optBoolean("glyphMirrorCharging", true),
                refreshOverrideEnabled = e.optBoolean("refreshOverrideEnabled", false),
                awayTimeFocusActive = e.optBoolean("awayTimeFocusActive", false),
                awayTimeTargetHz = e.optInt("awayTimeTargetHz", RefreshHz.HZ_60.hz),
                refreshRules = RefreshRuleCodec.decode(e.optJSONArray("refreshRules")?.toString()),
            ).clamped(),
        )
    }

    private fun mapToJson(map: Map<String, Boolean>): JSONObject {
        val obj = JSONObject()
        map.forEach { (k, v) -> obj.put(k, v) }
        return obj
    }

    private fun jsonToMap(obj: JSONObject?): Map<String, Boolean> {
        if (obj == null) return emptyMap()
        val out = mutableMapOf<String, Boolean>()
        val keys = obj.keys()
        while (keys.hasNext()) {
            val key = keys.next()
            out[key] = obj.optBoolean(key, false)
        }
        return out
    }
}
