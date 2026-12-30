package io.github.nothinghybrid.hook.launcher

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.view.GestureDetector
import android.view.MotionEvent
import io.github.libxposed.api.XposedInterface
import io.github.nothinghybrid.core.FeatureCatalog
import io.github.nothinghybrid.core.GestureAction
import io.github.nothinghybrid.core.HookContext
import io.github.nothinghybrid.core.HookModule
import io.github.nothinghybrid.core.HookReport
import io.github.nothinghybrid.core.HookStatus
import io.github.nothinghybrid.core.ReflectHelper
import java.util.WeakHashMap
import kotlin.math.abs

/**
 * Adds configurable double-tap and downward-fling gestures inside Nothing Launcher
 * by intercepting [Activity.dispatchTouchEvent] on the primary Launcher activity.
 */
class LauncherGestureHook : HookModule {
    override val spec = FeatureCatalog.byId("launcher_gestures")!!

    private val detectors = WeakHashMap<Activity, GestureDetector>()

    override fun install(context: HookContext): HookReport {
        val dispatchTouch = ReflectHelper.findMethodOrNull(
            Activity::class.java,
            "dispatchTouchEvent",
            MotionEvent::class.java,
        ) ?: return HookReport(spec.id, spec.scope, HookStatus.FAILED, "Activity.dispatchTouchEvent missing")

        context.xposed.hook(dispatchTouch)
            .setPriority(XposedInterface.PRIORITY_LOWEST)
            .setExceptionMode(XposedInterface.ExceptionMode.PROTECTIVE)
            .intercept { chain ->
                val activity = chain.thisObject as? Activity
                val event = chain.args.firstOrNull() as? MotionEvent
                if (activity != null && event != null && isLauncherHostActivity(activity)) {
                    val detector = synchronized(detectors) {
                        detectors.getOrPut(activity) { createDetector(activity, context) }
                    }
                    runCatching { detector.onTouchEvent(event) }
                }
                chain.proceed()
            }

        return HookReport(
            featureId = spec.id,
            scope = spec.scope,
            status = HookStatus.INSTALLED,
            detail = "Hooked Activity.dispatchTouchEvent with GestureDetector (protective)",
        )
    }

    private fun isLauncherHostActivity(activity: Activity): Boolean {
        val name = activity.javaClass.name.lowercase()
        return name.contains("launcher") && !name.contains("settings") && !name.contains("picker")
    }

    private fun createDetector(activity: Activity, context: HookContext): GestureDetector =
        GestureDetector(
            activity,
            object : GestureDetector.SimpleOnGestureListener() {
                override fun onDoubleTap(e: MotionEvent): Boolean {
                    val action = LauncherPrefsReader.read(context.prefs).doubleTapAction
                    if (action != GestureAction.NONE) {
                        performAction(activity, action, context)
                        return true
                    }
                    return false
                }

                override fun onFling(
                    e1: MotionEvent?,
                    e2: MotionEvent,
                    velocityX: Float,
                    velocityY: Float,
                ): Boolean {
                    if (e1 == null) return false
                    val dy = e2.y - e1.y
                    val dx = e2.x - e1.x
                    val isDownSwipe = dy > MIN_FLING_DISTANCE_PX &&
                        abs(dy) > abs(dx) * 1.6f &&
                        velocityY > MIN_FLING_VELOCITY_PX &&
                        e1.y > activity.window.decorView.height * 0.2f
                    if (!isDownSwipe) return false

                    val action = LauncherPrefsReader.read(context.prefs).swipeDownAction
                    if (action != GestureAction.NONE) {
                        performAction(activity, action, context)
                        return true
                    }
                    return false
                }
            },
        )

    private fun performAction(activity: Activity, action: GestureAction, context: HookContext) {
        when (action) {
            GestureAction.NONE -> Unit
            GestureAction.NOTIFICATIONS -> expandStatusBar(activity, "expandNotificationsPanel", context)
            GestureAction.QUICK_SETTINGS -> expandStatusBar(activity, "expandSettingsPanel", context)
            GestureAction.SEARCH -> {
                val intent = Intent(Intent.ACTION_SEARCH).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                runCatching { activity.startActivity(intent) }
                    .onFailure { context.logger.warn(spec.scope, "Search intent unavailable: ${it.message}") }
            }
            GestureAction.OPEN_MODULE -> {
                val intent = activity.packageManager.getLaunchIntentForPackage("io.github.nothinghybrid.app")
                    ?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                if (intent != null) {
                    runCatching { activity.startActivity(intent) }
                }
            }
        }
    }

    private fun expandStatusBar(context: Context, methodName: String, hookCtx: HookContext) {
        runCatching {
            val service = context.getSystemService("statusbar") ?: return
            val method = ReflectHelper.findMethodOrNull(service.javaClass, methodName) ?: return
            method.invoke(service)
        }.onFailure {
            hookCtx.logger.warn(spec.scope, "StatusBar.$methodName failed: ${it.message}")
        }
    }

    companion object {
        private const val MIN_FLING_DISTANCE_PX = 180f
        private const val MIN_FLING_VELOCITY_PX = 900f
    }
}
