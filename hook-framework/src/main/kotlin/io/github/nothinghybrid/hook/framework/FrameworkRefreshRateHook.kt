package io.github.nothinghybrid.hook.framework

import android.view.WindowManager
import io.github.libxposed.api.XposedInterface
import io.github.nothinghybrid.core.ExtrasConfig
import io.github.nothinghybrid.core.ExtrasPrefsKeys
import io.github.nothinghybrid.core.FeatureCatalog
import io.github.nothinghybrid.core.GlyphMath
import io.github.nothinghybrid.core.HookContext
import io.github.nothinghybrid.core.HookModule
import io.github.nothinghybrid.core.HookReport
import io.github.nothinghybrid.core.HookStatus
import io.github.nothinghybrid.core.ReflectHelper
import io.github.nothinghybrid.core.RefreshHz
import io.github.nothinghybrid.core.RefreshRuleCodec

/**
 * Applies per-app 60/90/120Hz preferred refresh rate overrides and Away Time focus
 * throttling inside system_server via WindowState candidate hooks.
 * Falls back cleanly to AWAITING_MAPPING if the internal WMS class signature changes on NOS 5.0.
 */
class FrameworkRefreshRateHook : HookModule {
    override val spec = FeatureCatalog.byId("extras_refresh_rules")!!

    override fun install(context: HookContext): HookReport {
        val windowStateClass = WINDOW_STATE_CANDIDATES.firstNotNullOfOrNull {
            ReflectHelper.findClassOrNull(it, context.classLoader)
        } ?: return HookReport(
            spec.id,
            spec.scope,
            HookStatus.AWAITING_MAPPING,
            "WindowState candidate not matched inside system_server.",
        )

        val method = windowStateClass.declaredMethods.firstOrNull { m ->
            m.name == "getDisplayInfo" || m.name == "computeFrame" || m.name == "updateRefreshRate"
        }?.apply { isAccessible = true }
            ?: return HookReport(
                spec.id,
                spec.scope,
                HookStatus.AWAITING_MAPPING,
                "Detected ${windowStateClass.simpleName} — awaiting Phone (2a) NOS 5.0 refresh hook signature.",
            )

        context.xposed.hook(method)
            .setPriority(XposedInterface.PRIORITY_LOWEST)
            .setExceptionMode(XposedInterface.ExceptionMode.PROTECTIVE)
            .intercept { chain ->
                val target = chain.thisObject
                val prefs = context.prefs
                if (target != null && prefs != null && prefs.getBoolean(ExtrasPrefsKeys.REFRESH_OVERRIDE_ENABLED, false)) {
                    val pkg = ReflectHelper.getFieldValueOrNull<String>(target, "mPackageName")
                        ?: ReflectHelper.getFieldValueOrNull<WindowManager.LayoutParams>(target, "mAttrs")?.packageName
                    val cfg = ExtrasConfig(
                        refreshOverrideEnabled = true,
                        awayTimeFocusActive = prefs.getBoolean(ExtrasPrefsKeys.AWAY_TIME_FOCUS_ACTIVE, false),
                        awayTimeTargetHz = prefs.getInt(ExtrasPrefsKeys.AWAY_TIME_TARGET_HZ, RefreshHz.HZ_60.hz),
                        refreshRules = RefreshRuleCodec.decode(prefs.getString(ExtrasPrefsKeys.REFRESH_RULES_JSON, null)),
                    ).clamped()
                    val hz = GlyphMath.resolveTargetRefreshHz(pkg, cfg)
                    if (hz != null) {
                        val attrs = ReflectHelper.getFieldValueOrNull<WindowManager.LayoutParams>(target, "mAttrs")
                        if (attrs != null) {
                            attrs.preferredRefreshRate = hz.toFloat()
                        }
                    }
                }
                chain.proceed()
            }

        return HookReport(
            featureId = spec.id,
            scope = spec.scope,
            status = HookStatus.INSTALLED,
            detail = "Hooked ${windowStateClass.simpleName}.${method.name}() (protective)",
        )
    }

    companion object {
        private val WINDOW_STATE_CANDIDATES = listOf(
            "com.android.server.wm.WindowState",
        )
    }
}
