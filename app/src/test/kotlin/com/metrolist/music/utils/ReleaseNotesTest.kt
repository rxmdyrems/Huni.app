package com.metrolist.music.utils

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ReleaseNotesTest {
    @Test
    fun parsesGitHubStyleReleaseNotes() {
        val body = """
            # Huni 0.9.24 — Faster library
            A small update that makes the library faster and fixes lyrics.

            ### ✨ New
            - Added smart offline downloads
            ### 🐛 Fixes
            - Fixed lyrics offset drift
        """.trimIndent()

        val summary = ReleaseNotes.summarize(body, "0.9.24")

        assertEquals("Huni 0.9.24 — Faster library", summary.title)
        assertTrue(summary.summary.contains("library faster"))
        assertTrue(summary.highlights.any { it.contains("offline downloads") })
        assertTrue(summary.fixes.any { it.contains("lyrics offset") })
        assertFalse(summary.fromBundledNotes)
    }

    @Test
    fun fallsBackToBundledNotesWhenBodyMissing() {
        val summary = ReleaseNotes.summarize("   ", "0.9.23")

        assertTrue(summary.fromBundledNotes)
        assertTrue(summary.summary.isNotBlank())
        assertTrue(summary.highlights.isNotEmpty())
        assertTrue(summary.fixes.isNotEmpty())
    }

    @Test
    fun fallsBackToGenericSummaryForUnknownVersion() {
        val summary = ReleaseNotes.summarize(null, "1.0.0")

        assertTrue(summary.summary.isNotBlank())
        assertTrue(summary.title.contains("1.0.0"))
    }

    @Test
    fun fallbackDescriptionIsNeverBlank() {
        assertTrue(ReleaseNotes.fallbackDescription("0.9.23").contains("mascot", ignoreCase = true))
        assertTrue(ReleaseNotes.fallbackDescription("9.9.9").isNotBlank())
    }
}
