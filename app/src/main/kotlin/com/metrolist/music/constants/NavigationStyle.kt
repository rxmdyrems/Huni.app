package com.metrolist.music.constants

/** Bottom navigation styles offered in Settings > Appearance > Layout. */
enum class NavigationBarStyle(val id: String) {
    CLASSIC("classic"),
    DOCK("dock"),
    LIQUID("liquid"),
    ;

    companion object {
        fun fromId(id: String?): NavigationBarStyle = entries.firstOrNull { it.id == id } ?: CLASSIC
    }
}
