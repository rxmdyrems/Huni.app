package com.metrolist.music.utils

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import com.metrolist.music.ui.theme.resolveHuniPaletteId

object IconUtils {
    const val DEFAULT_ICON_ID = "default"

    private const val DEFAULT_ALIAS = "com.metrolist.music.MainActivityAlias"

    private val paletteAliases = linkedMapOf(
        "huni" to "com.metrolist.music.MainActivityPaletteHuni",
        "clay" to "com.metrolist.music.MainActivityPaletteClay",
        "forest" to "com.metrolist.music.MainActivityPaletteForest",
        "ocean" to "com.metrolist.music.MainActivityPaletteOcean",
        "plum" to "com.metrolist.music.MainActivityPalettePlum",
        "graphite" to "com.metrolist.music.MainActivityPaletteGraphite",
    )

    // Older aliases stay in the disable list so an upgraded install never keeps
    // two launcher entries enabled.
    private val legacyAliases = listOf(
        "com.metrolist.music.MainActivityPaletteAmber",
        "com.metrolist.music.MainActivityViolet",
        "com.metrolist.music.MainActivityGreen",
        "com.metrolist.music.MainActivityMaroon",
        "com.metrolist.music.MainActivityOcean",
        "com.metrolist.music.MainActivityTeal",
        "com.metrolist.music.MainActivityRose",
        "com.metrolist.music.MainActivityOrange",
        "com.metrolist.music.MainActivityIndigo",
        "com.metrolist.music.MainActivitySlate",
    )

    private val allAliases = listOf(DEFAULT_ALIAS) + paletteAliases.values + legacyAliases

    /** Enable one palette alias, or restore the original transparent icon for [DEFAULT_ICON_ID]. */
    fun setIcon(context: Context, paletteId: String) {
        val resolvedId = if (paletteId == DEFAULT_ICON_ID) DEFAULT_ICON_ID else resolveHuniPaletteId(paletteId)
        val targetClass =
            if (resolvedId == DEFAULT_ICON_ID) {
                DEFAULT_ALIAS
            } else {
                paletteAliases[resolvedId] ?: DEFAULT_ALIAS
            }
        val packageManager = context.packageManager

        allAliases
            .filterNot { it == targetClass }
            .forEach { aliasClass ->
                packageManager.setComponentEnabledSetting(
                    ComponentName(context, aliasClass),
                    PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                    PackageManager.DONT_KILL_APP,
                )
            }

        packageManager.setComponentEnabledSetting(
            ComponentName(context, targetClass),
            PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
            PackageManager.DONT_KILL_APP,
        )
    }
}
