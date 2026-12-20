package com.metrolist.music.ui.screens.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.metrolist.music.LocalPlayerAwareWindowInsets
import com.metrolist.music.R
import com.metrolist.music.constants.AppFontFamilyKey
import com.metrolist.music.constants.AppFontWeightKey
import com.metrolist.music.constants.DarkModeKey
import com.metrolist.music.constants.ThemePaletteKey
import com.metrolist.music.ui.component.HuniCard
import com.metrolist.music.ui.component.HuniScreenTitle
import com.metrolist.music.ui.component.HuniSectionHeader
import com.metrolist.music.ui.component.IconButton
import com.metrolist.music.ui.theme.DefaultPalette
import com.metrolist.music.ui.theme.HuniFont
import com.metrolist.music.ui.theme.HuniFontWeight
import com.metrolist.music.ui.theme.HuniPalette
import com.metrolist.music.ui.theme.HuniPalettes
import com.metrolist.music.ui.utils.backToMain
import com.metrolist.music.utils.rememberEnumPreference
import com.metrolist.music.utils.rememberPreference

private val personalizationAccentIds = listOf("huni", "amber", "violet", "green", "ocean")
private val personalizationAccents: List<HuniPalette> =
    personalizationAccentIds.mapNotNull { id -> HuniPalettes.firstOrNull { it.id == id } }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PersonalizationSettings(navController: NavController) {
    val (fontFamily, onFontFamilyChange) =
        rememberEnumPreference(AppFontFamilyKey, HuniFont.FREDOKA)
    val (fontWeight, onFontWeightChange) =
        rememberEnumPreference(AppFontWeightKey, HuniFontWeight.DEFAULT)
    val (darkMode, onDarkModeChange) = rememberEnumPreference(DarkModeKey, DarkMode.AUTO)
    val (selectedPaletteId, onSelectedPaletteChange) =
        rememberPreference(ThemePaletteKey, DefaultPalette.id)
    val selectedPalette = HuniPalettes.firstOrNull { it.id == selectedPaletteId } ?: DefaultPalette
    val isDark = when (darkMode) {
        DarkMode.AUTO -> isSystemInDarkTheme()
        DarkMode.ON -> true
        DarkMode.OFF -> false
    }

    Column(
        Modifier
            .windowInsetsPadding(LocalPlayerAwareWindowInsets.current)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
    ) {
        Spacer(Modifier.height(8.dp))

        HuniCard(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = 20.dp,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = stringResource(R.string.personalization_preview),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = stringResource(R.string.personalization_preview_title),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = stringResource(R.string.personalization_preview_body),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        HuniSectionHeader(
            text = stringResource(R.string.personalization_font),
            modifier = Modifier.fillMaxWidth().padding(top = 20.dp, bottom = 4.dp),
        )
        Text(
            text = stringResource(R.string.personalization_font_desc),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 10.dp),
        )
        HuniCard(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = 0.dp,
        ) {
            Column {
                HuniFont.entries.forEachIndexed { index, font ->
                    val selected = font == fontFamily
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .selectable(
                                selected = selected,
                                role = Role.RadioButton,
                                onClick = { onFontFamilyChange(font) },
                            )
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            text = "Aa",
                            fontFamily = font.family,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 24.sp,
                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.width(42.dp),
                        )
                        Text(
                            text = stringResource(font.labelRes()),
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (selected) {
                            Icon(
                                painter = painterResource(R.drawable.check),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp),
                            )
                        } else {
                            Spacer(Modifier.size(20.dp))
                        }
                    }
                    if (index != HuniFont.entries.lastIndex) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    }
                }
            }
        }

        HuniSectionHeader(
            text = stringResource(R.string.personalization_weight),
            modifier = Modifier.fillMaxWidth().padding(top = 20.dp, bottom = 4.dp),
        )
        Text(
            text = stringResource(R.string.personalization_weight_desc),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 10.dp),
        )
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            HuniFontWeight.entries.chunked(2).forEach { rowItems ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    rowItems.forEach { weight ->
                        val selected = weight == fontWeight
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .clip(RoundedCornerShape(50))
                                .background(
                                    if (selected) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.surfaceVariant,
                                )
                                .border(
                                    1.dp,
                                    if (selected) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.outlineVariant,
                                    RoundedCornerShape(50),
                                )
                                .selectable(
                                    selected = selected,
                                    role = Role.RadioButton,
                                    onClick = { onFontWeightChange(weight) },
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = stringResource(weight.labelRes()),
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) MaterialTheme.colorScheme.onPrimary
                                else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    if (rowItems.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }

        HuniSectionHeader(
            text = stringResource(R.string.personalization_appearance),
            modifier = Modifier.fillMaxWidth().padding(top = 20.dp, bottom = 4.dp),
        )
        Text(
            text = stringResource(R.string.personalization_appearance_desc),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 10.dp),
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            listOf(
                DarkMode.OFF to R.string.appearance_light,
                DarkMode.ON to R.string.appearance_dark,
                DarkMode.AUTO to R.string.appearance_system,
            ).forEach { (mode, labelRes) ->
                val selected = darkMode == mode
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(40.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(if (selected) MaterialTheme.colorScheme.primary else Color.Transparent)
                        .selectable(
                            selected = selected,
                            role = Role.RadioButton,
                            onClick = { onDarkModeChange(mode) },
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(labelRes),
                        color = if (selected) MaterialTheme.colorScheme.onPrimary
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1,
                    )
                }
            }
        }

        HuniSectionHeader(
            text = stringResource(R.string.personalization_accent),
            modifier = Modifier.fillMaxWidth().padding(top = 20.dp, bottom = 4.dp),
        )
        Text(
            text = stringResource(R.string.personalization_accent_desc),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 12.dp),
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            personalizationAccents.forEach { palette ->
                val selected = palette.id == selectedPalette.id
                val accent = if (isDark) palette.accentDark else palette.accentLight
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(accent)
                            .border(
                                width = if (selected) 3.dp else 1.dp,
                                color = if (selected) MaterialTheme.colorScheme.onSurface
                                else MaterialTheme.colorScheme.outlineVariant,
                                shape = CircleShape,
                            )
                            .selectable(
                                selected = selected,
                                role = Role.RadioButton,
                                onClick = { onSelectedPaletteChange(palette.id) },
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (selected) {
                            Icon(
                                painter = painterResource(R.drawable.check),
                                contentDescription = null,
                                tint = if (isDark) Color(0xFF1B1208) else Color.White,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                    Text(
                        text = palette.label,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp, lineHeight = 13.sp),
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
        Spacer(Modifier.height(24.dp))
    }

    TopAppBar(
        title = { HuniScreenTitle(stringResource(R.string.personalization)) },
        navigationIcon = {
            IconButton(
                onClick = navController::navigateUp,
                onLongClick = navController::backToMain,
            ) {
                Icon(
                    painter = painterResource(R.drawable.arrow_back),
                    contentDescription = null,
                )
            }
        },
    )
}

private fun HuniFont.labelRes(): Int = when (this) {
    HuniFont.FREDOKA -> R.string.font_fredoka
    HuniFont.SYSTEM -> R.string.font_system
    HuniFont.SERIF -> R.string.font_serif
    HuniFont.MONOSPACE -> R.string.font_monospace
    HuniFont.BBH -> R.string.font_bbh_bartle
}

private fun HuniFontWeight.labelRes(): Int = when (this) {
    HuniFontWeight.DEFAULT -> R.string.weight_default
    HuniFontWeight.MEDIUM -> R.string.weight_medium
    HuniFontWeight.SEMIBOLD -> R.string.weight_semibold
    HuniFontWeight.BOLD -> R.string.weight_bold
}
