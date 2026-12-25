/**
 * Huni release-note summaries for update notifications.
 *
 * Release notes normally come from the GitHub Releases API. When that text is
 * missing or unreadable, a bundled summary of the current release is used so
 * the update prompt is never empty.
 */
package com.metrolist.music.utils

data class ReleaseSummary(
    val versionName: String,
    val title: String,
    val summary: String,
    val highlights: List<String>,
    val fixes: List<String>,
    val fromBundledNotes: Boolean = false,
)

object ReleaseNotes {
    private val bundled: Map<String, ReleaseSummary> = mapOf(
        "0.9.34" to ReleaseSummary(
            versionName = "0.9.34",
            title = "Cosmetics, streak frames and chat bubbles",
            summary = "Huni 0.9.34 adds hats, glasses, frames and backgrounds, claimable streak frames, player chat bubbles and a replayable onboarding.",
            highlights = listOf(
                "Dress up your bird in Settings > Cosmetics with hats, glasses, frames and backgrounds. Pick one hat, one frame and one background for free.",
                "Other items cost 50, 120 or 250 points. Glasses always cost points. You are never charged twice.",
                "Reach a 3, 7, 14, 30 or 100-day streak and claim the matching frame with a little confetti. Medals you already earned work too.",
                "Huni now drops short chat bubbles in the expanded player. Turn them off any time in Settings.",
                "Replay the welcome pages from Settings with View onboarding again. Your data stays the same.",
            ),
            fixes = listOf(
                "The account sheet no longer shows a blank gap while signed out.",
                "Retrying an update no longer downloads a valid APK again.",
                "Hats, glasses, bird and frames now line up in every avatar, and the light notch at the top of a hat is gone.",
                "Onboarding has one Back button, shorter text and fits small screens.",
                "Cosmetics no longer hides under the mini-player, tabs wrap and About matches the page background.",
                "The preset picker uses a 4-column grid and marks the chosen bird.",
                "A one-time free pick popup lists unused picks, and frames now have a soft colour glow.",
            ),
            fromBundledNotes = true,
        ),
        "0.9.33" to ReleaseSummary(
            versionName = "0.9.33",
            title = "Clearer Home, compact rewards and lively mascots",
            summary = "Huni 0.9.33 shrinks Recent rewards, cleans up Home, adds an onboarding rewards page and brings the mascot to life.",
            highlights = listOf(
                "Recent rewards on the roadmap is now a compact bottom sheet above the mini player. It shows the latest two rewards and expands to the full history.",
                "Home is cleaner: the large banner and Local profile card are gone. A small avatar button in the header opens your profile. Order is chips, Jump back in, Recently Played, then Speed dial.",
                "Onboarding explains points, streak bonuses and all eight medals on a new Listen, earn, collect page.",
                "The Huni mascot now blinks, sings with the music, naps when paused, bounces on tap and pulses during setup. It stays still when animations are off.",
                "Settings now has a Look and feel section header, and the Huni colour label is centered like the others.",
            ),
            fixes = listOf(
                "A new user's first medal now always shows its celebration popup. Old medals from earlier versions still do not replay.",
                "The Home greeting no longer clips or overlaps. The navigation bar is more opaque, so titles no longer show through it.",
            ),
            fromBundledNotes = true,
        ),
        "0.9.32" to ReleaseSummary(
            versionName = "0.9.32",
            title = "Achievement Roadmap and new medals",
            summary = "Huni 0.9.32 adds a winding Achievement Roadmap with new medal artwork, a compact Home trophy button, a one-time welcome and expandable Recent Rewards.",
            highlights = listOf(
                "The Achievement Roadmap shows eight milestones on a winding path. Unlocked, current and locked states are easy to tell apart. The path opens near your current or next milestone.",
                "New full-colour medal artwork replaces the old trophies. Locked medals are grey with a lock, and each medal is a sharp vector that keeps the original SVG files in the project.",
                "A compact trophy button in the Home top bar opens the roadmap. A dot shows when a new achievement waits for you. The large Trophies & Rewards card is gone from Home.",
                "Recent Rewards sits inside the roadmap. It shows the latest four entries and expands to the full local history.",
                "Tap any medal for its name, requirement, status, progress and bonus points. Tapping a locked medal explains what you still need.",
                "New medals show a celebration popup with the real medal, name and description. A short welcome message appears only once after the update.",
            ),
            fixes = listOf(
                "Fixed a crash when opening song information or other content with a list inside a sheet or dialog. Bottom sheets, menus and dialogs look like v0.9.31 again.",
                "The points page now has a top bar with a back button, the title Points & Trophies and no blank gap above the points card.",
                "Day counts now use the correct singular form: 1 day, not 1 days.",
                "Old v0.9.31 medals do not replay as new after the upgrade. Dismissed celebrations and the welcome message do not appear again.",
            ),
            fromBundledNotes = true,
        ),
        "0.9.31" to ReleaseSummary(
            versionName = "0.9.31",
            title = "Local rewards and photo profiles",
            summary = "Huni 0.9.31 adds local listening rewards, streak trophies, and a working private profile-photo picker.",
            highlights = listOf(
                "Earn in-app points for qualifying listening and successfully completed offline downloads.",
                "Track listening streaks, trophy milestones, categorized points, and recent activity locally.",
                "Home now shows your Local Profile and a live Trophies & Rewards entry.",
            ),
            fixes = listOf(
                "Fixed first-time photo selection when no previous custom avatar file exists; unsupported images now show a clear error.",
                "Points are in-app achievements only and have no monetary value.",
            ),
            fromBundledNotes = true,
        ),
        "0.9.29" to ReleaseSummary(
            versionName = "0.9.29",
            title = "In-app update fix",
            summary = "Huni 0.9.29 fixes the in-app update install that failed with a missing install-packages permission.",
            highlights = listOf(
                "In-app updates can now open Android's install screen.",
            ),
            fixes = listOf(
                "Declared the install-packages permission that Android requires.",
                "If you are on 0.9.27 or 0.9.28, install this version once from the GitHub release page, then in-app updates work again.",
            ),
            fromBundledNotes = true,
        ),
        "0.9.28" to ReleaseSummary(
            versionName = "0.9.28",
            title = "Clearer settings and new navigation",
            summary = "Huni 0.9.28 merges Personalization into Appearance, adds new fonts and navigation styles, and fixes light-mode status bar icons.",
            highlights = listOf(
                "Appearance now groups Theme, Text and Layout in one place.",
                "New fonts: Inter, Manrope and DM Sans, with Fredoka and System Sans kept.",
                "New bottom navigation styles: Dock and Liquid Glass.",
                "Smaller, centred setup loading screen without the wordmark.",
            ),
            fixes = listOf(
                "Dark status bar icons in light mode across all screens.",
                "Ported useful upstream Metrolist fixes.",
            ),
            fromBundledNotes = true,
        ),
        "0.9.26" to ReleaseSummary(
            versionName = "0.9.26",
            title = "A fresh look for Huni",
            summary = "Huni 0.9.26 refreshes the mascot expressions and app icon artwork while keeping the current wordmark and app behavior.",
            highlights = listOf(
                "Seven coordinated mascot poses across the existing Huni states.",
                "Updated adaptive, monochrome, store, and palette-selectable launcher icons.",
                "Current Huni wordmark and brand palette preserved.",
            ),
            fixes = emptyList(),
            fromBundledNotes = true,
        ),
        "0.9.23" to ReleaseSummary(
            versionName = "0.9.23",
            title = "Meet the new Huni",
            summary = "Huni 0.9.23 brings the new Huni bird mascot, a warm charcoal, orange, and cream design system, redesigned screens, and a clearer update prompt.",
            highlights = listOf(
                "New Huni bird mascot with six expressions across the app.",
                "Charcoal, orange, cream, and purple palette with rounded Fredoka headings.",
                "Redesigned Home, Search, Library, Player, Settings, Onboarding, and Login screens.",
                "New branded app icon, adaptive icon, and loading artwork.",
                "Update dialog now shows highlights, fixes, and a changelog button.",
            ),
            fixes = listOf(
                "Made the player Details (More info) flow safe when the menu and sheet change together.",
                "Guarded media info loading and player volume controls against service race conditions.",
            ),
            fromBundledNotes = true,
        ),
    )

    fun bundledFor(versionName: String): ReleaseSummary? =
        bundled[versionName.trim().removePrefix("v")]

    /** Fallback description used when a GitHub release has no body text. */
    fun fallbackDescription(versionName: String): String {
        val cleanVersion = versionName.trim().removePrefix("v")
        return bundledFor(cleanVersion)?.let { summary ->
            buildString {
                appendLine(summary.title)
                appendLine()
                appendLine(summary.summary)
                appendLine()
                summary.highlights.forEach { appendLine("- $it") }
                summary.fixes.forEach { appendLine("- $it") }
            }.trim()
        } ?: "Huni $cleanVersion includes improvements, bug fixes, and stability updates. Open the changelog for the full list of changes."
    }

    /**
     * Build a readable summary from GitHub release markdown.
     * Falls back to the bundled v0.9.23 notes, then to a short generic message.
     */
    fun summarize(
        description: String?,
        versionName: String,
        isKmp: Boolean = false,
    ): ReleaseSummary {
        val cleanVersion = versionName.trim().removePrefix("v")
        val body = description.orEmpty().trim()
        val parsed = if (body.isNotEmpty()) parse(body, cleanVersion, isKmp) else null
        if (parsed != null && (parsed.summary.isNotBlank() || parsed.highlights.isNotEmpty() || parsed.fixes.isNotEmpty())) {
            return parsed
        }
        val bundled = bundledFor(cleanVersion)
        if (bundled != null) return bundled
        return ReleaseSummary(
            versionName = cleanVersion,
            title = if (isKmp) "Huni KMP $cleanVersion is available" else "Huni $cleanVersion is available",
            summary = "A new Huni update is ready with improvements, bug fixes, and stability updates.",
            highlights = emptyList(),
            fixes = emptyList(),
            fromBundledNotes = true,
        )
    }

    private fun parse(body: String, versionName: String, isKmp: Boolean): ReleaseSummary? {
        var title = if (isKmp) "Huni KMP $versionName is available" else "Huni $versionName is available"
        val summaryLines = mutableListOf<String>()
        val highlights = mutableListOf<String>()
        val fixes = mutableListOf<String>()
        val other = mutableListOf<String>()
        var section = ""
        var sawContent = false

        for (raw in body.lineSequence()) {
            val line = raw.trim()
            if (line.isEmpty()) continue
            when {
                line.startsWith("### ") || line.startsWith("## ") -> {
                    section = line.removePrefix("### ").removePrefix("## ").trim().lowercase()
                }
                line.startsWith("# ") -> {
                    val heading = line.removePrefix("# ").trim()
                    if (heading.isNotBlank() && !heading.contains("changelog", ignoreCase = true)) title = heading
                }
                line.startsWith("- ") || line.startsWith("* ") || line.startsWith("• ") -> {
                    sawContent = true
                    val item = cleanBullet(line.removePrefix("- ").removePrefix("* ").removePrefix("• "))
                    if (item.isNotBlank()) {
                        when {
                            section.contains("fix") || section.contains("bug") || section.contains("known issue") -> fixes += item
                            section.contains("new") || section.contains("feature") || section.contains("ui") ||
                                section.contains("design") || section.contains("highlight") || section.contains("improve") -> highlights += item
                            else -> other += item
                        }
                    }
                }
                !line.startsWith("<!--") && !line.startsWith(">") && !line.startsWith("|") -> {
                    val clean = line.replace(Regex("\\*\\*|__|`"), "").trim()
                    if (clean.length > 1) {
                        sawContent = true
                        if (summaryLines.size < 3 && highlights.isEmpty() && fixes.isEmpty() && section.isEmpty()) {
                            summaryLines += clean
                        } else if (section.contains("fix") || section.contains("bug")) {
                            fixes += clean.removePrefix("- ").trim()
                        } else if (clean.length <= 220) {
                            highlights += clean.removePrefix("- ").trim()
                        }
                    }
                }
            }
        }
        if (!sawContent) return null
        val mergedHighlights = (highlights + other).distinct().take(6)
        val summary = summaryLines.joinToString(" ").takeIf { it.isNotBlank() }
            ?: mergedHighlights.firstOrNull()
            ?: "Huni $versionName is ready with the changes below."
        return ReleaseSummary(
            versionName = versionName,
            title = title,
            summary = summary.take(320),
            highlights = mergedHighlights,
            fixes = fixes.distinct().take(6),
            fromBundledNotes = false,
        )
    }

    private fun cleanBullet(text: String): String =
        text.replace(Regex("^[\\p{So}\\p{Sk}\\uFE0F\\u200D]+\\s*"), "")
            .replace(Regex("\\*\\*|__|`"), "")
            .trim()
}
