package io.github.nothinghybrid.hook.launcher

import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.drawable.Drawable
import io.github.libxposed.api.XposedInterface
import io.github.nothinghybrid.core.FeatureCatalog
import io.github.nothinghybrid.core.HookContext
import io.github.nothinghybrid.core.HookModule
import io.github.nothinghybrid.core.HookReport
import io.github.nothinghybrid.core.HookStatus
import io.github.nothinghybrid.core.MonoMatrixMath
import io.github.nothinghybrid.core.ReflectHelper

/**
 * Applies a configurable monochrome + contrast [ColorMatrixColorFilter] to icons inside
 * Nothing Launcher via AOSP Launcher3 icon drawable / BubbleTextView candidates.
 */
class LauncherMonoIconHook : HookModule {
    override val spec = FeatureCatalog.byId("launcher_mono_icons")!!

    override fun install(context: HookContext): HookReport {
        val btvClass = BTV_CANDIDATES.firstNotNullOfOrNull {
            ReflectHelper.findClassOrNull(it, context.classLoader)
        } ?: return HookReport(
            spec.id,
            spec.scope,
            HookStatus.AWAITING_MAPPING,
            "BubbleTextView candidate not found — map NOS 5.0 Launcher APK.",
        )

        val setIcon = btvClass.declaredMethods.firstOrNull { method ->
            method.name == "setIcon" &&
                method.parameterCount == 1 &&
                Drawable::class.java.isAssignableFrom(method.parameterTypes[0])
        }?.apply { isAccessible = true }
            ?: return HookReport(
                spec.id,
                spec.scope,
                HookStatus.AWAITING_MAPPING,
                "BubbleTextView.setIcon(Drawable) signature changed on NOS 5.0.",
            )

        context.xposed.hook(setIcon)
            .setPriority(XposedInterface.PRIORITY_DEFAULT)
            .setExceptionMode(XposedInterface.ExceptionMode.PROTECTIVE)
            .intercept { chain ->
                val cfg = LauncherPrefsReader.read(context.prefs)
                val drawable = chain.args.firstOrNull() as? Drawable
                if (cfg.monoForceAllIcons && drawable != null) {
                    val matrix = ColorMatrix(
                        MonoMatrixMath.build(
                            saturation = cfg.monoSaturationPercent / 100f,
                            contrast = cfg.monoContrastPercent / 100f,
                        ),
                    )
                    drawable.colorFilter = ColorMatrixColorFilter(matrix)
                }
                chain.proceed()
            }

        return HookReport(
            featureId = spec.id,
            scope = spec.scope,
            status = HookStatus.INSTALLED,
            detail = "Hooked ${btvClass.simpleName}.setIcon(Drawable) (protective)",
        )
    }

    companion object {
        private val BTV_CANDIDATES = listOf(
            "com.android.launcher3.BubbleTextView",
            "com.nothing.launcher.BubbleTextView",
        )
    }
}
