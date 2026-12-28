/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */
package com.metrolist.music.ui.theme

import android.graphics.Bitmap
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.SaverScope
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.palette.graphics.Palette
import com.materialkolor.score.Score

/**
 * Official Huni brand tokens. Keep these in sync with branding/palette.
 */
object HuniBrandColors {
    val DeepCharcoal = Color(0xFF241B2F)
    val NearBlack = Color(0xFF17121F)
    val CharcoalSurface = Color(0xFF2D2437)
    val CharcoalRaised = Color(0xFF3A3044)
    val WarmOrange = Color(0xFFF27A22)
    val WarmOrangeDeep = Color(0xFFD9610F)
    val OrangeSoft = Color(0xFFFFD9B8)
    val Cream = Color(0xFFFFF4E6)
    val CreamRaised = Color(0xFFF2E6DA)
    val LightBackground = Color(0xFFFFF9F1)
    val DarkPurple = Color(0xFF3B2B52)
    val SoftPurple = Color(0xFF6B5786)
    val Lavender = Color(0xFFB79CFF)
}

/** Spacing scale used across the redesign. */
object HuniSpacing {
    val xs = 4.dp
    val sm = 8.dp
    val md = 12.dp
    val lg = 16.dp
    val xl = 24.dp
    val xxl = 32.dp
}

data class HuniPalette(
    val id: String,
    val label: String,
    /** Exact accent colour shown in the picker and used for the launcher icon. */
    val swatch: Color,
    /** Softer light-on-dark accent used in dark mode. */
    val accentDark: Color,
    /** Deeper accent used in light mode; tuned for at least 4.5:1 text contrast. */
    val accentLight: Color,
    val darkBg: Color,
    val darkSurface: Color,
    val darkRaised: Color,
    val lightBg: Color,
    val lightRaised: Color,
)

val HuniPalettes = listOf(
    HuniPalette("huni", "Huni", Color(0xFFC4530F), Color(0xFFDFA07B), Color(0xFFA3430A), Color(0xFF1B1512), Color(0xFF261E19), Color(0xFF332820), Color(0xFFFFF9F1), Color(0xFFF2E6DA)),
    HuniPalette("clay", "Clay", Color(0xFFA4493D), Color(0xFFCD9B94), Color(0xFF9A4439), Color(0xFF1B1312), Color(0xFF271C1A), Color(0xFF342521), Color(0xFFFDF7F6), Color(0xFFF4E5E2)),
    HuniPalette("forest", "Forest", Color(0xFF3F6B4F), Color(0xFF95AE9E), Color(0xFF3F6B4F), Color(0xFF101A14), Color(0xFF18261D), Color(0xFF223329), Color(0xFFF6FBF7), Color(0xFFE3F0E8)),
    HuniPalette("ocean", "Ocean", Color(0xFF2F5D7C), Color(0xFF8DA6B7), Color(0xFF2F5D7C), Color(0xFF0E1620), Color(0xFF162130), Color(0xFF202E42), Color(0xFFF5F9FE), Color(0xFFE3EEF9)),
    HuniPalette("plum", "Plum", Color(0xFF6D4C7D), Color(0xFFAF9DB8), Color(0xFF6D4C7D), Color(0xFF16111D), Color(0xFF201A2B), Color(0xFF2C243B), Color(0xFFFAF7FD), Color(0xFFEEE7F6)),
    HuniPalette("graphite", "Graphite", Color(0xFF3D4451), Color(0xFFA3A7AE), Color(0xFF3D4451), Color(0xFF111317), Color(0xFF1B1E24), Color(0xFF262A32), Color(0xFFF7F8FA), Color(0xFFE8EBF0)),
)

val DefaultPalette = HuniPalettes.first()
val DefaultThemeColor = DefaultPalette.accentDark

private val legacyPaletteIds = mapOf(
    "amber" to "huni",
    "orange" to "huni",
    "violet" to "plum",
    "green" to "forest",
    "maroon" to "clay",
    "rose" to "clay",
    "teal" to "ocean",
    "indigo" to "ocean",
    "slate" to "graphite",
)

private val legacySeedPaletteIds = mapOf(
    0xFFEC5464.toInt() to "clay",
    0xFFD81B60.toInt() to "clay",
    0xFF8E24AA.toInt() to "plum",
    0xFF5E35B1.toInt() to "plum",
    0xFF3949AB.toInt() to "ocean",
    0xFF1E88E5.toInt() to "ocean",
    0xFF039BE5.toInt() to "ocean",
    0xFF00ACC1.toInt() to "ocean",
    0xFF00897B.toInt() to "ocean",
    0xFF43A047.toInt() to "forest",
    0xFF7CB342.toInt() to "forest",
    0xFFC0CA33.toInt() to "forest",
    0xFFFDD835.toInt() to "huni",
    0xFFFFB300.toInt() to "huni",
    0xFFFB8C00.toInt() to "huni",
    0xFFF4511E.toInt() to "clay",
    0xFF6D4C41.toInt() to "clay",
    0xFF757575.toInt() to "graphite",
    0xFF546E7A.toInt() to "ocean",
    0xFFED5564.toInt() to "clay",
    0xFFF27A22.toInt() to "huni",
)

/** Maps removed colour ids to the closest current palette. */
fun resolveHuniPaletteId(id: String?): String {
    if (id.isNullOrBlank()) return DefaultPalette.id
    if (HuniPalettes.any { it.id == id }) return id
    return legacyPaletteIds[id] ?: DefaultPalette.id
}

fun resolveHuniPalette(id: String?): HuniPalette =
    HuniPalettes.firstOrNull { it.id == resolveHuniPaletteId(id) } ?: DefaultPalette

/** Maps an old seed colour (ThemeScreen) to the closest current palette. */
fun resolveHuniPaletteIdForColor(argb: Int): String {
    legacySeedPaletteIds[argb]?.let { return it }
    val target = Color(argb)
    return HuniPalettes.minByOrNull { palette ->
        val dr = palette.swatch.red - target.red
        val dg = palette.swatch.green - target.green
        val db = palette.swatch.blue - target.blue
        dr * dr + dg * dg + db * db
    }?.id ?: DefaultPalette.id
}

private fun buildHuniTypography(
    font: HuniFont,
    weight: HuniFontWeight,
): Typography = Typography().let { base ->
    val family = font.family
    val displayWeight = weight.override ?: FontWeight.Bold
    val headlineWeight = weight.override ?: FontWeight.SemiBold
    val titleWeight = weight.override ?: FontWeight.Medium
    val labelLargeWeight = weight.override ?: FontWeight.SemiBold
    val labelWeight = weight.override ?: FontWeight.Medium
    base.copy(
        displayLarge = base.displayLarge.copy(fontFamily = family, fontWeight = displayWeight, fontSize = 40.sp, lineHeight = 44.sp),
        displayMedium = base.displayMedium.copy(fontFamily = family, fontWeight = displayWeight, fontSize = 34.sp, lineHeight = 38.sp),
        displaySmall = base.displaySmall.copy(fontFamily = family, fontWeight = displayWeight, fontSize = 30.sp, lineHeight = 34.sp),
        headlineLarge = base.headlineLarge.copy(fontFamily = family, fontWeight = displayWeight, fontSize = 28.sp, lineHeight = 34.sp),
        headlineMedium = base.headlineMedium.copy(fontFamily = family, fontWeight = headlineWeight, fontSize = 24.sp, lineHeight = 30.sp),
        headlineSmall = base.headlineSmall.copy(fontFamily = family, fontWeight = headlineWeight, fontSize = 20.sp, lineHeight = 26.sp),
        titleLarge = base.titleLarge.copy(fontFamily = family, fontWeight = headlineWeight, fontSize = 21.sp, lineHeight = 27.sp),
        titleMedium = base.titleMedium.copy(fontFamily = family, fontWeight = titleWeight, fontSize = 16.sp, lineHeight = 22.sp),
        titleSmall = base.titleSmall.copy(fontFamily = family, fontWeight = titleWeight, fontSize = 15.sp, lineHeight = 20.sp),
        bodyLarge = base.bodyLarge.copy(fontFamily = family, fontSize = 15.sp, lineHeight = 22.sp),
        bodyMedium = base.bodyMedium.copy(fontFamily = family, fontSize = 14.sp, lineHeight = 20.sp),
        bodySmall = base.bodySmall.copy(fontFamily = family, fontSize = 13.sp, lineHeight = 18.sp),
        labelLarge = base.labelLarge.copy(fontFamily = family, fontWeight = labelLargeWeight, fontSize = 15.sp, lineHeight = 20.sp),
        labelMedium = base.labelMedium.copy(fontFamily = family, fontWeight = labelWeight, fontSize = 13.sp, lineHeight = 17.sp),
        labelSmall = base.labelSmall.copy(fontFamily = family, fontWeight = labelWeight, fontSize = 12.sp, lineHeight = 16.sp),
    )
}

private val HuniShapes = Shapes(
    extraSmall = RoundedCornerShape(14.dp),
    small = RoundedCornerShape(18.dp),
    medium = RoundedCornerShape(22.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(34.dp),
)

private fun Color.mix(other: Color, amount: Float): Color = Color(
    red + (other.red - red) * amount, green + (other.green - green) * amount,
    blue + (other.blue - blue) * amount, alpha + (other.alpha - alpha) * amount,
)

fun HuniPalette.colorScheme(dark: Boolean): ColorScheme {
    val accent = if (dark) accentDark else accentLight
    val bg = if (dark) darkBg else lightBg
    val surface = if (dark) darkSurface else Color.White
    val raised = if (dark) darkRaised else lightRaised
    val text = if (dark) Color(0xFFFFF4EA) else Color(0xFF241B2F)
    val muted = if (dark) Color(0xFFC9C1D4) else Color(0xFF5E5368)
    val outline = if (dark) raised.mix(Color.White, 0.10f) else raised.mix(Color.Black, 0.12f)
    val onAccent = if (dark) Color(0xFF1B1208) else Color.White
    val primaryContainer = if (dark) accent.mix(surface, 0.76f) else accent.mix(Color.White, 0.88f)
    val onPrimaryContainer = if (dark) Color(0xFFFFF4EA) else accent.mix(Color.Black, 0.34f)
    return if (dark) darkColorScheme(primary = accent, onPrimary = onAccent, primaryContainer = primaryContainer, onPrimaryContainer = onPrimaryContainer,
        secondary = accent, onSecondary = onAccent, secondaryContainer = raised, onSecondaryContainer = text,
        tertiary = accent, onTertiary = onAccent, tertiaryContainer = primaryContainer, onTertiaryContainer = onPrimaryContainer,
        background = bg, onBackground = text, surface = surface, onSurface = text, surfaceVariant = raised, onSurfaceVariant = muted,
        surfaceTint = accent, outline = outline, outlineVariant = outline.mix(bg, 0.4f), surfaceContainerLowest = bg, surfaceContainerLow = surface,
        surfaceContainer = surface, surfaceContainerHigh = raised, surfaceContainerHighest = raised.mix(Color.White, 0.05f))
    else lightColorScheme(primary = accent, onPrimary = onAccent, primaryContainer = primaryContainer, onPrimaryContainer = onPrimaryContainer,
        secondary = accent, onSecondary = onAccent, secondaryContainer = lightRaised, onSecondaryContainer = text,
        tertiary = accent, onTertiary = onAccent, tertiaryContainer = primaryContainer, onTertiaryContainer = onPrimaryContainer,
        background = bg, onBackground = text, surface = surface, onSurface = text, surfaceVariant = lightRaised, onSurfaceVariant = muted,
        surfaceTint = accent, outline = outline, outlineVariant = outline.mix(bg, 0.4f), surfaceContainerLowest = bg, surfaceContainerLow = surface,
        surfaceContainer = surface, surfaceContainerHigh = lightRaised, surfaceContainerHighest = lightRaised.mix(Color.Black, 0.04f))
}

@Composable
fun MetrolistTheme(
    darkTheme: Boolean = true,
    pureBlack: Boolean = false,
    themeColor: Color = DefaultThemeColor,
    palette: HuniPalette = HuniPalettes.firstOrNull { it.accentDark == themeColor || it.accentLight == themeColor || it.swatch == themeColor } ?: DefaultPalette,
    fontFamily: HuniFont = HuniFont.FREDOKA,
    fontWeight: HuniFontWeight = HuniFontWeight.DEFAULT,
    content: @Composable () -> Unit,
) {
    val colorScheme = palette.colorScheme(darkTheme).let { if (pureBlack && darkTheme) it.pureBlack(true) else it }
    val typography = remember(fontFamily, fontWeight) { buildHuniTypography(fontFamily, fontWeight) }
    MaterialTheme(colorScheme = colorScheme, typography = typography, shapes = HuniShapes, content = content)
}

fun Bitmap.extractThemeColor(): Color = Color(Palette.from(this).maximumColorCount(8).generate().rankedColors(1, DefaultThemeColor.toArgb()).first())
internal fun Palette.rankedColors(desiredColorCount: Int, fallbackColor: Int): List<Int> = Score.score(swatches.associate { it.rgb to it.population }, desiredColorCount, fallbackColor, true)
fun ColorScheme.pureBlack(apply: Boolean) = if (apply) copy(surface = Color.Black, background = Color.Black) else this
val ColorSaver = object : Saver<Color, Int> {
    override fun restore(value: Int): Color = Color(value)
    override fun SaverScope.save(value: Color): Int = value.toArgb()
}
