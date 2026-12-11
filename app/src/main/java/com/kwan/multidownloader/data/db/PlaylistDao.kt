package com.kwan.multidownloader.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface PlaylistDao {
    /** Favorites first, then the user's own, oldest first. */
    @Query(
        "SELECT p.id, p.name, p.systemKey, " +
            "(SELECT COUNT(*) FROM playlist_items i WHERE i.playlistId = p.id) AS songCount, " +
            "(SELECT i.uri FROM playlist_items i WHERE i.playlistId = p.id ORDER BY i.position LIMIT 1) AS coverUri, " +
            "(SELECT i.artworkUri FROM playlist_items i WHERE i.playlistId = p.id ORDER BY i.position LIMIT 1) AS coverArtworkUri, " +
            "(SELECT i.isVideo FROM playlist_items i WHERE i.playlistId = p.id ORDER BY i.position LIMIT 1) AS coverIsVideo " +
            "FROM playlists p ORDER BY (p.systemKey IS NULL), p.createdAt, p.id"
    )
    fun observePlaylists(): Flow<List<PlaylistSummary>>

    @Query("SELECT * FROM playlists WHERE id = :id")
    fun observePlaylist(id: Long): Flow<PlaylistEntity?>

    @Query("SELECT * FROM playlist_items WHERE playlistId = :playlistId ORDER BY position")
    fun observeItems(playlistId: Long): Flow<List<PlaylistItemEntity>>

    @Query(
        "SELECT EXISTS(SELECT 1 FROM playlist_items i JOIN playlists p ON p.id = i.playlistId " +
            "WHERE p.systemKey = :systemKey AND i.mediaId = :mediaId)"
    )
    fun observeIsIn(systemKey: String, mediaId: String): Flow<Boolean>

    @Query("SELECT playlistId FROM playlist_items WHERE mediaId = :mediaId")
    fun observePlaylistIdsContaining(mediaId: String): Flow<List<Long>>

    @Query("SELECT id FROM playlists WHERE systemKey = :systemKey")
    suspend fun idOf(systemKey: String): Long?

    @Query("SELECT name FROM playlists WHERE id = :id")
    suspend fun nameOf(id: Long): String?

    /** -1 when a built-in one with that systemKey already exists. */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertPlaylist(playlist: PlaylistEntity): Long

    @Query("UPDATE playlists SET name = :name WHERE id = :id AND systemKey IS NULL")
    suspend fun rename(id: Long, name: String)

    /** Only the user's own; the songs go with it (cascade), the files stay. */
    @Query("DELETE FROM playlists WHERE id = :id AND systemKey IS NULL")
    suspend fun deletePlaylist(id: Long)

    @Query("SELECT COALESCE(MAX(position), -1) + 1 FROM playlist_items WHERE playlistId = :playlistId")
    suspend fun nextPosition(playlistId: Long): Int

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertItem(item: PlaylistItemEntity): Long

    /** Adds to the end; already there, it stays where it is. */
    @Transaction
    suspend fun addItem(item: PlaylistItemEntity) {
        insertItem(item.copy(position = nextPosition(item.playlistId)))
    }

    @Query("DELETE FROM playlist_items WHERE playlistId = :playlistId AND mediaId = :mediaId")
    suspend fun removeItem(playlistId: Long, mediaId: String)

    /** For a deleted download: out of every playlist. */
    @Query("DELETE FROM playlist_items WHERE mediaId = :mediaId")
    suspend fun removeFromAll(mediaId: String)

    @Query("UPDATE playlist_items SET position = :position WHERE playlistId = :playlistId AND mediaId = :mediaId")
    suspend fun setPosition(playlistId: Long, mediaId: String, position: Int)

    /** After a drag: [mediaIds] in their new order. */
    @Transaction
    suspend fun setOrder(playlistId: Long, mediaIds: List<String>) {
        mediaIds.forEachIndexed { position, mediaId -> setPosition(playlistId, mediaId, position) }
    }
}
