package com.kwan.multidownloader.data

import com.kwan.multidownloader.data.db.RecentPlayDao
import com.kwan.multidownloader.data.db.RecentPlayEntity
import com.kwan.multidownloader.playback.PlayableMedia
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** What was played lately, for Home's Recently played: downloads and phone files alike. */
class RecentPlayRepository(private val dao: RecentPlayDao) {

    /** Newest first, at most [KEEP]. */
    fun observe(): Flow<List<PlayableMedia>> = dao.observe(KEEP).map { plays -> plays.map { it.toPlayable() } }

    /** [media] just started playing. */
    suspend fun record(media: PlayableMedia) {
        dao.put(
            RecentPlayEntity(
                mediaId = media.id,
                playedAt = System.currentTimeMillis(),
                title = media.title,
                artist = media.artist,
                uri = media.uri,
                artworkUri = media.artworkUri,
                isVideo = media.isVideo,
                mimeType = media.mimeType,
                durationMs = media.durationMs,
            ),
        )
        dao.trim(KEEP)
    }

    private fun RecentPlayEntity.toPlayable() = PlayableMedia(
        id = mediaId,
        uri = uri,
        title = title,
        artist = artist,
        artworkUri = artworkUri,
        isVideo = isVideo,
        mimeType = mimeType,
        durationMs = durationMs,
    )

    private companion object {
        /** More than Home shows, so it stays full when a few are hidden. */
        const val KEEP = 30
    }
}
