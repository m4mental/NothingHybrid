package io.github.nothinghybrid.core

/**
 * Single source of truth for all roadmap features displayed in the UI and wired into the registry.
 */
object FeatureCatalog {
    val all: List<FeatureSpec> = listOf(
        // Phase 1: Safe live diagnostics hooks
        FeatureSpec(
            id = "launcher_diagnostics",
            title = "Launcher Diagnostics Probe",
            description = "Safely hooks Launcher Application.onCreate() to verify API 101/102 binding and build version.",
            category = FeatureCategory.LAUNCHER,
            scope = Scopes.LAUNCHER,
            phase = HookPhase.PHASE_1,
            inspiration = "NothingHybrid Core",
            defaultEnabled = true,
            isLiveNow = true,
        ),
        FeatureSpec(
            id = "systemui_diagnostics",
            title = "SystemUI Diagnostics Probe",
            description = "Safely logs SystemUI process attach and verifies RemotePreferences sync.",
            category = FeatureCategory.SYSTEM_UI,
            scope = Scopes.SYSTEM_UI,
            phase = HookPhase.PHASE_1,
            inspiration = "NothingHybrid Core",
            defaultEnabled = false,
            isLiveNow = true,
        ),

        // Phase 2: Nothing Launcher
        FeatureSpec(
            id = "launcher_grid_padding",
            title = "Custom Grid & Label Visibility",
            description = "Override home rows/columns, icon scale, and hide labels on home screen only (AOSP Launcher3 + safe fallback).",
            category = FeatureCategory.LAUNCHER,
            scope = Scopes.LAUNCHER,
            phase = HookPhase.PHASE_2,
            inspiration = "Custom",
            isLiveNow = true,
        ),
        FeatureSpec(
            id = "launcher_gestures",
            title = "Home Gestures (Double-Tap / Swipe)",
            description = "Double-tap & swipe-down actions hooked via Activity touch dispatch (Notifications / QS / Search).",
            category = FeatureCategory.LAUNCHER,
            scope = Scopes.LAUNCHER,
            phase = HookPhase.PHASE_2,
            inspiration = "Custom",
            isLiveNow = true,
        ),
        FeatureSpec(
            id = "launcher_drawer_folders",
            title = "Custom App Drawer Folders",
            description = "Custom drawer folder config & dot-matrix/emoji covers; hooks AllAppsContainerView when matched.",
            category = FeatureCategory.LAUNCHER,
            scope = Scopes.LAUNCHER,
            phase = HookPhase.PHASE_2,
            inspiration = "Nothing2Something",
        ),
        FeatureSpec(
            id = "launcher_mono_icons",
            title = "Auto-Monochrome & Dot-Matrix Icons",
            description = "Applies tunable monochrome/contrast ColorMatrix tinting to unsupported third-party icons.",
            category = FeatureCategory.LAUNCHER,
            scope = Scopes.LAUNCHER,
            phase = HookPhase.PHASE_2,
            inspiration = "Nothing2Something",
            isLiveNow = true,
        ),
        FeatureSpec(
            id = "launcher_landscape",
            title = "Landscape Home & Drawer",
            description = "Unlocks Activity orientation on Nothing Launcher (Stock / Sensor / Full Sensor).",
            category = FeatureCategory.LAUNCHER,
            scope = Scopes.LAUNCHER,
            phase = HookPhase.PHASE_2,
            inspiration = "Nothing2Something",
            isLiveNow = true,
        ),
        FeatureSpec(
            id = "launcher_widget_stack",
            title = "Widget Stacking",
            description = "Stack model & dot-indicator config; awaiting Phone (2a) NOS 5.0 widget host mapping.",
            category = FeatureCategory.LAUNCHER,
            scope = Scopes.LAUNCHER,
            phase = HookPhase.PHASE_2,
            inspiration = "Community Request",
        ),

        // Phase 3: Recents & Motion
        FeatureSpec(
            id = "motion_corner_radius",
            title = "Phone (2a) Corner Radius & Fluid Motion",
            description = "Overrides rounded_corner_radius resources to match Phone (2a) bezel curves (system scope, protective).",
            category = FeatureCategory.RECENTS,
            scope = Scopes.SYSTEM_SERVER,
            phase = HookPhase.PHASE_3,
            inspiration = "NothingKit",
            isLiveNow = true,
        ),
        FeatureSpec(
            id = "recents_pill_extras",
            title = "Recents Pill Menu & RAM Bar",
            description = "RAM usage formatter & RecentsView / OverviewActionsView probe (awaiting NOS 5.0 mapping for pill actions).",
            category = FeatureCategory.RECENTS,
            scope = Scopes.SYSTEM_UI,
            phase = HookPhase.PHASE_3,
            inspiration = "Nothing2Something / NothingKit",
        ),
        FeatureSpec(
            id = "ui_real_blur",
            title = "Real Blur & Lucent Translucency",
            description = "Tunes Window.setBackgroundBlurRadius() with Dimensity 7200 Pro thermal-safe blur cap.",
            category = FeatureCategory.RECENTS,
            scope = Scopes.SYSTEM_UI,
            phase = HookPhase.PHASE_3,
            inspiration = "NothingKit",
            isLiveNow = true,
        ),

        // Phase 4: SystemUI & Settings
        FeatureSpec(
            id = "sysui_split_shade_ratio",
            title = "Split Shade Swipe Ratio",
            description = "Custom left/right top-edge split between Notifications and Quick Settings (candidate hook + fallback).",
            category = FeatureCategory.SYSTEM_UI,
            scope = Scopes.SYSTEM_UI,
            phase = HookPhase.PHASE_4,
            inspiration = "Custom",
            isLiveNow = true,
        ),
        FeatureSpec(
            id = "sysui_statusbar_icons",
            title = "Hide Extra Status Bar Icons",
            description = "Filters StatusBarIconController slots (alarm, mute, VPN, DND, etc.) with Nothing earbud BT probe.",
            category = FeatureCategory.SYSTEM_UI,
            scope = Scopes.SYSTEM_UI,
            phase = HookPhase.PHASE_4,
            inspiration = "Nothing Tweaks",
            isLiveNow = true,
        ),
        FeatureSpec(
            id = "sysui_ndot_hybrid_clock",
            title = "Ndot / Geist Hybrid Clock",
            description = "Applies Ndot/dot-matrix typeface fallback & optional seconds on SystemUI status bar Clock.",
            category = FeatureCategory.SYSTEM_UI,
            scope = Scopes.SYSTEM_UI,
            phase = HookPhase.PHASE_4,
            inspiration = "Nothing2Something",
            isLiveNow = true,
        ),
        FeatureSpec(
            id = "sysui_mono_notif_icons",
            title = "Monochrome Notification Icons",
            description = "Tints large colored OS 5.0 notification icons using ColorMatrixColorFilter to match Nothing mono theme.",
            category = FeatureCategory.SYSTEM_UI,
            scope = Scopes.SYSTEM_UI,
            phase = HookPhase.PHASE_4,
            inspiration = "Community Request",
            isLiveNow = true,
        ),
        FeatureSpec(
            id = "settings_shortcut_entry",
            title = "Show in Android Settings",
            description = "Injects a NothingHybrid shortcut card inside Android Settings top-level dashboard.",
            category = FeatureCategory.SETTINGS,
            scope = Scopes.SETTINGS,
            phase = HookPhase.PHASE_4,
            inspiration = "Nothing Tweaks",
            isLiveNow = true,
        ),

        // Phase 5: Phone (2a) Extras
        FeatureSpec(
            id = "extras_live_glyph_bridge",
            title = "Live Updates → Glyph Bridge",
            description = "Mirrors Android 17 progress notifications to Phone (2a) Glyph segments via broadcast bridge (quiet-hours aware).",
            category = FeatureCategory.EXTRAS,
            scope = Scopes.SYSTEM_UI,
            phase = HookPhase.PHASE_5,
            inspiration = "Phone (2a) Exclusive",
            isLiveNow = true,
        ),
        FeatureSpec(
            id = "extras_refresh_rules",
            title = "Per-App Refresh Rate & Away Time Link",
            description = "Applies per-app 60/90/120Hz Window preferredRefreshRate rules and Away Time focus throttling.",
            category = FeatureCategory.EXTRAS,
            scope = Scopes.SYSTEM_SERVER,
            phase = HookPhase.PHASE_5,
            inspiration = "Custom",
            isLiveNow = true,
        ),
    )

    fun byCategory(category: FeatureCategory): List<FeatureSpec> =
        all.filter { it.category == category }

    fun byId(id: String): FeatureSpec? = all.firstOrNull { it.id == id }
}
