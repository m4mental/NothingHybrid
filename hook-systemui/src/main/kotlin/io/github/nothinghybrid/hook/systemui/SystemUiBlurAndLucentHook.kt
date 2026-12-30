package io.github.nothinghybrid.hook.systemui

import android.os.Build
import android.view.Window
import android.view.WindowManager
import io.github.libxposed.api.XposedInterface
import io.github.nothinghybrid.core.FeatureCatalog
import io.github.nothinghybrid.core.HookContext
import io.github.nothinghybrid.core.HookModule
import io.github.nothinghybrid.core.HookReport
import io.github.nothinghybrid.core.HookStatus
import io.github.nothinghybrid.core.MotionMath
import io.github.nothinghybrid.core.ReflectHelper

/**
 * Tunes real cross-window blur strength inside SystemUI using public Android Window /
 * WindowManager.LayoutParams APIs, guarded by an optional Dimensity 7200 Pro thermal-safe cap.
 */
class SystemUiBlurAndLucentHook : HookModule {
    override val spec = FeatureCatalog.byId("ui_real_blur")!!

    override fun install(context: HookContext): HookReport {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
            return HookReport(spec.id, spec.scope, HookStatus.DISABLED, "Background blur requires Android 12+")
        }

        val notes = mutableListOf<String>()
        var installed = 0

        val setBgBlur = ReflectHelper.findMethodOrNull(
            Window::class.java,
            "setBackgroundBlurRadius",
            Int::class.javaPrimitiveType!!,
        )
        if (setBgBlur != null) {
            context.xposed.hook(setBgBlur)
                .setPriority(XposedInterface.PRIORITY_DEFAULT)
                .setExceptionMode(XposedInterface.ExceptionMode.PROTECTIVE)
                .intercept { chain ->
                    val cfg = SystemUiPrefsReader.readMotion(context.prefs)
                    if (!cfg.blurOverrideEnabled) return@intercept chain.proceed()
                    val tuned = MotionMath.effectiveBlurRadius(cfg.blurRadiusPx, cfg.thermalSafeBlur)
                    chain.proceed(arrayOf(tuned))
                }
            installed++
            notes += "Window.setBackgroundBlurRadius"
        }

        val setBlurBehind = ReflectHelper.findMethodOrNull(
            WindowManager.LayoutParams::class.java,
            "setBlurBehindRadius",
            Int::class.javaPrimitiveType!!,
        )
        if (setBlurBehind != null) {
            context.xposed.hook(setBlurBehind)
                .setPriority(XposedInterface.PRIORITY_DEFAULT)
                .setExceptionMode(XposedInterface.ExceptionMode.PROTECTIVE)
                .intercept { chain ->
                    val cfg = SystemUiPrefsReader.readMotion(context.prefs)
                    if (!cfg.blurOverrideEnabled) return@intercept chain.proceed()
                    val tuned = MotionMath.effectiveBlurRadius(cfg.blurRadiusPx, cfg.thermalSafeBlur)
                    chain.proceed(arrayOf(tuned))
                }
            installed++
            notes += "LayoutParams.setBlurBehindRadius"
        }

        // Probe SystemUI BlurUtils class to aid Phase 3.5 fine-tuning on Phone (2a) NOS 5.0.
        if (ReflectHelper.findClassOrNull("com.android.systemui.statusbar.BlurUtils", context.classLoader) != null) {
            notes += "BlurUtils detected"
        }

        return if (installed > 0) {
            HookReport(spec.id, spec.scope, HookStatus.INSTALLED, notes.joinToString(" | "))
        } else {
            HookReport(spec.id, spec.scope, HookStatus.FAILED, "No blur API methods found")
        }
    }
}
