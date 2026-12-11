package com.kwan.multidownloader.data.db

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/** In-memory database, so the app's real playlists are never touched. */
@RunWith(AndroidJUnit4::class)
class PlaylistDaoTest {
    private lateinit var db: AppDatabase
    private lateinit var dao: PlaylistDao

    @Before fun setUp() {
        db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), AppDatabase::class.java).build()
        dao = db.playlistDao()
    }

    @After fun tearDown() = db.close()

    private fun item(playlistId: Long, mediaId: String) = PlaylistItemEntity(
        playlistId = playlistId, mediaId = mediaId, position = 0, addedAt = 0, title = mediaId, artist = null,
        uri = "content://media/external/audio/media/1", artworkUri = null, isVideo = false, mimeType = "audio/mpeg", durationMs = null,
    )

    private suspend fun playlist(name: String, systemKey: String? = null, createdAt: Long = 0) =
        dao.insertPlaylist(PlaylistEntity(name = name, systemKey = systemKey, createdAt = createdAt))

    private suspend fun order(playlistId: Long) = dao.observeItems(playlistId).first().map { it.mediaId }

    @Test fun adding_twice_keeps_one_row() = runBlocking {
        val id = playlist("Gym")
        dao.addItem(item(id, "download:a"))
        dao.addItem(item(id, "download:a"))
        assertEquals(listOf("download:a"), order(id))
    }

    @Test fun positions_go_up_as_items_are_added() = runBlocking {
        val id = playlist("Gym")
        dao.addItem(item(id, "download:a"))
        dao.addItem(item(id, "device:2"))
        dao.addItem(item(id, "download:c"))
        assertEquals(listOf(0, 1, 2), dao.observeItems(id).first().map { it.position })
    }

    @Test fun set_order_rewrites_positions() = runBlocking {
        val id = playlist("Gym")
        listOf("a", "b", "c").forEach { dao.addItem(item(id, it)) }
        dao.setOrder(id, listOf("c", "a", "b"))
        assertEquals(listOf("c", "a", "b"), order(id))
    }

    @Test fun deleting_a_playlist_removes_its_items() = runBlocking {
        val id = playlist("Gym")
        dao.addItem(item(id, "a"))
        dao.deletePlaylist(id)
        assertEquals(emptyList<String>(), order(id))
        assertTrue(dao.observePlaylists().first().isEmpty())
    }

    @Test fun favorites_cannot_be_renamed_or_deleted() = runBlocking {
        val id = playlist("Favorites", systemKey = PlaylistEntity.FAVORITES)
        dao.rename(id, "Other")
        dao.deletePlaylist(id)
        assertEquals(listOf("Favorites"), dao.observePlaylists().first().map { it.name })
        // A second built-in Favorites is refused.
        assertEquals(-1L, playlist("Again", systemKey = PlaylistEntity.FAVORITES))
    }

    @Test fun remove_from_all_takes_a_song_out_of_every_playlist() = runBlocking {
        val gym = playlist("Gym")
        val run = playlist("Run")
        dao.addItem(item(gym, "download:a"))
        dao.addItem(item(run, "download:a"))
        dao.addItem(item(run, "download:b"))
        dao.removeFromAll("download:a")
        assertEquals(emptyList<String>(), order(gym))
        assertEquals(listOf("download:b"), order(run))
    }

    @Test fun summaries_list_favorites_first_with_counts_and_cover() = runBlocking {
        val gym = playlist("Gym", createdAt = 1)
        val favorites = playlist("Favorites", systemKey = PlaylistEntity.FAVORITES, createdAt = 2)
        dao.addItem(item(gym, "download:a").copy(artworkUri = "https://i.ytimg.com/a.jpg"))
        dao.addItem(item(gym, "download:b"))
        val summaries = dao.observePlaylists().first()
        assertEquals(listOf(favorites, gym), summaries.map { it.id })
        assertEquals(listOf(0, 2), summaries.map { it.songCount })
        assertEquals("https://i.ytimg.com/a.jpg", summaries[1].coverArtworkUri)
        assertTrue(dao.observePlaylistIdsContaining("download:a").first() == listOf(gym))
        assertFalse(dao.observeIsIn(PlaylistEntity.FAVORITES, "download:a").first())
    }
}
