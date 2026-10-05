/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.music.playback.queues

import androidx.media3.common.MediaItem
import com.metrolist.music.extensions.metadata
import com.metrolist.music.models.MediaMetadata

interface Queue {
    val preloadItem: MediaMetadata?

    suspend fun getInitialStatus(): Status

    /**
     * Returns the full list of items for the whole source (e.g. entire playlist)
     * with [Status.mediaItemIndex] set to the desired start position.
     * Use this when shuffle is enabled so the player can shuffle all items, not just a window.
     * Default returns null (queue does not support full-list shuffle).
     */
    suspend fun getFullStatus(): Status? = null

    fun hasNextPage(): Boolean

    suspend fun nextPage(): List<MediaItem>

    /**
     * Shuffle all tracks that haven't been resolved yet.
     * For queues backed by a paginated API, this fetches all remaining
     * pages first so the shuffle covers the entire source list.
     * Default no-op for queues that don't support source-level shuffle.
     */
    suspend fun shuffleRemainingTracks() {}

    data class Status(
        val title: String?,
        val items: List<MediaItem>,
        val mediaItemIndex: Int,
        val position: Long = 0L,
    ) {
        fun filterExplicit(enabled: Boolean = true) =
            if (enabled) filterItems { it.metadata?.explicit != true } else this

        fun filterVideoSongs(disableVideos: Boolean = false) =
            if (disableVideos) filterItems { it.metadata?.isVideoSong != true } else this

        // Keeps mediaItemIndex on the same song; if that song is removed, starts at the next kept one.
        private fun filterItems(keep: (MediaItem) -> Boolean): Status {
            val filtered = items.filter(keep)
            if (filtered.size == items.size) return this
            val start = items.getOrNull(mediaItemIndex)
            val keptBefore = items.take(mediaItemIndex.coerceAtLeast(0)).count(keep)
            return copy(
                items = filtered,
                mediaItemIndex = keptBefore.coerceAtMost((filtered.size - 1).coerceAtLeast(0)),
                position = if (start != null && keep(start)) position else 0L,
            )
        }
    }
}

fun List<MediaItem>.filterExplicit(enabled: Boolean = true) =
    if (enabled) {
        filterNot {
            it.metadata?.explicit == true
        }
    } else {
        this
    }

fun List<MediaItem>.filterVideoSongs(disableVideos: Boolean = false) =
    if (disableVideos) {
        filterNot { it.metadata?.isVideoSong == true }
    } else {
        this
    }
