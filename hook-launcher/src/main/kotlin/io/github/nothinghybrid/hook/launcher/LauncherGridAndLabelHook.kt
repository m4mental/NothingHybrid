package io.github.nothinghybrid.hook.launcher

import android.content.Context
import android.util.AttributeSet
import io.github.libxposed.api.XposedInterface
import io.github.nothinghybrid.core.FeatureCatalog
import io.github.nothinghybrid.core.HookContext
import io.github.nothinghybrid.core.HookModule
import io.github.nothinghybrid.core.HookReport
import io.github.nothinghybrid.core.HookStatus
import io.github.nothinghybrid.core.ReflectHelper

/**
 * Resolves AOSP Launcher3 [InvariantDeviceProfile] and [BubbleTextView] candidates
 * inside Nothing Launcher. Degrades cleanly to [HookStatus.AWAITING_MAPPING] if
 * Nothing OS 5.0 renames/obfuscates the target classes on Phone (2a).
 */
class LauncherGridAndLabelHook : HookModule {
    override val spec = FeatureCatalog.byId("launcher_grid_padding")!!

    override fun install(context: HookContext): HookReport {
        val notes = mutableListOf<String>()
        var installedCount = 0

        // 1. Grid / icon size override via InvariantDeviceProfile candidate
        val idpClass = IDP_CANDIDATES.firstNotNullOfOrNull {
            ReflectHelper.findClassOrNull(it, context.classLoader)
        }
        if (idpClass != null) {
            val initGrid = idpClass.declaredMethods.firstOrNull { method ->
                method.name == "initGrid" && method.parameterCount >= 2
            }?.apply { isAccessible = true }
            if (initGrid != null) {
                context.xposed.hook(initGrid)
                    .setPriority(XposedInterface.PRIORITY_DEFAULT)
                    .setExceptionMode(XposedInterface.ExceptionMode.PROTECTIVE)
                    .intercept { chain ->
                        val result = chain.proceed()
                        val cfg = LauncherPrefsReader.read(context.prefs)
                        if (cfg.gridOverrideEnabled) {
                            applyGridFields(chain.thisObject, cfg.gridRows, cfg.gridCols, cfg.iconScalePercent)
                        }
                        result
                    }
                installedCount++
                notes += "IDP.initGrid"
            } else {
                notes += "IDP found (${idpClass.simpleName}) but initGrid signature changed"
            }
        } else {
            notes += "IDP class not matched"
        }

        // 2. Home / drawer label visibility via BubbleTextView candidate
        val btvClass = BTV_CANDIDATES.firstNotNullOfOrNull {
            ReflectHelper.findClassOrNull(it, context.classLoader)
        }
        if (btvClass != null) {
            val setTextVis = ReflectHelper.findMethodOrNull(
                btvClass,
                "setTextVisibility",
                Boolean::class.javaPrimitiveType!!,
            )
            if (setTextVis != null) {
                context.xposed.hook(setTextVis)
                    .setPriority(XposedInterface.PRIORITY_DEFAULT)
                    .setExceptionMode(XposedInterface.ExceptionMode.PROTECTIVE)
                    .intercept { chain ->
                        val cfg = LauncherPrefsReader.read(context.prefs)
                        val display = ReflectHelper.getFieldValueOrNull<Int>(chain.thisObject, "mDisplay")
                        val hide = when (display) {
                            DISPLAY_WORKSPACE, DISPLAY_HOTSEAT -> cfg.hideHomeLabels
                            DISPLAY_ALL_APPS -> cfg.hideDrawerLabels
                            else -> false
                        }
                        if (hide) {
                            chain.proceed(arrayOf(false))
                        } else {
                            chain.proceed()
                        }
                    }
                installedCount++
                notes += "BubbleTextView.setTextVisibility"
            } else {
                // Keep probe useful for Phone (2a) constructor confirmation
                val ctor = ReflectHelper.findConstructorOrNull(
                    btvClass,
                    Context::class.java,
                    AttributeSet::class.java,
                )
                notes += if (ctor != null) "BTV found without setTextVisibility" else "BTV signature changed"
            }
        } else {
            notes += "BubbleTextView class not matched"
        }

        val status = if (installedCount > 0) HookStatus.INSTALLED else HookStatus.AWAITING_MAPPING
        return HookReport(spec.id, spec.scope, status, notes.joinToString(" | "))
    }

    private fun applyGridFields(idp: Any?, rows: Int, cols: Int, iconScalePercent: Int) {
        if (idp == null) return
        val clazz = idp.javaClass
        ReflectHelper.findFieldOrNull(clazz, "numRows")?.setInt(idp, rows)
        ReflectHelper.findFieldOrNull(clazz, "numColumns")?.setInt(idp, cols)
        if (iconScalePercent != 100) {
            val factor = iconScalePercent / 100f
            ReflectHelper.findFieldOrNull(clazz, "iconSize")?.let { field ->
                val current = runCatching { field.getFloat(idp) }.getOrNull()
                if (current != null && current > 0f) {
                    field.setFloat(idp, current * factor)
                }
            }
        }
    }

    companion object {
        private const val DISPLAY_WORKSPACE = 0
        private const val DISPLAY_ALL_APPS = 1
        private const val DISPLAY_HOTSEAT = 2

        private val IDP_CANDIDATES = listOf(
            "com.android.launcher3.InvariantDeviceProfile",
            "com.nothing.launcher.InvariantDeviceProfile",
        )

        private val BTV_CANDIDATES = listOf(
            "com.android.launcher3.BubbleTextView",
            "com.nothing.launcher.BubbleTextView",
        )
    }
}
