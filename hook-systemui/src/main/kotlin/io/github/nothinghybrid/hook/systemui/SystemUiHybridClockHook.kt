package io.github.nothinghybrid.hook.systemui

import android.graphics.Typeface
import android.widget.TextView
import io.github.libxposed.api.XposedInterface
import io.github.nothinghybrid.core.ClockStyle
import io.github.nothinghybrid.core.FeatureCatalog
import io.github.nothinghybrid.core.HookContext
import io.github.nothinghybrid.core.HookModule
import io.github.nothinghybrid.core.HookReport
import io.github.nothinghybrid.core.HookStatus
import io.github.nothinghybrid.core.ReflectHelper
import io.github.nothinghybrid.core.SystemUiMath
import java.io.File
import java.util.Calendar

/**
 * Restores Ndot / dot-matrix typography on SystemUI's status bar Clock while keeping
 * Geist elsewhere, with an optional seconds suffix.
 */
class SystemUiHybridClockHook : HookModule {
    override val spec = FeatureCatalog.byId("sysui_ndot_hybrid_clock")!!

    private val ndotTypeface: Typeface? by lazy {
        NDOT_FONT_PATHS.firstNotNullOfOrNull { path ->
            val file = File(path)
            if (file.exists() && file.canRead()) {
                runCatching { Typeface.createFromFile(file) }.getOrNull()
            } else {
                null
            }
        }
    }

    override fun install(context: HookContext): HookReport {
        val clockClass = ReflectHelper.findClassOrNull(
            "com.android.systemui.statusbar.policy.Clock",
            context.classLoader,
        ) ?: return HookReport(
            spec.id,
            spec.scope,
            HookStatus.AWAITING_MAPPING,
            "SystemUI Clock class not matched on NOS 5.0.",
        )

        val updateClock = ReflectHelper.findMethodOrNull(clockClass, "updateClock")
            ?: ReflectHelper.findMethodOrNull(clockClass, "getSmallTime")
            ?: return HookReport(
                spec.id,
                spec.scope,
                HookStatus.AWAITING_MAPPING,
                "Clock.updateClock/getSmallTime signature changed on NOS 5.0.",
            )

        context.xposed.hook(updateClock)
            .setPriority(XposedInterface.PRIORITY_DEFAULT)
            .setExceptionMode(XposedInterface.ExceptionMode.PROTECTIVE)
            .intercept { chain ->
                val result = chain.proceed()
                val tv = chain.thisObject as? TextView ?: return@intercept result
                val cfg = SystemUiPrefsReader.readSystemUi(context.prefs)
                if (!cfg.hybridClockEnabled) return@intercept result

                when (cfg.clockStyle) {
                    ClockStyle.GEIST -> Unit
                    ClockStyle.NDOT_HYBRID -> tv.typeface = ndotTypeface ?: Typeface.MONOSPACE
                    ClockStyle.MONO -> tv.typeface = Typeface.MONOSPACE
                }

                if (cfg.clockShowSeconds) {
                    val seconds = Calendar.getInstance().get(Calendar.SECOND)
                    val updated = SystemUiMath.formatClockSuffix(tv.text, true, seconds)
                    if (updated != tv.text.toString()) {
                        tv.text = updated
                    }
                }
                result
            }

        val fontNote = if (ndotTypeface != null) "Ndot font loaded" else "Monospace fallback"
        return HookReport(
            featureId = spec.id,
            scope = spec.scope,
            status = HookStatus.INSTALLED,
            detail = "Hooked Clock.${updateClock.name}() ($fontNote)",
        )
    }

    companion object {
        private val NDOT_FONT_PATHS = listOf(
            "/system/fonts/Ndot55-Regular.otf",
            "/system/fonts/Ndot57-Regular.otf",
            "/product/fonts/Ndot55-Regular.otf",
            "/system_ext/fonts/Ndot55-Regular.otf",
        )
    }
}
