package io.github.nothinghybrid.hook.settings

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import io.github.libxposed.api.XposedInterface
import io.github.nothinghybrid.core.FeatureCatalog
import io.github.nothinghybrid.core.HookContext
import io.github.nothinghybrid.core.HookModule
import io.github.nothinghybrid.core.HookReport
import io.github.nothinghybrid.core.HookStatus
import io.github.nothinghybrid.core.ReflectHelper
import io.github.nothinghybrid.core.SystemUiPrefsKeys

/**
 * Adds a minimal monochrome "NothingHybrid" shortcut card at the top of Android Settings'
 * homepage activity so tweaks are accessible without leaving Settings.
 */
class SettingsShortcutHook : HookModule {
    override val spec = FeatureCatalog.byId("settings_shortcut_entry")!!

    override fun install(context: HookContext): HookReport {
        val onCreate = ReflectHelper.findMethodOrNull(Activity::class.java, "onCreate", Bundle::class.java)
            ?: return HookReport(spec.id, spec.scope, HookStatus.FAILED, "Activity.onCreate missing")

        context.xposed.hook(onCreate)
            .setPriority(XposedInterface.PRIORITY_LOWEST)
            .setExceptionMode(XposedInterface.ExceptionMode.PROTECTIVE)
            .intercept { chain ->
                val result = chain.proceed()
                val activity = chain.thisObject as? Activity ?: return@intercept result
                if (!isSettingsHomeActivity(activity)) return@intercept result
                val enabled = context.prefs?.getBoolean(SystemUiPrefsKeys.SETTINGS_SHORTCUT_ENABLED, true) ?: true
                if (!enabled) return@intercept result

                activity.window.decorView.post {
                    runCatching { injectBannerIfMissing(activity) }
                        .onFailure { context.logger.warn(spec.scope, "Banner inject failed: ${it.message}") }
                }
                result
            }

        return HookReport(
            featureId = spec.id,
            scope = spec.scope,
            status = HookStatus.INSTALLED,
            detail = "Hooked SettingsHomepageActivity shortcut banner (protective)",
        )
    }

    private fun isSettingsHomeActivity(activity: Activity): Boolean {
        val name = activity.javaClass.name
        return name.contains("SettingsHomepageActivity") || name.endsWith(".Settings")
    }

    private fun injectBannerIfMissing(activity: Activity) {
        val content = activity.findViewById<ViewGroup>(android.R.id.content) ?: return
        if (content.findViewWithTag<TextView>(BANNER_TAG) != null) return

        val density = activity.resources.displayMetrics.density
        val padH = (16 * density).toInt()
        val padV = (12 * density).toInt()

        val card = LinearLayout(activity).apply {
            tag = BANNER_TAG
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(padH, padV, padH, padV)
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#111111"))
                cornerRadius = 14 * density
                setStroke((1 * density).toInt().coerceAtLeast(1), Color.parseColor("#2A2A2A"))
            }
            setOnClickListener {
                val launch = activity.packageManager.getLaunchIntentForPackage(MODULE_PKG)
                    ?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                if (launch != null) activity.startActivity(launch)
            }
        }

        val dot = TextView(activity).apply {
            text = "●  "
            setTextColor(Color.parseColor("#D71921"))
            textSize = 13f
        }
        val title = TextView(activity).apply {
            text = "NothingHybrid  ·  OS 5.0 Tweaks"
            setTextColor(Color.WHITE)
            typeface = Typeface.MONOSPACE
            textSize = 13f
        }
        card.addView(dot)
        card.addView(title)

        val params = ViewGroup.MarginLayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT,
        ).apply {
            setMargins(padH, (8 * density).toInt(), padH, (8 * density).toInt())
        }
        val targetParent = (content.getChildAt(0) as? LinearLayout) ?: content
        targetParent.addView(card, 0, params)
    }

    companion object {
        private const val BANNER_TAG = "nothinghybrid_settings_shortcut"
        private const val MODULE_PKG = "io.github.nothinghybrid.app"
    }
}

object SettingsHookRegistry {
    fun modules(): List<HookModule> = listOf(
        SettingsShortcutHook(),
    )
}
