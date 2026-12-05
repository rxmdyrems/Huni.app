package com.metrolist.music.reader.db

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "reader_books")
data class ReaderBookEntity(
    @PrimaryKey val id: String,
    val title: String,
    val sourceName: String,
    val referer: String? = null,
    val addedAt: Long = System.currentTimeMillis(),
    val currentPage: Int = 0,
    val storyId: String? = null,
    val storyTitle: String? = null,
    val chapterUrl: String? = null,
    val chapterName: String? = null,
    val mangaUrl: String? = null,
    val sourcePackage: String? = null,
    val sourceId: Long? = null,
    val coverUrl: String? = null,
    @ColumnInfo(defaultValue = "0") val lastReadAt: Long = addedAt,
    val downloadedAt: Long? = null,
)

@Entity(tableName = "reader_pages", primaryKeys = ["bookId", "pageIndex"])
data class ReaderPageEntity(
    val bookId: String,
    val pageIndex: Int,
    val filePath: String,
)

@Entity(tableName = "reader_stories")
data class ReaderStoryEntity(
    @PrimaryKey val id: String,
    val title: String,
    val sourceName: String,
    val sourcePackage: String? = null,
    val sourceId: Long? = null,
    val mangaUrl: String? = null,
    val coverUrl: String? = null,
    val referer: String? = null,
    val author: String? = null,
    val description: String? = null,
    val updatedAt: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "reader_story_chapters",
    primaryKeys = ["storyId", "chapterUrl"],
    indices = [Index(value = ["storyId"])],
)
data class ReaderStoryChapterEntity(
    val storyId: String,
    val chapterUrl: String,
    val chapterName: String,
    val chapterNumber: Float = -1f,
    val dateUpload: Long = 0L,
    val scanlator: String? = null,
    val sortOrder: Int = 0,
    val fetchedAt: Long = System.currentTimeMillis(),
)

/** Catalog row enriched with progress from the matching imported chapter, if present. */
data class ReaderChapterWithProgress(
    val storyId: String,
    val chapterUrl: String,
    val chapterName: String,
    val chapterNumber: Float,
    val dateUpload: Long,
    val scanlator: String?,
    val sortOrder: Int,
    val localBookId: String?,
    val currentPage: Int?,
    val pageCount: Int?,
    val downloadedAt: Long?,
    val lastReadAt: Long?,
)
