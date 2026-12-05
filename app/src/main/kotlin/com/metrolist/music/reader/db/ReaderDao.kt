package com.metrolist.music.reader.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ReaderDao {
    @Query("SELECT * FROM reader_books ORDER BY lastReadAt DESC, addedAt DESC")
    fun books(): Flow<List<ReaderBookEntity>>

    @Query("SELECT * FROM reader_books WHERE id = :bookId LIMIT 1")
    fun book(bookId: String): Flow<ReaderBookEntity?>

    @Query("SELECT * FROM reader_books WHERE id = :bookId LIMIT 1")
    suspend fun bookOnce(bookId: String): ReaderBookEntity?

    @Query("SELECT * FROM reader_books WHERE storyId = :storyId ORDER BY lastReadAt DESC, addedAt DESC")
    suspend fun booksForStory(storyId: String): List<ReaderBookEntity>

    @Query("SELECT * FROM reader_books WHERE storyId = :storyId AND chapterUrl = :chapterUrl ORDER BY lastReadAt DESC, addedAt DESC LIMIT 1")
    suspend fun chapterForStory(storyId: String, chapterUrl: String): ReaderBookEntity?

    @Query("SELECT * FROM reader_stories ORDER BY updatedAt DESC")
    fun stories(): Flow<List<ReaderStoryEntity>>

    @Query("SELECT * FROM reader_stories WHERE id = :storyId LIMIT 1")
    suspend fun storyOnce(storyId: String): ReaderStoryEntity?

    @Query("SELECT * FROM reader_story_chapters ORDER BY storyId, sortOrder")
    fun allStoryChapters(): Flow<List<ReaderStoryChapterEntity>>

    @Query("SELECT * FROM reader_story_chapters WHERE storyId = :storyId AND chapterUrl = :chapterUrl LIMIT 1")
    suspend fun storyChapterOnce(storyId: String, chapterUrl: String): ReaderStoryChapterEntity?

    @Query("""
        SELECT c.storyId, c.chapterUrl, c.chapterName, c.chapterNumber, c.dateUpload,
               c.scanlator, c.sortOrder,
               b.id AS localBookId, b.currentPage AS currentPage,
               CASE WHEN b.id IS NULL THEN NULL ELSE
                   (SELECT COUNT(*) FROM reader_pages p WHERE p.bookId = b.id)
               END AS pageCount,
               b.downloadedAt AS downloadedAt, b.lastReadAt AS lastReadAt
        FROM reader_story_chapters c
        LEFT JOIN reader_books b ON b.id = (
            SELECT rb.id FROM reader_books rb
            WHERE rb.storyId = c.storyId AND rb.chapterUrl = c.chapterUrl
            ORDER BY rb.lastReadAt DESC, rb.addedAt DESC LIMIT 1
        )
        WHERE c.storyId = :storyId
        ORDER BY c.sortOrder ASC, c.dateUpload DESC
    """)
    fun chapterCatalog(storyId: String): Flow<List<ReaderChapterWithProgress>>

    @Query("SELECT * FROM reader_pages WHERE bookId = :bookId ORDER BY pageIndex")
    fun pages(bookId: String): Flow<List<ReaderPageEntity>>

    @Query("SELECT * FROM reader_pages WHERE bookId = :bookId ORDER BY pageIndex")
    suspend fun pagesOnce(bookId: String): List<ReaderPageEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBook(book: ReaderBookEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPages(pages: List<ReaderPageEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertStory(story: ReaderStoryEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertStoryChapters(chapters: List<ReaderStoryChapterEntity>)

    @Query("DELETE FROM reader_story_chapters WHERE storyId = :storyId")
    suspend fun deleteStoryChapters(storyId: String)

    @Query("DELETE FROM reader_stories WHERE id = :storyId")
    suspend fun deleteStory(storyId: String)

    @Query("UPDATE reader_books SET currentPage = :page, lastReadAt = MAX(lastReadAt, MAX(:readAt, addedAt + 1)) WHERE id = :bookId")
    suspend fun updateProgress(bookId: String, page: Int, readAt: Long)

    @Query("UPDATE reader_books SET downloadedAt = :downloadedAt WHERE id = :bookId")
    suspend fun markDownloaded(bookId: String, downloadedAt: Long)

    @Query("UPDATE reader_pages SET filePath = :filePath WHERE bookId = :bookId AND pageIndex = :pageIndex")
    suspend fun updatePagePath(bookId: String, pageIndex: Int, filePath: String)

    @Query("DELETE FROM reader_pages WHERE bookId = :bookId")
    suspend fun deletePages(bookId: String)

    @Query("DELETE FROM reader_books WHERE id = :bookId")
    suspend fun deleteBook(bookId: String)
}
