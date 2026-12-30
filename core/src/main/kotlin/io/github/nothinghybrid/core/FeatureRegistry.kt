package io.github.nothinghybrid.core

import java.util.concurrent.CopyOnWriteArrayList

/**
 * Registers isolated [HookModule]s and installs only those matching the active package
 * whose master, category, and feature toggles are enabled.
 */
class FeatureRegistry(
    private val crashGuard: CrashGuard = CrashGuard(),
) {
    private val modules = CopyOnWriteArrayList<HookModule>()
    private val reports = CopyOnWriteArrayList<HookReport>()

    fun register(module: HookModule) {
        if (modules.none { it.spec.id == module.spec.id }) {
            modules.add(module)
        }
    }

    fun registerAll(items: Iterable<HookModule>) {
        items.forEach(::register)
    }

    fun registeredModules(): List<HookModule> = modules.toList()

    fun reportSnapshot(): List<HookReport> = reports.toList()

    /**
     * Installs all matching modules for [context.packageName].
     * Never throws across module boundaries so one broken hook cannot crash sibling hooks.
     */
    fun installForPackage(
        context: HookContext,
        isMasterEnabled: Boolean = resolveMasterEnabled(context),
        isCategoryEnabled: (FeatureCategory) -> Boolean = { resolveCategoryEnabled(context, it) },
        isFeatureEnabled: (FeatureSpec) -> Boolean = { resolveFeatureEnabled(context, it) },
    ): List<HookReport> {
        val matching = modules.filter { it.spec.scope == context.packageName }
        if (matching.isEmpty()) return emptyList()

        val currentReports = mutableListOf<HookReport>()

        if (!isMasterEnabled) {
            matching.forEach { module ->
                currentReports += HookReport(
                    featureId = module.spec.id,
                    scope = module.spec.scope,
                    status = HookStatus.DISABLED,
                    detail = "Master switch OFF",
                )
            }
            reports.addAll(currentReports)
            return currentReports
        }

        if (crashGuard.isScopeDisabled(context.packageName)) {
            context.logger.warn(context.packageName, "Skipped by CrashGuard; reset from Hook Health.")
            matching.forEach { module ->
                currentReports += HookReport(
                    featureId = module.spec.id,
                    scope = module.spec.scope,
                    status = HookStatus.SKIPPED_CRASH_GUARD,
                    detail = crashGuard.stateOf(context.packageName).lastReason,
                )
            }
            reports.addAll(currentReports)
            return currentReports
        }

        for (module in matching) {
            val spec = module.spec
            val enabled = isCategoryEnabled(spec.category) && isFeatureEnabled(spec)
            if (!enabled) {
                currentReports += HookReport(
                    featureId = spec.id,
                    scope = spec.scope,
                    status = HookStatus.DISABLED,
                    detail = "Toggle OFF",
                )
                continue
            }

            val report = try {
                module.install(context).also {
                    context.logger.info(spec.scope, "${spec.id} -> ${it.status} (${it.detail})")
                }
            } catch (t: Throwable) {
                context.logger.error(spec.scope, "${spec.id} threw during install", t)
                HookReport(
                    featureId = spec.id,
                    scope = spec.scope,
                    status = HookStatus.FAILED,
                    detail = "${t.javaClass.simpleName}: ${t.message}",
                )
            }
            currentReports += report
        }

        reports.addAll(currentReports)
        return currentReports
    }

    private fun resolveMasterEnabled(context: HookContext): Boolean =
        context.prefs?.getBoolean(PrefsKeys.MASTER_ENABLED, true) ?: true

    private fun resolveCategoryEnabled(context: HookContext, category: FeatureCategory): Boolean =
        context.prefs?.getBoolean(PrefsKeys.categoryKey(category), category.defaultEnabled)
            ?: category.defaultEnabled

    private fun resolveFeatureEnabled(context: HookContext, spec: FeatureSpec): Boolean =
        context.prefs?.getBoolean(PrefsKeys.featureKey(spec.id), spec.defaultEnabled)
            ?: spec.defaultEnabled
}
