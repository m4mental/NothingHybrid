package io.github.nothinghybrid.hook.launcher

import io.github.nothinghybrid.core.FeatureCatalog
import io.github.nothinghybrid.core.HookContext
import io.github.nothinghybrid.core.HookModule
import io.github.nothinghybrid.core.HookReport
import io.github.nothinghybrid.core.HookStatus
import io.github.nothinghybrid.core.ReflectHelper

private class PendingLauncherHook(
    featureId: String,
    private val probeClasses: List<String>,
) : HookModule {
    override val spec = FeatureCatalog.byId(featureId)
        ?: error("Missing FeatureSpec for $featureId")

    override fun install(context: HookContext): HookReport {
        val found = probeClasses.filter { ReflectHelper.findClassOrNull(it, context.classLoader) != null }
        val detail = if (found.isNotEmpty()) {
            "Detected candidates: ${found.joinToString()} — awaiting Phone (2a) NOS 5.0 method mapping."
        } else {
            "Pull Phone (2a) NOS 5.0 Nothing Launcher APK with scripts/pull_nos5_apks.sh and map exact class signatures."
        }
        return HookReport(
            featureId = spec.id,
            scope = spec.scope,
            status = HookStatus.AWAITING_MAPPING,
            detail = detail,
        )
    }
}

object LauncherHookRegistry {
    fun modules(): List<HookModule> = listOf(
        LauncherDiagnosticsHook(),
        LauncherGridAndLabelHook(),
        LauncherGestureHook(),
        PendingLauncherHook(
            "launcher_drawer_folders",
            listOf(
                "com.android.launcher3.allapps.AllAppsContainerView",
                "com.android.launcher3.allapps.ActivityAllAppsContainerView",
            ),
        ),
        LauncherMonoIconHook(),
        LauncherLandscapeHook(),
        PendingLauncherHook(
            "launcher_widget_stack",
            listOf(
                "com.android.launcher3.widget.LauncherAppWidgetHostView",
                "com.android.launcher3.AppWidgetResizeFrame",
            ),
        ),
    )
}
