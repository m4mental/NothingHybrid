package io.github.nothinghybrid.core

/**
 * Target process/package constants used across scopes and module definitions.
 * Note: Under libxposed API 101/102, "system" represents system_server.
 */
object Scopes {
    const val LAUNCHER = "com.nothing.launcher"
    const val SYSTEM_UI = "com.android.systemui"
    const val SETTINGS = "com.android.settings"
    const val SYSTEM_SERVER = "system"

    val ALL: List<String> = listOf(LAUNCHER, SYSTEM_UI, SETTINGS, SYSTEM_SERVER)
}

/**
 * Centralized RemotePreferences group and key names.
 */
object PrefsKeys {
    const val GROUP_CONFIG = "nothinghybrid_config"
    const val GROUP_HEALTH = "nothinghybrid_health"

    const val MASTER_ENABLED = "master_enabled"
    const val CATEGORY_PREFIX = "category_"
    const val FEATURE_PREFIX = "feature_"
    const val CRASH_COUNT_PREFIX = "crash_count_"
    const val SCOPE_DISABLED_PREFIX = "scope_disabled_"
    const val LAST_CRASH_REASON_PREFIX = "last_crash_reason_"

    fun categoryKey(category: FeatureCategory): String = "$CATEGORY_PREFIX${category.id}"
    fun featureKey(featureId: String): String = "$FEATURE_PREFIX$featureId"
    fun crashCountKey(scope: String): String = "$CRASH_COUNT_PREFIX$scope"
    fun scopeDisabledKey(scope: String): String = "$SCOPE_DISABLED_PREFIX$scope"
    fun lastCrashReasonKey(scope: String): String = "$LAST_CRASH_REASON_PREFIX$scope"
}

enum class FeatureCategory(
    val id: String,
    val title: String,
    val subtitle: String,
    val primaryScope: String,
    val defaultEnabled: Boolean,
) {
    LAUNCHER(
        id = "launcher",
        title = "Nothing Launcher",
        subtitle = "Grid, gestures, drawer folders, icons & landscape",
        primaryScope = Scopes.LAUNCHER,
        defaultEnabled = true,
    ),
    RECENTS(
        id = "recents",
        title = "Recents & Motion",
        subtitle = "Phone (2a) corner radius, blur & pill menu extras",
        primaryScope = Scopes.SYSTEM_UI,
        defaultEnabled = false,
    ),
    SYSTEM_UI(
        id = "system_ui",
        title = "SystemUI & Status Bar",
        subtitle = "Split shade ratio, Ndot clock, icons & mono notifications",
        primaryScope = Scopes.SYSTEM_UI,
        defaultEnabled = false,
    ),
    SETTINGS(
        id = "settings",
        title = "Settings Integration",
        subtitle = "Quick shortcut entry inside Android Settings",
        primaryScope = Scopes.SETTINGS,
        defaultEnabled = false,
    ),
    EXTRAS(
        id = "extras",
        title = "Phone (2a) Extras",
        subtitle = "Live Updates Glyph bridge & refresh rate rules",
        primaryScope = Scopes.SYSTEM_SERVER,
        defaultEnabled = false,
    ),
}

enum class HookPhase(val label: String) {
    PHASE_1("Phase 1 · Live"),
    PHASE_2("Phase 2 · Launcher"),
    PHASE_3("Phase 3 · Motion"),
    PHASE_4("Phase 4 · SystemUI"),
    PHASE_5("Phase 5 · Extras"),
}

data class FeatureSpec(
    val id: String,
    val title: String,
    val description: String,
    val category: FeatureCategory,
    val scope: String,
    val phase: HookPhase,
    val inspiration: String,
    val defaultEnabled: Boolean = false,
    val isLiveNow: Boolean = false,
)
