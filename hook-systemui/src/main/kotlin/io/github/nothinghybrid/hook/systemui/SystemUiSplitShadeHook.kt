package io.github.nothinghybrid.hook.systemui

import android.view.MotionEvent
import android.view.View
import io.github.libxposed.api.XposedInterface
import io.github.nothinghybrid.core.FeatureCatalog
import io.github.nothinghybrid.core.HookContext
import io.github.nothinghybrid.core.HookModule
import io.github.nothinghybrid.core.HookReport
import io.github.nothinghybrid.core.HookStatus
import io.github.nothinghybrid.core.ReflectHelper
import io.github.nothinghybrid.core.ShadeTarget
import io.github.nothinghybrid.core.SystemUiMath

/**
 * Customizes the left/right top-edge swipe split between Notifications and Quick Settings
 * on Nothing OS 5.0's split shade. Falls back cleanly if the shade controller is renamed.
 */
class SystemUiSplitShadeHook : HookModule {
    override val spec = FeatureCatalog.byId("sysui_split_shade_ratio")!!

    override fun install(context: HookContext): HookReport {
        val detected = SHADE_CANDIDATES.filter {
            ReflectHelper.findClassOrNull(it, context.classLoader) != null
        }

        val qsPanelClass = SHADE_CANDIDATES.firstNotNullOfOrNull {
            ReflectHelper.findClassOrNull(it, context.classLoader)
        }
        val shouldOpenQs = qsPanelClass?.declaredMethods?.firstOrNull { method ->
            (method.name.contains("shouldOpenSettings", ignoreCase = true) ||
                method.name.contains("isInSettings", ignoreCase = true)) &&
                method.parameterCount >= 1 &&
                method.returnType == Boolean::class.javaPrimitiveType
        }?.apply { isAccessible = true }

        if (shouldOpenQs != null) {
            context.xposed.hook(shouldOpenQs)
                .setPriority(XposedInterface.PRIORITY_DEFAULT)
                .setExceptionMode(XposedInterface.ExceptionMode.PROTECTIVE)
                .intercept { chain ->
                    val event = chain.args.firstOrNull { it is MotionEvent } as? MotionEvent
                    val view = chain.thisObject as? View
                    if (event != null && view != null && view.width > 0) {
                        val cfg = SystemUiPrefsReader.readSystemUi(context.prefs)
                        val target = SystemUiMath.resolveShadeTarget(
                            touchX = event.rawX,
                            screenWidth = view.width,
                            notifRatioPercent = cfg.splitShadeNotifRatioPercent,
                        )
                        return@intercept target == ShadeTarget.QUICK_SETTINGS
                    }
                    chain.proceed()
                }
            return HookReport(
                featureId = spec.id,
                scope = spec.scope,
                status = HookStatus.INSTALLED,
                detail = "Hooked ${qsPanelClass.simpleName}.${shouldOpenQs.name}()",
            )
        }

        val note = if (detected.isNotEmpty()) {
            "Detected: ${detected.joinToString()} — awaiting exact QS split method signature on NOS 5.0."
        } else {
            "Split shade classes not matched — pull Phone (2a) NOS 5.0 SystemUI APK for mapping."
        }
        return HookReport(spec.id, spec.scope, HookStatus.AWAITING_MAPPING, note)
    }

    companion object {
        private val SHADE_CANDIDATES = listOf(
            "com.android.systemui.shade.NotificationPanelViewController",
            "com.android.systemui.shade.QuickSettingsControllerImpl",
            "com.android.systemui.shade.SplitShadeStateControllerImpl",
            "com.android.systemui.shade.NotificationShadeWindowView",
        )
    }
}
