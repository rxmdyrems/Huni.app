package com.metrolist.music.reader

import java.net.URLDecoder
import java.net.URLEncoder

/** A title saved to the Reader's local My List. Kept in settings storage, not a new server. */
data class ReaderMyListEntry(
    val storyId: String,
    val packageName: String,
    val sourceId: Long,
    val mangaUrl: String,
    val title: String,
    val coverUrl: String? = null,
    val referer: String? = null,
    val author: String? = null,
    val genres: String? = null,
)

/**
 * Line-based storage for My List. Each line is one entry with URL-encoded tab-separated
 * fields. URL encoding keeps titles, tabs and newlines safe without a JSON dependency.
 */
object ReaderMyListCodec {
    private const val FIELD_SEPARATOR = "\t"
    private const val ENTRY_SEPARATOR = "\n"
    private const val FIELD_COUNT = 9

    fun encode(entries: Collection<ReaderMyListEntry>): String =
        entries
            .sortedBy { it.storyId }
            .joinToString(ENTRY_SEPARATOR) { entry ->
                listOf(
                    entry.storyId,
                    entry.packageName,
                    entry.sourceId.toString(),
                    entry.mangaUrl,
                    entry.title,
                    entry.coverUrl.orEmpty(),
                    entry.referer.orEmpty(),
                    entry.author.orEmpty(),
                    entry.genres.orEmpty(),
                ).joinToString(FIELD_SEPARATOR) { encodeField(it) }
            }

    fun decode(raw: String?): List<ReaderMyListEntry> {
        if (raw.isNullOrBlank()) return emptyList()
        return raw.split(ENTRY_SEPARATOR).mapNotNull { line ->
            val fields = line.split(FIELD_SEPARATOR).map(::decodeField)
            if (fields.size < FIELD_COUNT) return@mapNotNull null
            val sourceId = fields[2].toLongOrNull() ?: return@mapNotNull null
            if (fields[0].isBlank() || fields[3].isBlank()) return@mapNotNull null
            ReaderMyListEntry(
                storyId = fields[0],
                packageName = fields[1],
                sourceId = sourceId,
                mangaUrl = fields[3],
                title = fields[4],
                coverUrl = fields[5].takeIf(String::isNotBlank),
                referer = fields[6].takeIf(String::isNotBlank),
                author = fields[7].takeIf(String::isNotBlank),
                genres = fields[8].takeIf(String::isNotBlank),
            )
        }
    }

    private fun encodeField(value: String): String = URLEncoder.encode(value, Charsets.UTF_8.name())

    private fun decodeField(value: String): String =
        runCatching { URLDecoder.decode(value, Charsets.UTF_8.name()) }.getOrDefault(value)
}
