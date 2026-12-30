package io.github.nothinghybrid.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExtrasAndBackupTest {

    @Test
    fun mapsProgressToPhone2aGlyphSegments() {
        assertEquals(0, GlyphMath.progressToSegments(0, 100))
        assertEquals(12, GlyphMath.progressToSegments(50, 100))
        assertEquals(24, GlyphMath.progressToSegments(100, 100))
        assertEquals(24, GlyphMath.progressToSegments(150, 100))
        assertEquals(0, GlyphMath.progressToSegments(50, 0))
    }

    @Test
    fun checksOvernightAndSameDayQuietHours() {
        // Overnight 23 -> 7
        assertTrue(GlyphMath.isWithinQuietHours(23, 23, 7))
        assertTrue(GlyphMath.isWithinQuietHours(2, 23, 7))
        assertFalse(GlyphMath.isWithinQuietHours(7, 23, 7))
        assertFalse(GlyphMath.isWithinQuietHours(15, 23, 7))

        // Same day 13 -> 17
        assertTrue(GlyphMath.isWithinQuietHours(14, 13, 17))
        assertFalse(GlyphMath.isWithinQuietHours(17, 13, 17))
        assertFalse(GlyphMath.isWithinQuietHours(12, 13, 17))
    }

    @Test
    fun resolvesRefreshRateWithAwayTimePriority() {
        val rules = listOf(RefreshRule("com.example.reader", 60), RefreshRule("com.example.game", 120))
        val normal = ExtrasConfig(refreshOverrideEnabled = true, awayTimeFocusActive = false, refreshRules = rules)
        assertEquals(60, GlyphMath.resolveTargetRefreshHz("com.example.reader", normal))
        assertEquals(120, GlyphMath.resolveTargetRefreshHz("com.example.game", normal))
        assertNull(GlyphMath.resolveTargetRefreshHz("com.example.unknown", normal))

        val away = normal.copy(awayTimeFocusActive = true, awayTimeTargetHz = 60)
        assertEquals(60, GlyphMath.resolveTargetRefreshHz("com.example.game", away))

        val disabled = normal.copy(refreshOverrideEnabled = false)
        assertNull(GlyphMath.resolveTargetRefreshHz("com.example.reader", disabled))
    }

    @Test
    fun backupCodecRoundTripsAllConfigsAndRejectsBadSchema() {
        val snapshot = BackupSnapshot(
            exportedAtMs = 123456789L,
            masterEnabled = true,
            categoryEnabled = mapOf("launcher" to true, "system_ui" to false),
            featureEnabled = mapOf("launcher_landscape" to true),
            launcherConfig = LauncherConfig(
                gridOverrideEnabled = true,
                gridRows = 6,
                gridCols = 5,
                drawerFolders = listOf(CustomDrawerFolder("f1", "Dev", "⚡", listOf("com.termux"))),
            ),
            motionConfig = MotionConfig(cornerRadiusOverrideEnabled = true, cornerRadiusDp = 36, blurPreset = BlurPreset.CRISP),
            systemUiConfig = SystemUiConfig(
                splitShadeNotifRatioPercent = 70,
                hiddenIconSlots = setOf("alarm_clock", "vpn"),
                hybridClockEnabled = true,
                clockStyle = ClockStyle.NDOT_HYBRID,
            ),
            extrasConfig = ExtrasConfig(
                glyphBridgeEnabled = true,
                glyphMaxBrightnessPercent = 80,
                refreshOverrideEnabled = true,
                refreshRules = listOf(RefreshRule("com.google.android.apps.docs", 60)),
            ),
        )

        val json = BackupCodec.encode(snapshot)
        val decoded = BackupCodec.decode(json).getOrThrow()
        assertEquals(snapshot, decoded)

        assertTrue(BackupCodec.decode("""{"schemaVersion":999}""").isFailure)
        assertTrue(BackupCodec.decode("not json").isFailure)
    }
}
