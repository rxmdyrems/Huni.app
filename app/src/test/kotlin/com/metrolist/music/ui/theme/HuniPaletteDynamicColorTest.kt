package com.metrolist.music.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Test

class HuniPaletteDynamicColorTest {
    @Test
    fun selectedHuniPaletteAccentSurvivesDynamicDarkScheme() {
        val dynamicSurface = Color(0xFF123456)
        val result = darkColorScheme(primary = Color.Red, surface = dynamicSurface)
            .withHuniPaletteAccent(HuniPalettes.first { it.id == "violet" }, dark = true)

        assertEquals(HuniPalettes.first { it.id == "violet" }.accentDark, result.primary)
        assertEquals(dynamicSurface, result.surface)
    }

    @Test
    fun selectedHuniPaletteAccentSurvivesDynamicLightScheme() {
        val dynamicSurface = Color(0xFFF1F2F3)
        val palette = HuniPalettes.first { it.id == "ocean" }
        val result = lightColorScheme(primary = Color.Red, surface = dynamicSurface)
            .withHuniPaletteAccent(palette, dark = false)

        assertEquals(palette.accentLight, result.primary)
        assertEquals(dynamicSurface, result.surface)
    }
}
