package io.github.nothinghybrid.hook.systemui

import android.app.Notification
import android.content.Context
import android.content.Intent
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import io.github.libxposed.api.XposedInterface
import io.github.nothinghybrid.core.FeatureCatalog
import io.github.nothinghybrid.core.GlyphMath
import io.github.nothinghybrid.core.HookContext
import io.github.nothinghybrid.core.HookModule
import io.github.nothinghybrid.core.HookReport
import io.github.nothinghybrid.core.HookStatus
import io.github.nothinghybrid.core.ReflectHelper
import java.util.Calendar

/**
 * Mirrors Android 17 progress / Live Update notifications onto a clean broadcast bridge
 * (`io.github.nothinghybrid.action.GLYPH_PROGRESS`) mapped to Nothing Phone (2a)'s
 * 24-segment C1 Glyph strip, respecting user quiet hours and max brightness.
 */
class SystemUiLiveGlyphBridgeHook : HookModule {
    override val spec = FeatureCatalog.byId("extras_live_glyph_bridge")!!

    override fun install(context: HookContext): HookReport {
        val onPosted = ReflectHelper.findMethodOrNull(
            NotificationListenerService::class.java,
            "onNotificationPosted",
            StatusBarNotification::class.java,
        ) ?: return HookReport(spec.id, spec.scope, HookStatus.FAILED, "NotificationListenerService.onNotificationPosted missing")

        context.xposed.hook(onPosted)
            .setPriority(XposedInterface.PRIORITY_LOWEST)
            .setExceptionMode(XposedInterface.ExceptionMode.PROTECTIVE)
            .intercept { chain ->
                val result = chain.proceed()
                val sbn = chain.args.firstOrNull() as? StatusBarNotification ?: return@intercept result
                val service = chain.thisObject as? Context ?: return@intercept result

                val cfg = SystemUiPrefsReader.readExtras(context.prefs)
                if (!cfg.glyphBridgeEnabled || !cfg.glyphMirrorProgress) return@intercept result

                if (cfg.glyphQuietHoursEnabled) {
                    val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
                    if (GlyphMath.isWithinQuietHours(hour, cfg.glyphQuietStartHour, cfg.glyphQuietEndHour)) {
                        return@intercept result
                    }
                }

                val extras = sbn.notification?.extras ?: return@intercept result
                val max = extras.getInt(Notification.EXTRA_PROGRESS_MAX, 0)
                val progress = extras.getInt(Notification.EXTRA_PROGRESS, -1)
                if (max <= 0 || progress < 0) return@intercept result

                val segments = GlyphMath.progressToSegments(progress, max)
                val intent = Intent(GlyphMath.ACTION_GLYPH_PROGRESS).apply {
                    putExtra("package", sbn.packageName)
                    putExtra("progress", progress)
                    putExtra("max", max)
                    putExtra("segments", segments)
                    putExtra("totalSegments", GlyphMath.PHONE_2A_C1_SEGMENTS)
                    putExtra("brightnessPct", cfg.glyphMaxBrightnessPercent)
                }
                runCatching { service.sendBroadcast(intent) }
                context.logger.info(
                    spec.scope,
                    "GlyphBridge ${sbn.packageName}: $progress/$max -> $segments/${GlyphMath.PHONE_2A_C1_SEGMENTS} @ ${cfg.glyphMaxBrightnessPercent}%",
                )
                result
            }

        return HookReport(
            featureId = spec.id,
            scope = spec.scope,
            status = HookStatus.INSTALLED,
            detail = "Hooked NotificationListenerService.onNotificationPosted -> GLYPH_PROGRESS bridge",
        )
    }
}
