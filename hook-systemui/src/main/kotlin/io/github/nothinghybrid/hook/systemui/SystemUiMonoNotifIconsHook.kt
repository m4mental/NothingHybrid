package io.github.nothinghybrid.hook.systemui

import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.drawable.Drawable
import android.widget.ImageView
import io.github.libxposed.api.XposedInterface
import io.github.nothinghybrid.core.FeatureCatalog
import io.github.nothinghybrid.core.HookContext
import io.github.nothinghybrid.core.HookModule
import io.github.nothinghybrid.core.HookReport
import io.github.nothinghybrid.core.HookStatus
import io.github.nothinghybrid.core.MonoMatrixMath
import io.github.nothinghybrid.core.ReflectHelper

/**
 * Tints colored notification app icons inside SystemUI using a monochrome/contrast
 * ColorMatrixColorFilter so they blend with the Nothing OS monochrome icon theme.
 */
class SystemUiMonoNotifIconsHook : HookModule {
    override val spec = FeatureCatalog.byId("sysui_mono_notif_icons")!!

    override fun install(context: HookContext): HookReport {
        val statusIconView = ReflectHelper.findClassOrNull(
            "com.android.systemui.statusbar.StatusBarIconView",
            context.classLoader,
        ) ?: return HookReport(
            spec.id,
            spec.scope,
            HookStatus.AWAITING_MAPPING,
            "StatusBarIconView not matched on NOS 5.0.",
        )

        val setImageDrawable = ReflectHelper.findMethodOrNull(
            ImageView::class.java,
            "setImageDrawable",
            Drawable::class.java,
        ) ?: return HookReport(
            spec.id,
            spec.scope,
            HookStatus.FAILED,
            "ImageView.setImageDrawable missing",
        )

        context.xposed.hook(setImageDrawable)
            .setPriority(XposedInterface.PRIORITY_LOWEST)
            .setExceptionMode(XposedInterface.ExceptionMode.PROTECTIVE)
            .intercept { chain ->
                val target = chain.thisObject
                if (target != null && statusIconView.isInstance(target)) {
                    val cfg = SystemUiPrefsReader.readSystemUi(context.prefs)
                    val drawable = chain.args.firstOrNull() as? Drawable
                    if (cfg.monoNotifIconsEnabled && drawable != null) {
                        val matrix = ColorMatrix(
                            MonoMatrixMath.build(
                                saturation = 0f,
                                contrast = cfg.monoNotifContrastPercent / 100f,
                            ),
                        )
                        drawable.mutate().colorFilter = ColorMatrixColorFilter(matrix)
                    }
                }
                chain.proceed()
            }

        return HookReport(
            featureId = spec.id,
            scope = spec.scope,
            status = HookStatus.INSTALLED,
            detail = "Hooked ImageView.setImageDrawable filtered to StatusBarIconView (protective)",
        )
    }
}
