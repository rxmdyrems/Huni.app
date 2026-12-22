package com.metrolist.music.ui.theme

import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import com.metrolist.music.R

/**
 * Builds a variable font family with real 400/500/600/700 weights.
 * All bundled families include these four weights, so every weight option works.
 */
private fun variableFontFamily(resId: Int): FontFamily = FontFamily(
    Font(
        resId = resId,
        weight = FontWeight.Normal,
        variationSettings = FontVariation.Settings(FontVariation.weight(400)),
    ),
    Font(
        resId = resId,
        weight = FontWeight.Medium,
        variationSettings = FontVariation.Settings(FontVariation.weight(500)),
    ),
    Font(
        resId = resId,
        weight = FontWeight.SemiBold,
        variationSettings = FontVariation.Settings(FontVariation.weight(600)),
    ),
    Font(
        resId = resId,
        weight = FontWeight.Bold,
        variationSettings = FontVariation.Settings(FontVariation.weight(700)),
    ),
)

/**
 * Huni's rounded brand typeface (Fredoka, SIL Open Font License 1.1).
 * Used for headings, buttons, and the Huni wordmark.
 */
val huniRounded = variableFontFamily(R.font.fredoka_variable)

val interFamily = variableFontFamily(R.font.inter_variable)

val manropeFamily = variableFontFamily(R.font.manrope_variable)

val dmSansFamily = variableFontFamily(R.font.dm_sans_variable)

/** Typefaces offered in Settings > Appearance > Text. */
enum class HuniFont(val id: String, val label: String) {
    FREDOKA("fredoka", "Fredoka"),
    SYSTEM("system", "System Sans"),
    INTER("inter", "Inter"),
    MANROPE("manrope", "Manrope"),
    DMSANS("dmsans", "DM Sans"),
    ;

    val family: FontFamily
        get() = when (this) {
            FREDOKA -> huniRounded
            SYSTEM -> FontFamily.SansSerif
            INTER -> interFamily
            MANROPE -> manropeFamily
            DMSANS -> dmSansFamily
        }

    companion object {
        /** Unknown ids include retired fonts (serif, monospace, bbh), which fall back to Fredoka. */
        fun fromId(id: String?): HuniFont = entries.firstOrNull { it.id == id } ?: FREDOKA
    }
}

/** Heading and label weight options offered in Settings > Appearance > Text. */
enum class HuniFontWeight(val id: String, val label: String, val override: FontWeight?) {
    DEFAULT("default", "Default", null),
    MEDIUM("medium", "Medium", FontWeight.Medium),
    SEMIBOLD("semibold", "Semibold", FontWeight.SemiBold),
    BOLD("bold", "Bold", FontWeight.Bold),
    ;

    companion object {
        fun fromId(id: String?): HuniFontWeight = entries.firstOrNull { it.id == id } ?: DEFAULT
    }
}
