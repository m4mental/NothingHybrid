package io.github.nothinghybrid.app

import android.app.Application
import android.content.Context
import android.content.SharedPreferences
import android.os.UserManager
import io.github.libxposed.service.XposedService
import io.github.libxposed.service.XposedServiceHelper
import io.github.nothinghybrid.core.BlurPreset
import io.github.nothinghybrid.core.ClockStyle
import io.github.nothinghybrid.core.CustomDrawerFolder
import io.github.nothinghybrid.core.DrawerFolderCodec
import io.github.nothinghybrid.core.FeatureCatalog
import io.github.nothinghybrid.core.FeatureCategory
import io.github.nothinghybrid.core.GestureAction
import io.github.nothinghybrid.core.LandscapeMode
import io.github.nothinghybrid.core.LauncherConfig
import io.github.nothinghybrid.core.LauncherPrefsKeys
import io.github.nothinghybrid.core.MotionConfig
import io.github.nothinghybrid.core.MotionPrefsKeys
import io.github.nothinghybrid.core.PrefsKeys
import io.github.nothinghybrid.core.StatusBarIconSlot
import io.github.nothinghybrid.core.SystemUiConfig
import io.github.nothinghybrid.core.SystemUiPrefsKeys
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class FrameworkUiState(
    val connected: Boolean = false,
    val frameworkName: String = "Connecting…",
    val frameworkVersion: String = "",
    val apiVersion: Int = 0,
    val scopes: Set<String> = emptySet(),
    val statusNote: String = "Waiting for Vector / LSPosed 2 binder",
)

data class ConfigUiState(
    val masterEnabled: Boolean = true,
    val categoryEnabled: Map<FeatureCategory, Boolean> = FeatureCategory.entries.associateWith { it.defaultEnabled },
    val featureEnabled: Map<String, Boolean> = FeatureCatalog.all.associate { it.id to it.defaultEnabled },
    val launcherConfig: LauncherConfig = LauncherConfig(),
    val motionConfig: MotionConfig = MotionConfig(),
    val systemUiConfig: SystemUiConfig = SystemUiConfig(),
    val lastSyncNote: String = "Local cache",
)

/**
 * Holds the single static XposedServiceHelper listener recommended by libxposed:service
 * and exposes reactive StateFlows to the Compose UI. Direct Boot safe.
 */
class NothingHybridApp : Application() {

    private val _frameworkState = MutableStateFlow(FrameworkUiState())
    val frameworkState: StateFlow<FrameworkUiState> = _frameworkState.asStateFlow()

    private val _configState = MutableStateFlow(ConfigUiState())
    val configState: StateFlow<ConfigUiState> = _configState.asStateFlow()

    private val _actionLogs = MutableStateFlow<List<String>>(emptyList())
    val actionLogs: StateFlow<List<String>> = _actionLogs.asStateFlow()

    @Volatile
    private var service: XposedService? = null

    private var listenerRegistered = false

    override fun onCreate() {
        super.onCreate()
        instance = this
        loadLocalConfigIfUnlocked()
        registerXposedServiceListener()
    }

    fun registerXposedServiceListener() {
        if (listenerRegistered) return
        listenerRegistered = true
        runCatching {
            XposedServiceHelper.registerListener(object : XposedServiceHelper.OnServiceListener {
                override fun onServiceBind(boundService: XposedService) {
                    service = boundService
                    val activeScopes = runCatching { boundService.scope.toSet() }.getOrDefault(emptySet())
                    _frameworkState.value = FrameworkUiState(
                        connected = true,
                        frameworkName = runCatching { boundService.frameworkName }.getOrDefault("LSPosed/Vector"),
                        frameworkVersion = runCatching { boundService.frameworkVersion }.getOrDefault(""),
                        apiVersion = runCatching { boundService.apiVersion }.getOrDefault(0),
                        scopes = activeScopes,
                        statusNote = "Connected via libxposed service binder",
                    )
                    appendLog("Service bound: ${boundService.frameworkName} (API ${boundService.apiVersion})")
                    syncFromRemotePrefs(boundService)
                }

                override fun onServiceDied(deadService: XposedService) {
                    service = null
                    _frameworkState.update {
                        it.copy(
                            connected = false,
                            statusNote = "Service disconnected — reopen or check Vector/LSPosed 2",
                        )
                    }
                    appendLog("Service binder died")
                }
            })
        }.onFailure {
            _frameworkState.update { state ->
                state.copy(statusNote = "Service unavailable: ${it.javaClass.simpleName}")
            }
            appendLog("Listener registration skipped: ${it.message}")
        }
    }

    fun setMasterEnabled(enabled: Boolean) {
        _configState.update { it.copy(masterEnabled = enabled) }
        persistBoolean(PrefsKeys.MASTER_ENABLED, enabled)
    }

    fun setCategoryEnabled(category: FeatureCategory, enabled: Boolean) {
        _configState.update { state ->
            state.copy(categoryEnabled = state.categoryEnabled + (category to enabled))
        }
        persistBoolean(PrefsKeys.categoryKey(category), enabled)
    }

    fun setFeatureEnabled(featureId: String, enabled: Boolean) {
        _configState.update { state ->
            state.copy(featureEnabled = state.featureEnabled + (featureId to enabled))
        }
        persistBoolean(PrefsKeys.featureKey(featureId), enabled)
    }

    fun updateLauncherConfig(transform: (LauncherConfig) -> LauncherConfig) {
        val next = transform(_configState.value.launcherConfig).clamped()
        _configState.update { it.copy(launcherConfig = next) }
        persistLauncherConfig(next)
    }

    fun updateMotionConfig(transform: (MotionConfig) -> MotionConfig) {
        val next = transform(_configState.value.motionConfig).clamped()
        _configState.update { it.copy(motionConfig = next) }
        persistMotionConfig(next)
    }

    fun updateSystemUiConfig(transform: (SystemUiConfig) -> SystemUiConfig) {
        val next = transform(_configState.value.systemUiConfig).clamped()
        _configState.update { it.copy(systemUiConfig = next) }
        persistSystemUiConfig(next)
    }

    fun addDrawerFolder(title: String, emoji: String) {
        val trimmed = title.trim()
        if (trimmed.isEmpty()) return
        val folder = CustomDrawerFolder(
            id = "fld_${System.currentTimeMillis()}",
            title = trimmed,
            coverEmoji = emoji.trim().ifEmpty { "✦" },
        )
        updateLauncherConfig { it.copy(drawerFolders = it.drawerFolders + folder) }
        appendLog("Added drawer folder: ${folder.coverEmoji} ${folder.title}")
    }

    fun removeDrawerFolder(id: String) {
        updateLauncherConfig { cfg ->
            cfg.copy(drawerFolders = cfg.drawerFolders.filterNot { it.id == id })
        }
    }

    fun resetCrashGuard(scope: String) {
        persistBoolean(PrefsKeys.scopeDisabledKey(scope), false)
        getRemoteOrLocalPrefs()?.edit()
            ?.putInt(PrefsKeys.crashCountKey(scope), 0)
            ?.putString(PrefsKeys.lastCrashReasonKey(scope), "")
            ?.apply()
        appendLog("CrashGuard reset requested for $scope")
    }

    fun requestRecommendedScopes() {
        val current = service ?: run {
            appendLog("Cannot request scopes: service not bound")
            return
        }
        val targets = listOf(
            "com.nothing.launcher",
            "com.android.systemui",
            "com.android.settings",
            "system",
        )
        runCatching {
            current.requestScope(targets, object : XposedService.OnScopeEventListener {
                override fun onScopeRequestApproved(approved: MutableList<String>) {
                    _frameworkState.update { it.copy(scopes = it.scopes + approved) }
                    appendLog("Scopes approved: ${approved.joinToString()}")
                }

                override fun onScopeRequestFailed(message: String) {
                    appendLog("Scope request failed: ${message}")
                }
            })
        }.onFailure {
            appendLog("Scope request error: ${it.message}")
        }
    }

    fun appendLog(message: String) {
        _actionLogs.update { (it + message).takeLast(100) }
    }

    private fun loadLocalConfigIfUnlocked() {
        readPrefsIntoState(deviceProtectedPrefs(), source = "Device-protected cache")
    }

    private fun syncFromRemotePrefs(boundService: XposedService) {
        runCatching {
            val remote = boundService.getRemotePreferences(PrefsKeys.GROUP_CONFIG)
            readPrefsIntoState(remote, source = "RemotePreferences synced")
        }.onFailure {
            appendLog("RemotePreferences read failed: ${it.message}")
        }
    }

    private fun readPrefsIntoState(prefs: SharedPreferences, source: String) {
        val master = prefs.getBoolean(PrefsKeys.MASTER_ENABLED, true)
        val categories = FeatureCategory.entries.associateWith {
            prefs.getBoolean(PrefsKeys.categoryKey(it), it.defaultEnabled)
        }
        val features = FeatureCatalog.all.associate {
            it.id to prefs.getBoolean(PrefsKeys.featureKey(it.id), it.defaultEnabled)
        }
        val launcher = LauncherConfig(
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
        val motion = MotionConfig(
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
        val systemUi = SystemUiConfig(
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

        _configState.value = ConfigUiState(
            masterEnabled = master,
            categoryEnabled = categories,
            featureEnabled = features,
            launcherConfig = launcher,
            motionConfig = motion,
            systemUiConfig = systemUi,
            lastSyncNote = source,
        )
    }

    private fun persistSystemUiConfig(cfg: SystemUiConfig) {
        val writer: (SharedPreferences.Editor) -> Unit = { editor ->
            editor.putInt(SystemUiPrefsKeys.SPLIT_SHADE_RATIO_PERCENT, cfg.splitShadeNotifRatioPercent)
                .putBoolean(SystemUiPrefsKeys.SPLIT_SHADE_SWIPE_POLISH, cfg.splitShadeSwipePolish)
                .putString(SystemUiPrefsKeys.HIDDEN_ICON_SLOTS, StatusBarIconSlot.encodeCsv(cfg.hiddenIconSlots))
                .putBoolean(SystemUiPrefsKeys.NOTHING_EARBUD_ICON, cfg.nothingEarbudIcon)
                .putBoolean(SystemUiPrefsKeys.HYBRID_CLOCK_ENABLED, cfg.hybridClockEnabled)
                .putString(SystemUiPrefsKeys.CLOCK_STYLE, cfg.clockStyle.id)
                .putBoolean(SystemUiPrefsKeys.CLOCK_SHOW_SECONDS, cfg.clockShowSeconds)
                .putBoolean(SystemUiPrefsKeys.MONO_NOTIF_ICONS_ENABLED, cfg.monoNotifIconsEnabled)
                .putInt(SystemUiPrefsKeys.MONO_NOTIF_CONTRAST_PERCENT, cfg.monoNotifContrastPercent)
                .putBoolean(SystemUiPrefsKeys.SETTINGS_SHORTCUT_ENABLED, cfg.settingsShortcutEnabled)
        }
        deviceProtectedPrefs().edit().also(writer).apply()
        val bound = service
        if (bound != null) {
            runCatching {
                bound.getRemotePreferences(PrefsKeys.GROUP_CONFIG).edit().also(writer).apply()
                _configState.update { it.copy(lastSyncNote = "SystemUI config synced") }
            }.onFailure {
                _configState.update { state -> state.copy(lastSyncNote = "Saved locally (remote error)") }
                appendLog("SystemUI config remote sync failed: ${it.message}")
            }
        } else {
            _configState.update { it.copy(lastSyncNote = "Saved locally (waiting for service)") }
        }
    }

    private fun persistMotionConfig(cfg: MotionConfig) {
        val writer: (SharedPreferences.Editor) -> Unit = { editor ->
            editor.putBoolean(MotionPrefsKeys.CORNER_RADIUS_OVERRIDE_ENABLED, cfg.cornerRadiusOverrideEnabled)
                .putInt(MotionPrefsKeys.CORNER_RADIUS_DP, cfg.cornerRadiusDp)
                .putInt(MotionPrefsKeys.ANIMATION_SPEED_PERCENT, cfg.animationSpeedPercent)
                .putBoolean(MotionPrefsKeys.BLUR_OVERRIDE_ENABLED, cfg.blurOverrideEnabled)
                .putString(MotionPrefsKeys.BLUR_PRESET, cfg.blurPreset.id)
                .putInt(MotionPrefsKeys.BLUR_RADIUS_PX, cfg.blurRadiusPx)
                .putInt(MotionPrefsKeys.LUCENT_ALPHA_PERCENT, cfg.lucentAlphaPercent)
                .putBoolean(MotionPrefsKeys.THERMAL_SAFE_BLUR, cfg.thermalSafeBlur)
                .putBoolean(MotionPrefsKeys.RECENTS_RAM_BAR_ENABLED, cfg.recentsRamBarEnabled)
                .putBoolean(MotionPrefsKeys.RECENTS_PILL_LOCK_ENABLED, cfg.recentsPillLockEnabled)
                .putBoolean(MotionPrefsKeys.RECENTS_KILL_ALL_ENABLED, cfg.recentsKillAllEnabled)
        }
        deviceProtectedPrefs().edit().also(writer).apply()
        val bound = service
        if (bound != null) {
            runCatching {
                bound.getRemotePreferences(PrefsKeys.GROUP_CONFIG).edit().also(writer).apply()
                _configState.update { it.copy(lastSyncNote = "Motion config synced") }
            }.onFailure {
                _configState.update { state -> state.copy(lastSyncNote = "Saved locally (remote error)") }
                appendLog("Motion config remote sync failed: ${it.message}")
            }
        } else {
            _configState.update { it.copy(lastSyncNote = "Saved locally (waiting for service)") }
        }
    }

    private fun persistLauncherConfig(cfg: LauncherConfig) {
        val writer: (SharedPreferences.Editor) -> Unit = { editor ->
            editor.putBoolean(LauncherPrefsKeys.GRID_OVERRIDE_ENABLED, cfg.gridOverrideEnabled)
                .putInt(LauncherPrefsKeys.GRID_ROWS, cfg.gridRows)
                .putInt(LauncherPrefsKeys.GRID_COLS, cfg.gridCols)
                .putInt(LauncherPrefsKeys.ICON_SCALE_PERCENT, cfg.iconScalePercent)
                .putBoolean(LauncherPrefsKeys.HIDE_HOME_LABELS, cfg.hideHomeLabels)
                .putBoolean(LauncherPrefsKeys.HIDE_DRAWER_LABELS, cfg.hideDrawerLabels)
                .putString(LauncherPrefsKeys.DOUBLE_TAP_ACTION, cfg.doubleTapAction.id)
                .putString(LauncherPrefsKeys.SWIPE_DOWN_ACTION, cfg.swipeDownAction.id)
                .putString(LauncherPrefsKeys.LANDSCAPE_MODE, cfg.landscapeMode.id)
                .putInt(LauncherPrefsKeys.MONO_SATURATION_PERCENT, cfg.monoSaturationPercent)
                .putInt(LauncherPrefsKeys.MONO_CONTRAST_PERCENT, cfg.monoContrastPercent)
                .putBoolean(LauncherPrefsKeys.MONO_FORCE_ALL_ICONS, cfg.monoForceAllIcons)
                .putString(LauncherPrefsKeys.DRAWER_FOLDERS_JSON, DrawerFolderCodec.encode(cfg.drawerFolders))
                .putBoolean(LauncherPrefsKeys.WIDGET_STACK_SHOW_DOTS, cfg.widgetStackShowDots)
        }
        deviceProtectedPrefs().edit().also(writer).apply()
        val bound = service
        if (bound != null) {
            runCatching {
                bound.getRemotePreferences(PrefsKeys.GROUP_CONFIG).edit().also(writer).apply()
                _configState.update { it.copy(lastSyncNote = "Launcher config synced") }
            }.onFailure {
                _configState.update { state -> state.copy(lastSyncNote = "Saved locally (remote error)") }
                appendLog("Launcher config remote sync failed: ${it.message}")
            }
        } else {
            _configState.update { it.copy(lastSyncNote = "Saved locally (waiting for service)") }
        }
    }

    private fun persistBoolean(key: String, value: Boolean) {
        deviceProtectedPrefs().edit().putBoolean(key, value).apply()
        val bound = service
        if (bound != null) {
            runCatching {
                bound.getRemotePreferences(PrefsKeys.GROUP_CONFIG)
                    .edit()
                    .putBoolean(key, value)
                    .apply()
                _configState.update { it.copy(lastSyncNote = "Synced to RemotePreferences") }
            }.onFailure {
                _configState.update { state -> state.copy(lastSyncNote = "Saved locally (remote error)") }
                appendLog("Remote write failed for $key: ${it.message}")
            }
        } else {
            _configState.update { it.copy(lastSyncNote = "Saved locally (waiting for service)") }
        }
    }

    private fun getRemoteOrLocalPrefs(): SharedPreferences? =
        runCatching { service?.getRemotePreferences(PrefsKeys.GROUP_CONFIG) }.getOrNull()
            ?: deviceProtectedPrefs()

    private fun deviceProtectedPrefs(): SharedPreferences {
        val ctx: Context = if (isUserUnlocked()) this else createDeviceProtectedStorageContext()
        return ctx.createDeviceProtectedStorageContext()
            .getSharedPreferences(PrefsKeys.GROUP_CONFIG, Context.MODE_PRIVATE)
    }

    private fun isUserUnlocked(): Boolean =
        runCatching {
            getSystemService(UserManager::class.java)?.isUserUnlocked == true
        }.getOrDefault(false)

    companion object {
        lateinit var instance: NothingHybridApp
            private set
    }
}
