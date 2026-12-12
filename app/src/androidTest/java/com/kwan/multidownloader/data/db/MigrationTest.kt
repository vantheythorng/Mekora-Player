package com.kwan.multidownloader.data.db

import androidx.room.testing.MigrationTestHelper
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Older databases must open as the newest version with every row kept. Uses its own test DB file. */
@RunWith(AndroidJUnit4::class)
class MigrationTest {
    @get:Rule
    val helper = MigrationTestHelper(InstrumentationRegistry.getInstrumentation(), AppDatabase::class.java)

    @Test fun v1_to_v2_keeps_rows_and_adds_error_kind() {
        helper.createDatabase(TEST_DB, 1).use { db ->
            db.execSQL(
                "INSERT INTO downloads (id, sourceUrl, platform, title, type, quality, status, progress, error, createdAt) " +
                    "VALUES ('a', 'https://youtu.be/a', 'YOUTUBE', 'Song', 'AUDIO_MP3', '192k', 'FAILED', 0, 'Private video', 1)"
            )
        }
        helper.runMigrationsAndValidate(TEST_DB, 2, true).use { db ->
            db.query("SELECT title, error, errorKind FROM downloads WHERE id = 'a'").use { c ->
                assertTrue(c.moveToFirst())
                assertEquals("Song", c.getString(0))
                assertEquals("Private video", c.getString(1))
                assertTrue(c.isNull(2))
            }
        }
    }

    @Test fun v2_to_v3_keeps_downloads_and_adds_playlist_tables() {
        helper.createDatabase(TEST_DB, 2).use { db ->
            db.execSQL(
                "INSERT INTO downloads (id, sourceUrl, platform, title, type, quality, status, progress, createdAt) " +
                    "VALUES ('b', 'https://youtu.be/b', 'YOUTUBE', 'Kept', 'AUDIO_MP3', '192k', 'DONE', 100, 1)"
            )
        }
        helper.runMigrationsAndValidate(TEST_DB, 3, true).use { db ->
            db.query("SELECT title FROM downloads WHERE id = 'b'").use { c ->
                assertTrue(c.moveToFirst())
                assertEquals("Kept", c.getString(0))
            }
            db.query("SELECT COUNT(*) FROM playlists").use { c ->
                assertTrue(c.moveToFirst())
                assertEquals(0, c.getInt(0))
            }
            db.query("SELECT COUNT(*) FROM playlist_items").use { c ->
                assertTrue(c.moveToFirst())
                assertEquals(0, c.getInt(0))
            }
        }
    }

    @Test fun v3_to_v4_keeps_playlists_and_adds_recent_plays() {
        helper.createDatabase(TEST_DB, 3).use { db ->
            db.execSQL("INSERT INTO playlists (id, name, systemKey, createdAt) VALUES (1, 'Mine', NULL, 1)")
        }
        helper.runMigrationsAndValidate(TEST_DB, 4, true).use { db ->
            db.query("SELECT name FROM playlists WHERE id = 1").use { c ->
                assertTrue(c.moveToFirst())
                assertEquals("Mine", c.getString(0))
            }
            db.query("SELECT COUNT(*) FROM recent_plays").use { c ->
                assertTrue(c.moveToFirst())
                assertEquals(0, c.getInt(0))
            }
        }
    }

    private companion object {
        const val TEST_DB = "migration-test"
    }
}
