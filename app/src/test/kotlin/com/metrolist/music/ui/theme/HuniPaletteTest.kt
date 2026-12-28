package com.metrolist.music.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HuniPaletteTest {
    private fun contrast(a: Color, b: Color): Double {
        val la = a.luminance().toDouble()
        val lb = b.luminance().toDouble()
        return (maxOf(la, lb) + 0.05) / (minOf(la, lb) + 0.05)
    }

    @Test
    fun `accent list matches the approved six colors in order`() {
        val expected = linkedMapOf(
            "huni" to ("Huni" to 0xFFC4530F.toInt()),
            "clay" to ("Clay" to 0xFFA4493D.toInt()),
            "forest" to ("Forest" to 0xFF3F6B4F.toInt()),
            "ocean" to ("Ocean" to 0xFF2F5D7C.toInt()),
            "plum" to ("Plum" to 0xFF6D4C7D.toInt()),
            "graphite" to ("Graphite" to 0xFF3D4451.toInt()),
        )
        assertEquals(expected.keys.toList(), HuniPalettes.map { it.id })
        for (palette in HuniPalettes) {
            val (label, argb) = expected.getValue(palette.id)
            assertEquals(label, palette.label)
            assertEquals(argb, palette.swatch.toArgb())
        }
    }

    @Test
    fun `every palette keeps text contrast at or above 4_5 in light and dark`() {
        for (palette in HuniPalettes) {
            for (dark in listOf(false, true)) {
                val scheme = palette.colorScheme(dark)
                val mode = if (dark) "dark" else "light"
                val pairs = listOf(
                    "onPrimary on primary" to (scheme.onPrimary to scheme.primary),
                    "onBackground on background" to (scheme.onBackground to scheme.background),
                    "onSurface on surface" to (scheme.onSurface to scheme.surface),
                    "onSurface on surfaceContainerHigh" to (scheme.onSurface to scheme.surfaceContainerHigh),
                    "onSurfaceVariant on surface" to (scheme.onSurfaceVariant to scheme.surface),
                    "onSurfaceVariant on surfaceContainerHigh" to (scheme.onSurfaceVariant to scheme.surfaceContainerHigh),
                    "onSurfaceVariant on surfaceContainerHighest" to (scheme.onSurfaceVariant to scheme.surfaceContainerHighest),
                    "primary on surface" to (scheme.primary to scheme.surface),
                    "primary on surfaceContainerHigh" to (scheme.primary to scheme.surfaceContainerHigh),
                    "primary on surfaceContainerHighest" to (scheme.primary to scheme.surfaceContainerHighest),
                    "onPrimaryContainer on primaryContainer" to (scheme.onPrimaryContainer to scheme.primaryContainer),
                )
                for ((name, pair) in pairs) {
                    val ratio = contrast(pair.first, pair.second)
                    assertTrue("${palette.id} $mode $name = $ratio", ratio >= 4.5)
                }
            }
        }
    }

    @Test
    fun `removed palette ids map to the closest current color`() {
        val expected = mapOf(
            "amber" to "huni",
            "orange" to "huni",
            "violet" to "plum",
            "green" to "forest",
            "maroon" to "clay",
            "rose" to "clay",
            "teal" to "ocean",
            "indigo" to "ocean",
            "slate" to "graphite",
            "huni" to "huni",
            "graphite" to "graphite",
            "unknown" to "huni",
        )
        for ((oldId, newId) in expected) {
            assertEquals(oldId, newId, resolveHuniPalette(oldId).id)
        }
    }

    @Test
    fun `legacy seed colors map to a current palette`() {
        assertEquals("clay", resolveHuniPaletteIdForColor(0xFFEC5464.toInt()))
        assertEquals("plum", resolveHuniPaletteIdForColor(0xFF8E24AA.toInt()))
        assertEquals("ocean", resolveHuniPaletteIdForColor(0xFF1E88E5.toInt()))
        assertEquals("forest", resolveHuniPaletteIdForColor(0xFF43A047.toInt()))
        assertEquals("huni", resolveHuniPaletteIdForColor(0xFFFB8C00.toInt()))
        assertEquals("graphite", resolveHuniPaletteIdForColor(0xFF757575.toInt()))
    }
}
