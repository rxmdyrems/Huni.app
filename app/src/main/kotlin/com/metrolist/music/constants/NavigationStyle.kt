package com.metrolist.music.constants

/** Bottom navigation styles offered in Settings > Appearance. */
enum class NavigationBarStyle(val id: String) {
    CLASSIC("classic"),
    DOCK("dock"),
    LIQUID("liquid"),
    ;

    companion object {
        /** Only the floating Dock and Liquid Glass styles are offered. Old Classic values move to Dock. */
        val selectable = listOf(DOCK, LIQUID)

        const val DEFAULT_ID = "dock"

        fun fromId(id: String?): NavigationBarStyle = when (id) {
            LIQUID.id -> LIQUID
            DOCK.id, CLASSIC.id, null -> DOCK
            else -> DOCK
        }
    }
}

object NavigationDefaults {
    const val STYLE = NavigationBarStyle.DEFAULT_ID
    const val GLASS = true
    const val COLLAPSE_ON_SCROLL = true
    const val KEEP_EXPANDED = false
    const val FLUID_INTERACTION = true
}
