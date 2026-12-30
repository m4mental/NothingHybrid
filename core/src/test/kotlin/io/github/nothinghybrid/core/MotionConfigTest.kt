package io.github.nothinghybrid.core

import org.junit.Assert.assertEquals
import org.junit.Test

class MotionConfigTest {

    @Test
    fun clampsMotionConfigBounds() {
        val raw = MotionConfig(
            cornerRadiusDp = 99,
            animationSpeedPercent = 10,
            blurRadiusPx = 250,
            lucentAlphaPercent = 5,
        )
        val c = raw.clamped()
        assertEquals(MotionConfig.MAX_CORNER_DP, c.cornerRadiusDp)
        assertEquals(MotionConfig.MIN_ANIM_SPEED_PCT, c.animationSpeedPercent)
        assertEquals(MotionConfig.MAX_BLUR_RADIUS_PX, c.blurRadiusPx)
        assertEquals(MotionConfig.MIN_LUCENT_ALPHA_PCT, c.lucentAlphaPercent)
    }

    @Test
    fun appliesThermalSafeBlurCap() {
        assertEquals(MotionConfig.THERMAL_SAFE_BLUR_CAP_PX, MotionMath.effectiveBlurRadius(90, thermalSafe = true))
        assertEquals(90, MotionMath.effectiveBlurRadius(90, thermalSafe = false))
        assertEquals(30, MotionMath.effectiveBlurRadius(30, thermalSafe = true))
    }

    @Test
    fun convertsDpAndScalesAnimationDuration() {
        assertEquals(89, MotionMath.dpToPx(34, 2.625f))
        assertEquals(300L, MotionMath.scaleDurationMs(300L, 100))
        assertEquals(200L, MotionMath.scaleDurationMs(300L, 150))
        assertEquals(600L, MotionMath.scaleDurationMs(300L, 50))
    }

    @Test
    fun formatsRamUsageCleanly() {
        val gb = 1024L * 1024L * 1024L
        assertEquals("4.5 / 8.0 GB", MotionMath.formatRamUsage(availableBytes = (3.5 * gb).toLong(), totalBytes = 8L * gb))
        assertEquals("RAM --", MotionMath.formatRamUsage(0L, 0L))
    }
}
