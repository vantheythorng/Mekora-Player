package com.kwan.multidownloader.data

import android.content.Context
import com.kwan.multidownloader.R
import com.kwan.multidownloader.data.db.PlaylistDao
import com.kwan.multidownloader.data.db.PlaylistEntity
import com.kwan.multidownloader.data.db.PlaylistItemEntity
import com.kwan.multidownloader.data.db.PlaylistSummary
import com.kwan.multidownloader.data.device.DeviceMediaRepository
import com.kwan.multidownloader.playback.PlayableMedia
import com.kwan.multidownloader.playback.toPlayable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** A song in a playlist; an [available] one can be played, the others can't be found right now. */
data class PlaylistSong(val media: PlayableMedia, val available: Boolean)

/**
 * Favorites and the user's playlists. Anything the player plays can go in one, downloads and
 * phone files alike; taking a song out, or deleting a playlist, never touches the file.
 */
class PlaylistRepository(
    private val context: Context,
    private val dao: PlaylistDao,
    private val downloads: DownloadRepository,
    private val device: DeviceMediaRepository,
) {
    private val favoritesLock = Mutex()

    /** Favorites first (made on first use), then the user's own. */
    fun observePlaylists(): Flow<List<PlaylistSummary>> = dao.observePlaylists().onStart { favoritesId() }

    /** Null once deleted. */
    fun observePlaylist(id: Long): Flow<PlaylistEntity?> = dao.observePlaylist(id)

    /**
     * A playlist's songs in order, as they are now: a download with its current title and
     * thumbnail, a phone file as MediaStore lists it. One that can't be found (deleted, or the
     * phone-media permission is off) stays, as it was saved, marked unavailable.
     */
    fun observeSongs(playlistId: Long): Flow<List<PlaylistSong>> =
        combine(dao.observeItems(playlistId), downloads.observeAll(), device.observeTracks()) { items, all, tracks ->
            val byDownloadId = all.associateBy { it.id }
            val byTrackId = tracks.associateBy { it.id }
            items.map { item ->
                val saved = item.toPlayable()
                val now = saved.downloadId?.let { id -> byDownloadId[id]?.toPlayable() }
                    ?: saved.deviceId?.let { id -> byTrackId[id] }?.let { track ->
                        saved.copy(uri = track.uri, title = track.title, artist = track.artist, mimeType = track.mimeType, durationMs = track.durationMs)
                    }
                PlaylistSong(now ?: saved, available = now != null)
            }
        }

    fun observeIsFavorite(mediaId: String): Flow<Boolean> = dao.observeIsIn(PlaylistEntity.FAVORITES, mediaId)

    fun observePlaylistIdsContaining(mediaId: String): Flow<List<Long>> = dao.observePlaylistIdsContaining(mediaId)

    /** Adds [media] to Favorites, or takes it out; returns whether it's a favorite now. */
    suspend fun toggleFavorite(media: PlayableMedia, isFavorite: Boolean): Boolean {
        val id = favoritesId()
        if (isFavorite) dao.removeItem(id, media.id) else addTo(id, media)
        return !isFavorite
    }

    /** A new, empty playlist; returns its id. */
    suspend fun create(name: String): Long =
        dao.insertPlaylist(PlaylistEntity(name = name.trim(), createdAt = System.currentTimeMillis()))

    suspend fun addTo(playlistId: Long, media: PlayableMedia) = dao.addItem(media.toItem(playlistId))

    suspend fun removeFrom(playlistId: Long, mediaId: String) = dao.removeItem(playlistId, mediaId)

    suspend fun rename(playlistId: Long, name: String) = dao.rename(playlistId, name.trim())

    suspend fun delete(playlistId: Long) = dao.deletePlaylist(playlistId)

    /** After a drag: the songs' media ids in their new order. */
    suspend fun setOrder(playlistId: Long, mediaIds: List<String>) = dao.setOrder(playlistId, mediaIds)

    suspend fun nameOf(playlistId: Long): String? = dao.nameOf(playlistId)

    private suspend fun favoritesId(): Long = favoritesLock.withLock {
        dao.idOf(PlaylistEntity.FAVORITES) ?: dao.insertPlaylist(
            PlaylistEntity(
                name = context.getString(R.string.playlist_favorites),
                systemKey = PlaylistEntity.FAVORITES,
                createdAt = System.currentTimeMillis(),
            ),
        ).takeIf { it > 0 } ?: checkNotNull(dao.idOf(PlaylistEntity.FAVORITES))
    }

    private fun PlayableMedia.toItem(playlistId: Long) = PlaylistItemEntity(
        playlistId = playlistId,
        mediaId = id,
        position = 0, // set by addItem
        addedAt = System.currentTimeMillis(),
        title = title,
        artist = artist,
        uri = uri,
        artworkUri = artworkUri,
        isVideo = isVideo,
        mimeType = mimeType,
        durationMs = durationMs,
    )

    private fun PlaylistItemEntity.toPlayable() = PlayableMedia(
        id = mediaId,
        uri = uri,
        title = title,
        artist = artist,
        artworkUri = artworkUri,
        isVideo = isVideo,
        mimeType = mimeType,
        durationMs = durationMs,
    )
}
