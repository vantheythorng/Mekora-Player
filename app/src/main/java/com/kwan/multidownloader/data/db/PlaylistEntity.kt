package com.kwan.multidownloader.data.db

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/** A playlist. [systemKey] marks a built-in one ([FAVORITES]), which can't be renamed or deleted; null for the user's own. */
@Entity(tableName = "playlists", indices = [Index(value = ["systemKey"], unique = true)])
data class PlaylistEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val systemKey: String? = null,
    val createdAt: Long,
) {
    val isFavorites: Boolean get() = systemKey == FAVORITES

    companion object {
        const val FAVORITES = "favorites"
    }
}

/**
 * A song in a playlist, at most once each. [mediaId] is the player's id ("download:<uuid>" or
 * "device:<MediaStore id>"); the rest is what was known when it was added, so the list still
 * shows when the file can't be found.
 */
@Entity(
    tableName = "playlist_items",
    primaryKeys = ["playlistId", "mediaId"],
    foreignKeys = [
        ForeignKey(entity = PlaylistEntity::class, parentColumns = ["id"], childColumns = ["playlistId"], onDelete = ForeignKey.CASCADE),
    ],
    indices = [Index("mediaId")],
)
data class PlaylistItemEntity(
    val playlistId: Long,
    val mediaId: String,
    val position: Int,
    val addedAt: Long,
    val title: String,
    val artist: String?,
    val uri: String,
    val artworkUri: String?,
    val isVideo: Boolean,
    val mimeType: String?,
    val durationMs: Long?,
)

/** A playlist with its song count and its first song's art, for Home's cards. */
data class PlaylistSummary(
    val id: Long,
    val name: String,
    val systemKey: String?,
    val songCount: Int,
    val coverUri: String?,
    val coverArtworkUri: String?,
    val coverIsVideo: Boolean?,
) {
    val isFavorites: Boolean get() = systemKey == PlaylistEntity.FAVORITES
}
