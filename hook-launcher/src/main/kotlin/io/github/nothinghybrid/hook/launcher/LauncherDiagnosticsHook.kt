package io.github.nothinghybrid.hook.launcher

import android.app.Application
import io.github.libxposed.api.XposedInterface
import io.github.nothinghybrid.core.FeatureCatalog
import io.github.nothinghybrid.core.HookContext
import io.github.nothinghybrid.core.HookModule
import io.github.nothinghybrid.core.HookReport
import io.github.nothinghybrid.core.HookStatus
import io.github.nothinghybrid.core.ReflectHelper

/**
 * Safe Phase 1 probe verifying that NothingHybrid is loaded inside Nothing Launcher
 * using the modern libxposed API 101/102 interceptor-chain hook model.
 */
class LauncherDiagnosticsHook : HookModule {
    override val spec = FeatureCatalog.byId("launcher_diagnostics")!!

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
                    val version = runCatching {
                        val pi = app.packageManager.getPackageInfo(app.packageName, 0)
                        "${pi.versionName} (${pi.longVersionCode})"
                    }.getOrDefault("unknown")
                    context.logger.info(
                        spec.scope,
                        "Attached to ${app.packageName} $version | API=${context.xposed.apiVersion}",
                    )
                }
                result
            }

        return HookReport(
            featureId = spec.id,
            scope = spec.scope,
            status = HookStatus.INSTALLED,
            detail = "Hooked Application.onCreate() (protective)",
        )
    }
}
