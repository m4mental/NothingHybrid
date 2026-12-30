package io.github.nothinghybrid.core

/**
 * RemotePreferences keys for Phase 4 SystemUI Split Shade, Status Bar,
 * Ndot/Geist Hybrid Clock, Monochrome Notification Icons, and Settings Shortcut.
 */
object SystemUiPrefsKeys {
    const val SPLIT_SHADE_RATIO_PERCENT = "sysui_split_shade_ratio_pct"
    const val SPLIT_SHADE_SWIPE_POLISH = "sysui_split_shade_swipe_polish"

    const val HIDDEN_ICON_SLOTS = "sysui_hidden_icon_slots_csv"
    const val NOTHING_EARBUD_ICON = "sysui_nothing_earbud_icon"

    const val HYBRID_CLOCK_ENABLED = "sysui_hybrid_clock_enabled"
    const val CLOCK_STYLE = "sysui_clock_style"
    const val CLOCK_SHOW_SECONDS = "sysui_clock_show_seconds"

    const val MONO_NOTIF_ICONS_ENABLED = "sysui_mono_notif_icons_enabled"
    const val MONO_NOTIF_CONTRAST_PERCENT = "sysui_mono_notif_contrast_pct"

    const val SETTINGS_SHORTCUT_ENABLED = "settings_shortcut_enabled"
}

enum class StatusBarIconSlot(val slot: String, val label: String) {
    ALARM("alarm_clock", "Alarm"),
    MUTE("mute", "Silent"),
    VOLUME("volume", "Vibrate"),
    BLUETOOTH("bluetooth", "Bluetooth"),
    WIFI("wifi", "Wi-Fi"),
    MOBILE("mobile", "Mobile"),
    VPN("vpn", "VPN"),
    ZEN("zen", "DND");

    companion object {
        fun encodeCsv(slots: Set<String>): String =
            slots.map { it.trim() }.filter { it.isNotEmpty() }.sorted().joinToString(",")

        fun decodeCsv(raw: String?): Set<String> {
            if (raw.isNullOrBlank()) return emptySet()
            return raw.split(",").map { it.trim() }.filter { it.isNotEmpty() }.toSet()
        }
    }
}

enum class ClockStyle(val id: String, val label: String) {
    GEIST("geist", "Geist (Stock)"),
    NDOT_HYBRID("ndot_hybrid", "Ndot Clock"),
    MONO("mono", "Dot / Mono");

    companion object {
        fun fromId(raw: String?): ClockStyle =
            entries.firstOrNull { it.id == raw } ?: NDOT_HYBRID
    }
}

data class SystemUiConfig(
    // Left portion (%) opens Notifications; remaining right portion opens Quick Settings.
    val splitShadeNotifRatioPercent: Int = DEFAULT_SPLIT_NOTIF_RATIO_PCT,
    val splitShadeSwipePolish: Boolean = true,
    val hiddenIconSlots: Set<String> = emptySet(),
    val nothingEarbudIcon: Boolean = true,
    val hybridClockEnabled: Boolean = false,
    val clockStyle: ClockStyle = ClockStyle.NDOT_HYBRID,
    val clockShowSeconds: Boolean = false,
    val monoNotifIconsEnabled: Boolean = false,
    val monoNotifContrastPercent: Int = 115,
    val settingsShortcutEnabled: Boolean = true,
) {
    fun clamped(): SystemUiConfig = copy(
        splitShadeNotifRatioPercent = splitShadeNotifRatioPercent.coerceIn(MIN_SPLIT_RATIO_PCT, MAX_SPLIT_RATIO_PCT),
        monoNotifContrastPercent = monoNotifContrastPercent.coerceIn(80, 160),
    )

    companion object {
        const val MIN_SPLIT_RATIO_PCT = 20
        const val MAX_SPLIT_RATIO_PCT = 80
        const val DEFAULT_SPLIT_NOTIF_RATIO_PCT = 65
    }
}

enum class ShadeTarget { NOTIFICATIONS, QUICK_SETTINGS }

/**
 * Pure JVM-testable decision helpers for Phase 4 SystemUI hooks.
 */
object SystemUiMath {
    fun resolveShadeTarget(touchX: Float, screenWidth: Int, notifRatioPercent: Int): ShadeTarget {
        if (screenWidth <= 0) return ShadeTarget.NOTIFICATIONS
        val ratio = notifRatioPercent.coerceIn(
            SystemUiConfig.MIN_SPLIT_RATIO_PCT,
            SystemUiConfig.MAX_SPLIT_RATIO_PCT,
        ) / 100f
        return if (touchX < screenWidth * ratio) ShadeTarget.NOTIFICATIONS else ShadeTarget.QUICK_SETTINGS
    }

    fun shouldHideSlot(slotName: String?, hiddenSlots: Set<String>): Boolean =
        slotName != null && slotName in hiddenSlots

    fun formatClockSuffix(baseText: CharSequence, showSeconds: Boolean, seconds: Int): String {
        val base = baseText.toString().trim()
        if (!showSeconds) return base
        val s = seconds.coerceIn(0, 59).toString().padStart(2, '0')
        // Avoid duplicating seconds if already present (HH:mm:ss).
        return if (Regex("\\d{1,2}:\\d{2}:\\d{2}").containsMatchIn(base)) base else "$base:$s"
    }
}
