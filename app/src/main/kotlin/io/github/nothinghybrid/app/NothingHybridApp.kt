package io.github.nothinghybrid.app

import android.app.Application
import android.content.Context
import android.content.SharedPreferences
import android.os.UserManager
import io.github.libxposed.service.XposedService
import io.github.libxposed.service.XposedServiceHelper
import io.github.nothinghybrid.core.FeatureCatalog
import io.github.nothinghybrid.core.FeatureCategory
import io.github.nothinghybrid.core.PrefsKeys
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
                    appendLog("Scope request failed: $message")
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
        val prefs = deviceProtectedPrefs()
        readPrefsIntoState(prefs, source = "Device-protected cache")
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
        _configState.value = ConfigUiState(
            masterEnabled = master,
            categoryEnabled = categories,
            featureEnabled = features,
            lastSyncNote = source,
        )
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
