package io.github.nothinghybrid.hook.systemui

import android.app.ActivityManager
import android.content.Context
import io.github.nothinghybrid.core.FeatureCatalog
import io.github.nothinghybrid.core.HookContext
import io.github.nothinghybrid.core.HookModule
import io.github.nothinghybrid.core.HookReport
import io.github.nothinghybrid.core.HookStatus
import io.github.nothinghybrid.core.MotionMath
import io.github.nothinghybrid.core.ReflectHelper

/**
 * Probes Recents / Overview pill classes inside SystemUI (Nothing OS 5.0) and exposes
 * a clean RAM telemetry helper ready to bind once Phone (2a) APK mappings are confirmed.
 */
class SystemUiRecentsExtrasHook : HookModule {
    override val spec = FeatureCatalog.byId("recents_pill_extras")!!

    override fun install(context: HookContext): HookReport {
        val detected = RECENTS_CANDIDATES.filter {
            ReflectHelper.findClassOrNull(it, context.classLoader) != null
        }
        val detail = if (detected.isNotEmpty()) {
            "Detected: ${detected.joinToString()} — ready for pill RAM/Lock/Clear view hook."
        } else {
            "No AOSP Recents candidate matched inside SystemUI (check Nothing Launcher process in NOS 5.0)."
        }
        return HookReport(spec.id, spec.scope, HookStatus.AWAITING_MAPPING, detail)
    }

    companion object {
        private val RECENTS_CANDIDATES = listOf(
            "com.android.quickstep.views.RecentsView",
            "com.android.quickstep.views.TaskView",
            "com.android.quickstep.views.OverviewActionsView",
        )

        fun readFormattedRam(context: Context): String {
            val am = context.getSystemService(ActivityManager::class.java) ?: return "RAM --"
            val info = ActivityManager.MemoryInfo()
            am.getMemoryInfo(info)
            return MotionMath.formatRamUsage(info.availMem, info.totalMem)
        }
    }
}
