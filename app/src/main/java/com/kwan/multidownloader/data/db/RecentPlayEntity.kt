package com.kwan.multidownloader.data.db

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

/**
 * A song the player played, once each: [playedAt] is the last time it started. [mediaId] is the
 * player's id ("download:<uuid>" or "device:<MediaStore id>"); the rest is what the player knew,
 * so a phone file can be played again from here.
 */
@Entity(tableName = "recent_plays", indices = [Index("playedAt")])
data class RecentPlayEntity(
    @PrimaryKey val mediaId: String,
    val playedAt: Long,
    val title: String,
    val artist: String?,
    val uri: String,
    val artworkUri: String?,
    val isVideo: Boolean,
    val mimeType: String?,
    val durationMs: Long?,
)

@Dao
interface RecentPlayDao {
    /** Newest first. */
    @Query("SELECT * FROM recent_plays ORDER BY playedAt DESC LIMIT :limit")
    fun observe(limit: Int): Flow<List<RecentPlayEntity>>

    /** Adds the song, or moves it to the front with what's known now. */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun put(play: RecentPlayEntity)

    /** Keeps only the newest [keep]. */
    @Query("DELETE FROM recent_plays WHERE mediaId NOT IN (SELECT mediaId FROM recent_plays ORDER BY playedAt DESC LIMIT :keep)")
    suspend fun trim(keep: Int)

    @Query("DELETE FROM recent_plays WHERE mediaId = :mediaId")
    suspend fun remove(mediaId: String)
}
