package io.github.nothinghybrid.hook.systemui

import android.app.Application
import io.github.libxposed.api.XposedInterface
import io.github.nothinghybrid.core.FeatureCatalog
import io.github.nothinghybrid.core.HookContext
import io.github.nothinghybrid.core.HookModule
import io.github.nothinghybrid.core.HookReport
import io.github.nothinghybrid.core.HookStatus
import io.github.nothinghybrid.core.ReflectHelper

class SystemUiDiagnosticsHook : HookModule {
    override val spec = FeatureCatalog.byId("systemui_diagnostics")!!

    override fun install(context: HookContext): HookReport {
        val onCreate = ReflectHelper.findMethodOrNull(Application::class.java, "onCreate")
            ?: return HookReport(spec.id, spec.scope, HookStatus.FAILED, "Application.onCreate not found")

        context.xposed.hook(onCreate)
            .setPriority(XposedInterface.PRIORITY_LOWEST)
            .setExceptionMode(XposedInterface.ExceptionMode.PROTECTIVE)
            .intercept { chain ->
                val result = chain.proceed()
                val app = chain.thisObject as? Application
                if (app != null && app.packageName == context.packageName) {
                    context.logger.info(
                        spec.scope,
                        "Attached to SystemUI process=${context.processName} | API=${context.xposed.apiVersion}",
                    )
                }
                result
            }

        return HookReport(
            featureId = spec.id,
            scope = spec.scope,
            status = HookStatus.INSTALLED,
            detail = "Hooked SystemUI Application.onCreate() (protective)",
        )
    }
}

private class PendingSystemUiHook(featureId: String) : HookModule {
    override val spec = FeatureCatalog.byId(featureId)
        ?: error("Missing FeatureSpec for $featureId")

    override fun install(context: HookContext): HookReport = HookReport(
        featureId = spec.id,
        scope = spec.scope,
        status = HookStatus.AWAITING_MAPPING,
        detail = "Requires Phone (2a) NOS 5.0 SystemUI APK inspection before hooking.",
    )
}

object SystemUiHookRegistry {
    fun modules(): List<HookModule> = listOf(
        SystemUiDiagnosticsHook(),
        PendingSystemUiHook("recents_pill_extras"),
        PendingSystemUiHook("ui_real_blur"),
        PendingSystemUiHook("sysui_split_shade_ratio"),
        PendingSystemUiHook("sysui_statusbar_icons"),
        PendingSystemUiHook("sysui_ndot_hybrid_clock"),
        PendingSystemUiHook("sysui_mono_notif_icons"),
        PendingSystemUiHook("extras_live_glyph_bridge"),
    )
}
