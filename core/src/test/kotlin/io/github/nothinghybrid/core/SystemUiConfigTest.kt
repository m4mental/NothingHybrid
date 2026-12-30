package io.github.nothinghybrid.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SystemUiConfigTest {

    @Test
    fun clampsSplitRatioAndContrast() {
        val clamped = SystemUiConfig(
            splitShadeNotifRatioPercent = 95,
            monoNotifContrastPercent = 10,
        ).clamped()
        assertEquals(SystemUiConfig.MAX_SPLIT_RATIO_PCT, clamped.splitShadeNotifRatioPercent)
        assertEquals(80, clamped.monoNotifContrastPercent)
    }

    @Test
    fun resolvesSplitShadeTargetByWidthRatio() {
        // 70% notifications on 1000px screen => x < 700 is Notifications, >= 700 is QS
        assertEquals(ShadeTarget.NOTIFICATIONS, SystemUiMath.resolveShadeTarget(350f, 1000, 70))
        assertEquals(ShadeTarget.NOTIFICATIONS, SystemUiMath.resolveShadeTarget(699f, 1000, 70))
        assertEquals(ShadeTarget.QUICK_SETTINGS, SystemUiMath.resolveShadeTarget(700f, 1000, 70))
        assertEquals(ShadeTarget.QUICK_SETTINGS, SystemUiMath.resolveShadeTarget(950f, 1000, 70))
    }

    @Test
    fun encodesAndDecodesHiddenIconSlotsCsv() {
        val raw = StatusBarIconSlot.encodeCsv(setOf("zen", "alarm_clock", " "))
        assertEquals("alarm_clock,zen", raw)
        assertEquals(setOf("alarm_clock", "zen"), StatusBarIconSlot.decodeCsv(raw))
        assertTrue(SystemUiMath.shouldHideSlot("zen", StatusBarIconSlot.decodeCsv(raw)))
        assertFalse(SystemUiMath.shouldHideSlot("wifi", StatusBarIconSlot.decodeCsv(raw)))
    }

    @Test
    fun formatsClockSecondsWithoutDuplication() {
        assertEquals("07:15:09", SystemUiMath.formatClockSuffix("07:15", showSeconds = true, seconds = 9))
        assertEquals("07:15:30", SystemUiMath.formatClockSuffix("07:15:30", showSeconds = true, seconds = 9))
        assertEquals("07:15", SystemUiMath.formatClockSuffix("07:15", showSeconds = false, seconds = 9))
    }
}
