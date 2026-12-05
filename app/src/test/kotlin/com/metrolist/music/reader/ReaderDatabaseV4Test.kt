package com.metrolist.music.reader

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.metrolist.music.reader.db.ReaderBookEntity
import com.metrolist.music.reader.db.ReaderDatabase
import com.metrolist.music.reader.db.ReaderPageEntity
import com.metrolist.music.reader.db.ReaderStoryChapterEntity
import com.metrolist.music.reader.db.ReaderStoryEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class ReaderDatabaseV4Test {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private lateinit var database: ReaderDatabase

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(context, ReaderDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun tearDown() {
        if (::database.isInitialized) database.close()
    }

    @Test
    fun `catalog returns every chapter and joins independent page progress`() = runBlocking {
        val dao = database.readerDao()
        dao.upsertStory(ReaderStoryEntity(id = STORY_ID, title = "Story", sourceName = "Source"))
        dao.upsertStoryChapters(
            listOf(
                ReaderStoryChapterEntity(STORY_ID, "chapter-1", "Chapter 1", sortOrder = 0),
                ReaderStoryChapterEntity(STORY_ID, "chapter-2", "Chapter 2", sortOrder = 1),
                ReaderStoryChapterEntity(STORY_ID, "chapter-3", "Chapter 3", sortOrder = 2),
            ),
        )
        dao.insertBook(
            ReaderBookEntity(
                id = "book-1", title = "Story — Chapter 1", sourceName = "Source",
                storyId = STORY_ID, chapterUrl = "chapter-1", chapterName = "Chapter 1", currentPage = 2,
            ),
        )
        dao.insertPages(listOf(ReaderPageEntity("book-1", 0, "https://example.test/1"), ReaderPageEntity("book-1", 1, "https://example.test/2"), ReaderPageEntity("book-1", 2, "https://example.test/3")))
        dao.insertBook(
            ReaderBookEntity(
                id = "book-2", title = "Story — Chapter 2", sourceName = "Source",
                storyId = STORY_ID, chapterUrl = "chapter-2", chapterName = "Chapter 2", currentPage = 1,
            ),
        )
        dao.insertPages(listOf(ReaderPageEntity("book-2", 0, "https://example.test/4"), ReaderPageEntity("book-2", 1, "https://example.test/5"), ReaderPageEntity("book-2", 2, "https://example.test/6"), ReaderPageEntity("book-2", 3, "https://example.test/7")))

        val chapters = dao.chapterCatalog(STORY_ID).first()

        assertEquals(listOf("chapter-1", "chapter-2", "chapter-3"), chapters.map { it.chapterUrl })
        assertEquals("book-1", chapters.first().localBookId)
        assertEquals(2, chapters.first().currentPage)
        assertEquals(3, chapters.first().pageCount)
        assertEquals("book-2", chapters[1].localBookId)
        assertEquals(1, chapters[1].currentPage)
        assertEquals(4, chapters[1].pageCount)
        assertNull(chapters.last().localBookId)
        assertNull(chapters.last().currentPage)
    }

    @Test
    fun `v3 migration preserves books pages and per-chapter progress while backfilling catalog`() = runBlocking {
        database.close()
        val oldFile = context.getDatabasePath("reader-v3-migration-test.db")
        oldFile.parentFile?.mkdirs()
        oldFile.delete()
        createVersion3Database(oldFile)

        database = Room.databaseBuilder(context, ReaderDatabase::class.java, oldFile.name)
            .addMigrations(ReaderDatabase.MIGRATION_3_4)
            .allowMainThreadQueries()
            .build()

        val dao = database.readerDao()
        val book = dao.bookOnce("legacy-book")
        assertNotNull(book)
        assertEquals(3, book?.currentPage)
        assertEquals("legacy-story", book?.storyId)
        assertEquals(1, dao.pagesOnce("legacy-book").size)
        assertEquals("Legacy Manga", dao.storyOnce("legacy-story")?.title)
        val migratedChapters = dao.chapterCatalog("legacy-story").first()
        assertEquals(listOf("legacy-chapter"), migratedChapters.map { it.chapterUrl })
        assertEquals("legacy-book", migratedChapters.single().localBookId)
        assertEquals(3, migratedChapters.single().currentPage)
        database.close()
        oldFile.delete()
        Unit
    }

    private fun createVersion3Database(file: File) {
        SQLiteDatabase.openOrCreateDatabase(file, null).use { db ->
            db.execSQL(
                """CREATE TABLE reader_books (
                    id TEXT NOT NULL PRIMARY KEY,
                    title TEXT NOT NULL,
                    sourceName TEXT NOT NULL,
                    referer TEXT,
                    addedAt INTEGER NOT NULL,
                    currentPage INTEGER NOT NULL,
                    storyId TEXT,
                    storyTitle TEXT,
                    chapterUrl TEXT,
                    chapterName TEXT,
                    mangaUrl TEXT,
                    sourcePackage TEXT,
                    sourceId INTEGER,
                    coverUrl TEXT,
                    lastReadAt INTEGER NOT NULL DEFAULT 0,
                    downloadedAt INTEGER
                )""",
            )
            db.execSQL(
                """CREATE TABLE reader_pages (
                    bookId TEXT NOT NULL,
                    pageIndex INTEGER NOT NULL,
                    filePath TEXT NOT NULL,
                    PRIMARY KEY(bookId, pageIndex)
                )""",
            )
            db.execSQL(
                """INSERT INTO reader_books
                    (id, title, sourceName, referer, addedAt, currentPage, storyId, storyTitle, chapterUrl, chapterName,
                     mangaUrl, sourcePackage, sourceId, coverUrl, lastReadAt, downloadedAt)
                    VALUES ('legacy-book', 'Legacy Manga — Chapter One', 'Legacy Source', 'https://example.test',
                            100, 3, 'legacy-story', 'Legacy Manga', 'legacy-chapter', 'Chapter One',
                            'https://example.test/manga', 'pkg.legacy', 12, 'https://example.test/cover.jpg', 200, NULL)""",
            )
            db.execSQL("INSERT INTO reader_pages (bookId, pageIndex, filePath) VALUES ('legacy-book', 0, 'https://example.test/page.jpg')")
            db.version = 3
        }
    }

    private companion object {
        const val STORY_ID = "test.source:1:https://example.test/story"
    }
}
