package com.metrolist.music.reader.db

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [ReaderBookEntity::class, ReaderPageEntity::class, ReaderStoryEntity::class, ReaderStoryChapterEntity::class],
    version = 4,
    exportSchema = false,
)
abstract class ReaderDatabase : RoomDatabase() {
    abstract fun readerDao(): ReaderDao

    companion object {
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE reader_books ADD COLUMN referer TEXT")
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE reader_books ADD COLUMN storyId TEXT")
                db.execSQL("ALTER TABLE reader_books ADD COLUMN storyTitle TEXT")
                db.execSQL("ALTER TABLE reader_books ADD COLUMN chapterUrl TEXT")
                db.execSQL("ALTER TABLE reader_books ADD COLUMN chapterName TEXT")
                db.execSQL("ALTER TABLE reader_books ADD COLUMN mangaUrl TEXT")
                db.execSQL("ALTER TABLE reader_books ADD COLUMN sourcePackage TEXT")
                db.execSQL("ALTER TABLE reader_books ADD COLUMN sourceId INTEGER")
                db.execSQL("ALTER TABLE reader_books ADD COLUMN coverUrl TEXT")
                db.execSQL("ALTER TABLE reader_books ADD COLUMN lastReadAt INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE reader_books ADD COLUMN downloadedAt INTEGER")
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """CREATE TABLE IF NOT EXISTS reader_stories (
                        id TEXT NOT NULL PRIMARY KEY,
                        title TEXT NOT NULL,
                        sourceName TEXT NOT NULL,
                        sourcePackage TEXT,
                        sourceId INTEGER,
                        mangaUrl TEXT,
                        coverUrl TEXT,
                        referer TEXT,
                        author TEXT,
                        description TEXT,
                        updatedAt INTEGER NOT NULL
                    )""".trimIndent(),
                )
                db.execSQL(
                    """CREATE TABLE IF NOT EXISTS reader_story_chapters (
                        storyId TEXT NOT NULL,
                        chapterUrl TEXT NOT NULL,
                        chapterName TEXT NOT NULL,
                        chapterNumber REAL NOT NULL,
                        dateUpload INTEGER NOT NULL,
                        scanlator TEXT,
                        sortOrder INTEGER NOT NULL,
                        fetchedAt INTEGER NOT NULL,
                        PRIMARY KEY(storyId, chapterUrl)
                    )""".trimIndent(),
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_reader_story_chapters_storyId ON reader_story_chapters(storyId)")
                db.execSQL(
                    """INSERT OR IGNORE INTO reader_stories
                        (id, title, sourceName, sourcePackage, sourceId, mangaUrl, coverUrl, referer, author, description, updatedAt)
                        SELECT storyId, COALESCE(storyTitle, title), sourceName, sourcePackage, sourceId, mangaUrl, coverUrl,
                               referer, NULL, NULL, MAX(lastReadAt)
                        FROM reader_books
                        WHERE storyId IS NOT NULL AND TRIM(storyId) != ''
                        GROUP BY storyId""".trimIndent(),
                )
                db.execSQL(
                    """INSERT OR IGNORE INTO reader_story_chapters
                        (storyId, chapterUrl, chapterName, chapterNumber, dateUpload, scanlator, sortOrder, fetchedAt)
                        SELECT storyId, chapterUrl, COALESCE(chapterName, title), -1.0, addedAt, NULL, 0, addedAt
                        FROM reader_books
                        WHERE storyId IS NOT NULL AND TRIM(storyId) != ''
                          AND chapterUrl IS NOT NULL AND TRIM(chapterUrl) != ''""".trimIndent(),
                )
            }
        }
    }
}
