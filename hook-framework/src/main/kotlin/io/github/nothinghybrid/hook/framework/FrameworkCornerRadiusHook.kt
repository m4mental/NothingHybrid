package io.github.nothinghybrid.hook.framework

import android.content.res.Resources
import io.github.libxposed.api.XposedInterface
import io.github.nothinghybrid.core.FeatureCatalog
import io.github.nothinghybrid.core.HookContext
import io.github.nothinghybrid.core.HookModule
import io.github.nothinghybrid.core.HookReport
import io.github.nothinghybrid.core.HookStatus
import io.github.nothinghybrid.core.MotionConfig
import io.github.nothinghybrid.core.MotionMath
import io.github.nothinghybrid.core.MotionPrefsKeys
import io.github.nothinghybrid.core.ReflectHelper
import java.util.concurrent.ConcurrentHashMap

/**
 * Overrides Android's rounded_corner_radius* system resources inside system_server
 * to align app open/close animations with Nothing Phone (2a)'s physical bezel curves.
 * Uses resource-name caching so unrelated dimension lookups incur minimal overhead.
 */
class FrameworkCornerRadiusHook : HookModule {
    override val spec = FeatureCatalog.byId("motion_corner_radius")!!

    private val idMatchCache = ConcurrentHashMap<Int, Boolean>()

    override fun install(context: HookContext): HookReport {
        val getDimenPx = ReflectHelper.findMethodOrNull(
            Resources::class.java,
            "getDimensionPixelSize",
            Int::class.javaPrimitiveType!!,
        ) ?: return HookReport(spec.id, spec.scope, HookStatus.FAILED, "Resources.getDimensionPixelSize missing")

        context.xposed.hook(getDimenPx)
            .setPriority(XposedInterface.PRIORITY_LOWEST)
            .setExceptionMode(XposedInterface.ExceptionMode.PROTECTIVE)
            .intercept { chain ->
                val res = chain.thisObject as? Resources
                val resId = chain.args.firstOrNull() as? Int
                val prefs = context.prefs
                if (res == null || resId == null || prefs == null) {
                    return@intercept chain.proceed()
                }
                if (!prefs.getBoolean(MotionPrefsKeys.CORNER_RADIUS_OVERRIDE_ENABLED, false)) {
                    return@intercept chain.proceed()
                }
                if (!isCornerRadiusResource(res, resId)) {
                    return@intercept chain.proceed()
                }
                val dp = prefs.getInt(MotionPrefsKeys.CORNER_RADIUS_DP, MotionConfig.DEFAULT_PHONE2A_CORNER_DP)
                    .coerceIn(MotionConfig.MIN_CORNER_DP, MotionConfig.MAX_CORNER_DP)
                MotionMath.dpToPx(dp, res.displayMetrics.density)
            }

        return HookReport(
            featureId = spec.id,
            scope = spec.scope,
            status = HookStatus.INSTALLED,
            detail = "Hooked Resources.getDimensionPixelSize for rounded_corner_radius* (protective)",
        )
    }

    private fun isCornerRadiusResource(res: Resources, resId: Int): Boolean {
        if (resId == 0) return false
        return idMatchCache.getOrPut(resId) {
            runCatching {
                val pkg = res.getResourcePackageName(resId)
                if (pkg != "android") return@runCatching false
                val name = res.getResourceEntryName(resId)
                name in TARGET_RESOURCE_NAMES
            }.getOrDefault(false)
        }
    }

    companion object {
        private val TARGET_RESOURCE_NAMES = setOf(
            "rounded_corner_radius",
            "rounded_corner_radius_top",
            "rounded_corner_radius_bottom",
        )
    }
}
