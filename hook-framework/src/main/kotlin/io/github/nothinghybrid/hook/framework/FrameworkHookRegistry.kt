package io.github.nothinghybrid.hook.framework

import io.github.nothinghybrid.core.FeatureCatalog
import io.github.nothinghybrid.core.HookContext
import io.github.nothinghybrid.core.HookModule
import io.github.nothinghybrid.core.HookReport
import io.github.nothinghybrid.core.HookStatus

private class PendingFrameworkHook(featureId: String) : HookModule {
    override val spec = FeatureCatalog.byId(featureId)
        ?: error("Missing FeatureSpec for $featureId")

    override fun install(context: HookContext): HookReport = HookReport(
        featureId = spec.id,
        scope = spec.scope,
        status = HookStatus.AWAITING_MAPPING,
        detail = "system_server hook kept inactive until Phase 3/5 mapping is verified on Phone (2a).",
    )
}

object FrameworkHookRegistry {
    fun modules(): List<HookModule> = listOf(
        PendingFrameworkHook("motion_corner_radius"),
        PendingFrameworkHook("extras_refresh_rules"),
    )
}
