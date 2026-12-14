package com.museai.container.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MusePaletteTest {
    @Test
    fun darkModeSwitchesNativeSurfacesAndSupportsReadableText() {
        val light = musePalette(false)
        val dark = musePalette(true)
        assertEquals(Color(0xFFF4F6FA), light.CanvasBg)
        assertTrue(dark.CanvasBg.luminance() < light.CanvasBg.luminance())
        assertContrast(dark.TextPrimary, dark.SurfaceWhite)
        assertContrast(dark.TextSecondary, dark.SurfaceSoft)
        assertContrast(dark.TextMuted, dark.SurfaceMuted)
        assertContrast(dark.NavIconInactive, dark.NavBarBg)
        assertContrast(dark.AccentText, dark.AccentSoft)
        assertContrast(dark.StatusLiveText, dark.StatusLiveBg)
        assertContrast(dark.StatusDangerText, dark.StatusDangerBg)
    }

    @Test
    fun darkModePreservesWhiteTextContrastOnPrimaryControls() {
        val dark = musePalette(true)
        assertContrast(Color.White, dark.NeutralAction)
        assertContrast(Color.White, dark.Accent)
    }

    private fun assertContrast(foreground: Color, background: Color) {
        val foregroundLightness = foreground.luminance()
        val backgroundLightness = background.luminance()
        val contrast = (maxOf(foregroundLightness, backgroundLightness) + 0.05f) /
            (minOf(foregroundLightness, backgroundLightness) + 0.05f)
        assertTrue("Contrast ${foreground} against ${background}: $contrast", contrast >= 4.5f)
    }
}
