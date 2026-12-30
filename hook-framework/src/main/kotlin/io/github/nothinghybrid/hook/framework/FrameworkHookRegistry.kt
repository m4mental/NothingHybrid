package io.github.nothinghybrid.hook.framework

import io.github.nothinghybrid.core.HookModule

object FrameworkHookRegistry {
    fun modules(): List<HookModule> = listOf(
        FrameworkCornerRadiusHook(),
        FrameworkRefreshRateHook(),
    )
}
