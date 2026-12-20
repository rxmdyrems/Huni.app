package com.metrolist.music.ui.theme

import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.metrolist.music.R

val bbhBartle = FontFamily(
    Font(R.font.bbh_bartle_regular, FontWeight.Normal)
)

/**
 * Huni's rounded brand typeface (Fredoka, SIL Open Font License 1.1).
 * Used for headings, buttons, and the Huni wordmark.
 */
val huniRounded = FontFamily(
    Font(R.font.fredoka_medium, FontWeight.Medium),
    Font(R.font.fredoka_semibold, FontWeight.SemiBold),
    Font(R.font.fredoka_bold, FontWeight.Bold),
)

/** Typefaces offered in Settings > Personalization. */
enum class HuniFont(val id: String, val label: String) {
    FREDOKA("fredoka", "Fredoka"),
    SYSTEM("system", "System Sans"),
    SERIF("serif", "Serif"),
    MONOSPACE("monospace", "Monospace"),
    BBH("bbh", "BBH Bartle"),
    ;

    val family: FontFamily
        get() = when (this) {
            FREDOKA -> huniRounded
            SYSTEM -> FontFamily.SansSerif
            SERIF -> FontFamily.Serif
            MONOSPACE -> FontFamily.Monospace
            BBH -> bbhBartle
        }

    companion object {
        fun fromId(id: String?): HuniFont = entries.firstOrNull { it.id == id } ?: FREDOKA
    }
}

/** Heading and label weight options offered in Settings > Personalization. */
enum class HuniFontWeight(val id: String, val label: String, val override: FontWeight?) {
    DEFAULT("default", "Default", null),
    MEDIUM("medium", "Medium", FontWeight.Medium),
    SEMIBOLD("semibold", "SemiBold", FontWeight.SemiBold),
    BOLD("bold", "Bold", FontWeight.Bold),
    ;

    companion object {
        fun fromId(id: String?): HuniFontWeight = entries.firstOrNull { it.id == id } ?: DEFAULT
    }
}
