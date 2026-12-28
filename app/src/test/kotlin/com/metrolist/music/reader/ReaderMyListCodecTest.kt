package com.metrolist.music.reader

import com.metrolist.music.constants.NavigationBarStyle
import com.metrolist.music.constants.NavigationDefaults
import com.metrolist.music.reader.ui.collectReaderGenres
import com.metrolist.music.reader.ui.filterReaderMangas
import com.metrolist.music.reader.ui.plainReaderText
import com.metrolist.music.reader.ui.readerStatusLabel
import com.metrolist.music.reader.ui.resolveReaderUrl
import com.metrolist.music.reader.ui.splitReaderGenres
import com.metrolist.music.reader.ui.sourceLogoUrl
import eu.kanade.tachiyomi.source.model.SManga
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ReaderMyListCodecTest {
    @Test fun myListRoundTripKeepsSpecialCharacters() {
        val entries = listOf(
            ReaderMyListEntry(
                storyId = "pkg:1:https://example.com/manga?a=1",
                packageName = "pkg",
                sourceId = 1,
                mangaUrl = "https://example.com/manga?a=1",
                title = "A title\twith\ttabs and\nnewlines",
                coverUrl = "https://example.com/cover.jpg",
                referer = "https://example.com",
                author = "Author & Co",
                genres = "Action, Comedy",
            ),
            ReaderMyListEntry(
                storyId = "pkg:1:https://example.com/other",
                packageName = "pkg",
                sourceId = 1,
                mangaUrl = "https://example.com/other",
                title = "Other",
            ),
        )
        val decoded = ReaderMyListCodec.decode(ReaderMyListCodec.encode(entries))
        assertEquals(entries.sortedBy { it.storyId }, decoded)
    }

    @Test fun myListDecodeSkipsBadLines() {
        assertTrue(ReaderMyListCodec.decode(null).isEmpty())
        assertTrue(ReaderMyListCodec.decode("").isEmpty())
        assertTrue(ReaderMyListCodec.decode("bad\nstill\tbad").isEmpty())
    }

    @Test fun urlsResolveRelativePaths() {
        assertEquals("https://example.com/manga/one", resolveReaderUrl("https://example.com", "/manga/one"))
        assertEquals("https://example.com/manga/one", resolveReaderUrl("https://example.com/", "manga/one"))
        assertEquals("https://other.test/x", resolveReaderUrl("https://example.com", "https://other.test/x"))
        assertNull(resolveReaderUrl(null, "/manga/one"))
        assertNull(resolveReaderUrl("https://example.com", " "))
    }

    @Test fun genresSplitAndFilter() {
        assertEquals(listOf("Action", "comedy", "Drama"), splitReaderGenres("Action, comedy / ACTION; Drama|"))
        val one = SManga.create().apply { title = "One"; genre = "Action, Comedy" }
        val two = SManga.create().apply { title = "Two"; genre = "Drama" }
        assertEquals(listOf("Action", "Comedy", "Drama"), collectReaderGenres(listOf(one, two)))
        assertEquals(listOf(one), filterReaderMangas(listOf(one, two), "comedy"))
        assertEquals(listOf(one, two), filterReaderMangas(listOf(one, two), null))
    }

    @Test fun displayHelpersAreSafe() {
        assertEquals("Example", plainReaderText("<p>Example</p>"))
        assertEquals("Line 1\nLine 2", plainReaderText("Line 1<br/>Line 2"))
        assertEquals("Ongoing", readerStatusLabel(1))
        assertEquals("Unknown", readerStatusLabel(99))
        assertEquals("https://example.com/favicon.ico", sourceLogoUrl("https://example.com/manga/one"))
        assertNull(sourceLogoUrl("not a url"))
    }

    @Test fun oldClassicNavigationMovesToDock() {
        assertEquals(NavigationBarStyle.DOCK, NavigationBarStyle.fromId("classic"))
        assertEquals(NavigationBarStyle.DOCK, NavigationBarStyle.fromId(null))
        assertEquals(NavigationBarStyle.LIQUID, NavigationBarStyle.fromId("liquid"))
        assertEquals("dock", NavigationDefaults.STYLE)
    }
}
