package io.github.nothinghybrid.hook.launcher

import io.github.nothinghybrid.core.FeatureCatalog
import io.github.nothinghybrid.core.HookContext
import io.github.nothinghybrid.core.HookModule
import io.github.nothinghybrid.core.HookReport
import io.github.nothinghybrid.core.HookStatus

private class PendingLauncherHook(featureId: String) : HookModule {
    override val spec = FeatureCatalog.byId(featureId)
        ?: error("Missing FeatureSpec for $featureId")

    override fun install(context: HookContext): HookReport = HookReport(
        featureId = spec.id,
        scope = spec.scope,
        status = HookStatus.AWAITING_MAPPING,
        detail = "Pull Phone (2a) NOS 5.0 Nothing Launcher APK with scripts/pull_nos5_apks.sh and map exact class signatures.",
    )
}

object LauncherHookRegistry {
    fun modules(): List<HookModule> = listOf(
        LauncherDiagnosticsHook(),
        PendingLauncherHook("launcher_grid_padding"),
        PendingLauncherHook("launcher_gestures"),
        PendingLauncherHook("launcher_drawer_folders"),
        PendingLauncherHook("launcher_mono_icons"),
        PendingLauncherHook("launcher_landscape"),
        PendingLauncherHook("launcher_widget_stack"),
    )
}
