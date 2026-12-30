package io.github.nothinghybrid.hook.systemui

import io.github.libxposed.api.XposedInterface
import io.github.nothinghybrid.core.FeatureCatalog
import io.github.nothinghybrid.core.HookContext
import io.github.nothinghybrid.core.HookModule
import io.github.nothinghybrid.core.HookReport
import io.github.nothinghybrid.core.HookStatus
import io.github.nothinghybrid.core.ReflectHelper
import io.github.nothinghybrid.core.SystemUiMath

/**
 * Hides user-selected status bar icon slots by hooking AOSP/Nothing
 * StatusBarIconControllerImpl.setIconVisibility(String, boolean).
 */
class SystemUiStatusBarIconsHook : HookModule {
    override val spec = FeatureCatalog.byId("sysui_statusbar_icons")!!

    override fun install(context: HookContext): HookReport {
        val controllerClass = CONTROLLER_CANDIDATES.firstNotNullOfOrNull {
            ReflectHelper.findClassOrNull(it, context.classLoader)
        } ?: return HookReport(
            spec.id,
            spec.scope,
            HookStatus.AWAITING_MAPPING,
            "StatusBarIconControllerImpl candidate not found on NOS 5.0.",
        )

        val setIconVis = ReflectHelper.findMethodOrNull(
            controllerClass,
            "setIconVisibility",
            String::class.java,
            Boolean::class.javaPrimitiveType!!,
        ) ?: return HookReport(
            spec.id,
            spec.scope,
            HookStatus.AWAITING_MAPPING,
            "${controllerClass.simpleName}.setIconVisibility(String, boolean) signature changed.",
        )

        context.xposed.hook(setIconVis)
            .setPriority(XposedInterface.PRIORITY_DEFAULT)
            .setExceptionMode(XposedInterface.ExceptionMode.PROTECTIVE)
            .intercept { chain ->
                val slot = chain.args.getOrNull(0) as? String
                val cfg = SystemUiPrefsReader.readSystemUi(context.prefs)
                if (SystemUiMath.shouldHideSlot(slot, cfg.hiddenIconSlots)) {
                    chain.proceed(arrayOf(slot, false))
                } else {
                    chain.proceed()
                }
            }

        return HookReport(
            featureId = spec.id,
            scope = spec.scope,
            status = HookStatus.INSTALLED,
            detail = "Hooked ${controllerClass.simpleName}.setIconVisibility (protective)",
        )
    }

    companion object {
        private val CONTROLLER_CANDIDATES = listOf(
            "com.android.systemui.statusbar.phone.ui.StatusBarIconControllerImpl",
            "com.android.systemui.statusbar.phone.StatusBarIconControllerImpl",
        )
    }
}
