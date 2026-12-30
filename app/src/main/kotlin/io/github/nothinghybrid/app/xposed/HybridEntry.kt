package io.github.nothinghybrid.app.xposed

import android.content.SharedPreferences
import io.github.libxposed.api.XposedModule
import io.github.libxposed.api.XposedModuleInterface
import io.github.nothinghybrid.core.CrashGuard
import io.github.nothinghybrid.core.FeatureRegistry
import io.github.nothinghybrid.core.HookContext
import io.github.nothinghybrid.core.HookLogger
import io.github.nothinghybrid.core.PrefsKeys
import io.github.nothinghybrid.core.Scopes
import io.github.nothinghybrid.hook.framework.FrameworkHookRegistry
import io.github.nothinghybrid.hook.launcher.LauncherHookRegistry
import io.github.nothinghybrid.hook.settings.SettingsHookRegistry
import io.github.nothinghybrid.hook.systemui.SystemUiHookRegistry
import java.util.concurrent.ConcurrentHashMap

/**
 * Single modern libxposed API 101/102 entry point for NothingHybrid.
 * Registered in META-INF/xposed/java_init.list.
 */
class HybridEntry : XposedModule() {

    private val logger = HookLogger(tag = "NothingHybrid")
    private val crashGuard = CrashGuard()
    private val registry = FeatureRegistry(crashGuard).apply {
        registerAll(LauncherHookRegistry.modules())
        registerAll(SystemUiHookRegistry.modules())
        registerAll(FrameworkHookRegistry.modules())
        registerAll(SettingsHookRegistry.modules())
    }

    // Prevents double-installing hooks if a framework (e.g. Vector) fires callbacks twice.
    private val installedPackages = ConcurrentHashMap.newKeySet<String>()
    @Volatile
    private var activeProcessName: String = "unknown"

    override fun onModuleLoaded(param: XposedModuleInterface.ModuleLoadedParam) {
        activeProcessName = param.processName
        logger.info(
            "init",
            "Loaded in process=${param.processName} | framework=$frameworkName $frameworkVersion | api=$apiVersion",
        )
    }

    override fun onPackageReady(param: XposedModuleInterface.PackageReadyParam) {
        val pkg = param.packageName
        if (pkg !in Scopes.ALL || pkg == Scopes.SYSTEM_SERVER) return
        if (!installedPackages.add("$activeProcessName::$pkg")) {
            logger.info(pkg, "Skipping duplicate onPackageReady in $activeProcessName")
            return
        }

        val prefs = safeRemotePrefs()
        val context = HookContext(
            xposed = this,
            packageName = pkg,
            processName = activeProcessName,
            classLoader = param.classLoader,
            prefs = prefs,
            logger = logger,
        )
        registry.installForPackage(context)
    }

    override fun onSystemServerStarting(param: XposedModuleInterface.SystemServerStartingParam) {
        if (!installedPackages.add("system_server::${Scopes.SYSTEM_SERVER}")) return

        val prefs = safeRemotePrefs()
        val context = HookContext(
            xposed = this,
            packageName = Scopes.SYSTEM_SERVER,
            processName = activeProcessName,
            classLoader = param.classLoader,
            prefs = prefs,
            logger = logger,
        )
        registry.installForPackage(context)
    }

    private fun safeRemotePrefs(): SharedPreferences? =
        runCatching { getRemotePreferences(PrefsKeys.GROUP_CONFIG) }
            .onFailure { logger.warn("prefs", "RemotePreferences unavailable: ${it.message}") }
            .getOrNull()
}
