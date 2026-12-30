package io.github.nothinghybrid.hook.settings

import io.github.nothinghybrid.core.FeatureCatalog
import io.github.nothinghybrid.core.HookContext
import io.github.nothinghybrid.core.HookModule
import io.github.nothinghybrid.core.HookReport
import io.github.nothinghybrid.core.HookStatus

private class PendingSettingsHook(featureId: String) : HookModule {
    override val spec = FeatureCatalog.byId(featureId)
        ?: error("Missing FeatureSpec for $featureId")

    override fun install(context: HookContext): HookReport = HookReport(
        featureId = spec.id,
        scope = spec.scope,
        status = HookStatus.AWAITING_MAPPING,
        detail = "Requires Phone (2a) NOS 5.0 Settings APK inspection before injecting shortcut card.",
    )
}

object SettingsHookRegistry {
    fun modules(): List<HookModule> = listOf(
        PendingSettingsHook("settings_shortcut_entry"),
    )
}
