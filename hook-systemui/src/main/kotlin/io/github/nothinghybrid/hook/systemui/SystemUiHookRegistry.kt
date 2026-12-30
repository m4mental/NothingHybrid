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

object SystemUiHookRegistry {
    fun modules(): List<HookModule> = listOf(
        SystemUiDiagnosticsHook(),
        SystemUiRecentsExtrasHook(),
        SystemUiBlurAndLucentHook(),
        SystemUiSplitShadeHook(),
        SystemUiStatusBarIconsHook(),
        SystemUiHybridClockHook(),
        SystemUiMonoNotifIconsHook(),
        SystemUiLiveGlyphBridgeHook(),
    )
}
