package io.github.nothinghybrid.hook.launcher

import android.app.Activity
import android.content.pm.ActivityInfo
import android.os.Bundle
import io.github.libxposed.api.XposedInterface
import io.github.nothinghybrid.core.FeatureCatalog
import io.github.nothinghybrid.core.HookContext
import io.github.nothinghybrid.core.HookModule
import io.github.nothinghybrid.core.HookReport
import io.github.nothinghybrid.core.HookStatus
import io.github.nothinghybrid.core.LandscapeMode
import io.github.nothinghybrid.core.ReflectHelper

/**
 * Unlocks orientation on Nothing Launcher activities using standard Android SDK lifecycle hooks,
 * so it remains resilient across Nothing OS updates even if internal Launcher classes are obfuscated.
 */
class LauncherLandscapeHook : HookModule {
    override val spec = FeatureCatalog.byId("launcher_landscape")!!

    override fun install(context: HookContext): HookReport {
        val onCreate = ReflectHelper.findMethodOrNull(Activity::class.java, "onCreate", Bundle::class.java)
        val setOrientation = ReflectHelper.findMethodOrNull(
            Activity::class.java,
            "setRequestedOrientation",
            Int::class.javaPrimitiveType!!,
        )
        if (onCreate == null && setOrientation == null) {
            return HookReport(spec.id, spec.scope, HookStatus.FAILED, "Activity orientation methods missing")
        }

        if (onCreate != null) {
            context.xposed.hook(onCreate)
                .setPriority(XposedInterface.PRIORITY_DEFAULT)
                .setExceptionMode(XposedInterface.ExceptionMode.PROTECTIVE)
                .intercept { chain ->
                    val res = chain.proceed()
                    val activity = chain.thisObject as? Activity
                    if (activity != null && isLauncherHostActivity(activity)) {
                        val desired = resolveOrientation(LauncherPrefsReader.read(context.prefs).landscapeMode)
                        if (desired != null) {
                            activity.requestedOrientation = desired
                        }
                    }
                    res
                }
        }

        if (setOrientation != null) {
            context.xposed.hook(setOrientation)
                .setPriority(XposedInterface.PRIORITY_DEFAULT)
                .setExceptionMode(XposedInterface.ExceptionMode.PROTECTIVE)
                .intercept { chain ->
                    val activity = chain.thisObject as? Activity
                    val requested = chain.args.firstOrNull() as? Int
                    if (activity != null && isLauncherHostActivity(activity) && isPortraitLock(requested)) {
                        val desired = resolveOrientation(LauncherPrefsReader.read(context.prefs).landscapeMode)
                        if (desired != null) {
                            return@intercept chain.proceed(arrayOf(desired))
                        }
                    }
                    chain.proceed()
                }
        }

        return HookReport(
            featureId = spec.id,
            scope = spec.scope,
            status = HookStatus.INSTALLED,
            detail = "Hooked Activity.onCreate + setRequestedOrientation (protective)",
        )
    }

    private fun isLauncherHostActivity(activity: Activity): Boolean {
        val name = activity.javaClass.name.lowercase()
        return name.contains("launcher") && !name.contains("settings") && !name.contains("picker")
    }

    private fun isPortraitLock(orientation: Int?): Boolean =
        orientation == ActivityInfo.SCREEN_ORIENTATION_PORTRAIT ||
            orientation == ActivityInfo.SCREEN_ORIENTATION_USER_PORTRAIT ||
            orientation == ActivityInfo.SCREEN_ORIENTATION_NOSENSOR ||
            orientation == ActivityInfo.SCREEN_ORIENTATION_LOCKED

    private fun resolveOrientation(mode: LandscapeMode): Int? = when (mode) {
        LandscapeMode.STOCK -> null
        LandscapeMode.FULL_SENSOR -> ActivityInfo.SCREEN_ORIENTATION_FULL_SENSOR
        LandscapeMode.SENSOR -> ActivityInfo.SCREEN_ORIENTATION_SENSOR
    }
}
