package io.github.nothinghybrid.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LauncherConfigTest {

    @Test
    fun clampsOutOfRangeValues() {
        val raw = LauncherConfig(
            gridRows = 12,
            gridCols = 1,
            iconScalePercent = 200,
            monoSaturationPercent = -20,
            monoContrastPercent = 300,
        )
        val clamped = raw.clamped()
        assertEquals(LauncherConfig.MAX_GRID, clamped.gridRows)
        assertEquals(LauncherConfig.MIN_GRID, clamped.gridCols)
        assertEquals(LauncherConfig.MAX_ICON_SCALE, clamped.iconScalePercent)
        assertEquals(0, clamped.monoSaturationPercent)
        assertEquals(160, clamped.monoContrastPercent)
    }

    @Test
    fun drawerFolderCodecRoundTripsAndIgnoresBadInput() {
        val original = listOf(
            CustomDrawerFolder("f1", "Tools", "⚙", listOf("com.android.settings")),
            CustomDrawerFolder("f2", "Media", "▶", emptyList()),
        )
        val encoded = DrawerFolderCodec.encode(original)
        assertEquals(original, DrawerFolderCodec.decode(encoded))
        assertTrue(DrawerFolderCodec.decode("not-json").isEmpty())
        assertTrue(DrawerFolderCodec.decode("").isEmpty())
    }

    @Test
    fun monoMatrixMathProducesGrayscaleAndIdentity() {
        val identity = MonoMatrixMath.build(saturation = 1f, contrast = 1f)
        assertEquals(20, identity.size)
        assertEquals(1f, identity[0], 0.0001f)
        assertEquals(0f, identity[1], 0.0001f)
        assertEquals(1f, identity[6], 0.0001f)
        assertEquals(1f, identity[12], 0.0001f)
        assertEquals(0f, identity[4], 0.0001f)

        val mono = MonoMatrixMath.build(saturation = 0f, contrast = 1f)
        assertEquals(0.213f, mono[0], 0.0001f)
        assertEquals(0.715f, mono[1], 0.0001f)
        assertEquals(0.072f, mono[2], 0.0001f)
        assertEquals(mono[0], mono[5], 0.0001f)
        assertEquals(mono[0], mono[10], 0.0001f)
    }

    @Test
    fun enumParsingFallsBackSafely() {
        assertEquals(GestureAction.QUICK_SETTINGS, GestureAction.fromId("quick_settings"))
        assertEquals(GestureAction.NONE, GestureAction.fromId("unknown"))
        assertEquals(LandscapeMode.SENSOR, LandscapeMode.fromId("sensor"))
        assertEquals(LandscapeMode.FULL_SENSOR, LandscapeMode.fromId(null))
    }
}
