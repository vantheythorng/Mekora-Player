package com.kwan.multidownloader.playback

import com.kwan.multidownloader.data.db.DownloadEntity
import com.kwan.multidownloader.domain.MediaType
import com.kwan.multidownloader.domain.Status

/**
 * Anything the player can play: one of the app's downloads, or an audio file already on the phone.
 * [id] is "download:<download id>" or "device:<MediaStore id>"; [uri] is the content URI to play.
 * [artworkUri] is a download's thumbnail URL; phone files have none and show their embedded cover.
 */
data class PlayableMedia(
    val id: String,
    val uri: String,
    val title: String,
    val artist: String?,
    val artworkUri: String?,
    val isVideo: Boolean,
    val mimeType: String?,
    val durationMs: Long? = null,
) {
    /** A short file type for labels: MP3, MP4, M4A, FLAC… */
    val formatLabel: String
        get() = when (mimeType?.lowercase()) {
            "audio/mpeg", "audio/mp3" -> "MP3"
            "video/mp4" -> "MP4"
            "audio/mp4", "audio/m4a", "audio/x-m4a" -> "M4A"
            "audio/aac", "audio/x-aac", "audio/aac-adts" -> "AAC"
            "audio/flac", "audio/x-flac" -> "FLAC"
            "audio/ogg", "application/ogg" -> "OGG"
            "audio/opus" -> "OPUS"
            "audio/wav", "audio/x-wav", "audio/wave" -> "WAV"
            null -> if (isVideo) "MP4" else "MP3"
            else -> mimeType.substringAfter('/').removePrefix("x-").uppercase()
        }

    /** The download this is, or null for a phone file. */
    val downloadId: String? get() = id.takeIf { it.startsWith(DOWNLOAD) }?.removePrefix(DOWNLOAD)

    /** The phone file's MediaStore id, or null for a download. */
    val deviceId: Long? get() = id.takeIf { it.startsWith(DEVICE) }?.removePrefix(DEVICE)?.toLongOrNull()

    companion object {
        private const val DOWNLOAD = "download:"
        private const val DEVICE = "device:"

        fun downloadMediaId(downloadId: String) = DOWNLOAD + downloadId
        fun deviceMediaId(mediaStoreId: Long) = DEVICE + mediaStoreId
    }
}

/** This download as something to play, or null if it isn't a finished file. */
fun DownloadEntity.toPlayable(): PlayableMedia? {
    val uri = contentUri?.takeIf { status == Status.DONE } ?: return null
    return PlayableMedia(
        id = PlayableMedia.downloadMediaId(id),
        uri = uri,
        title = title ?: sourceUrl,
        artist = uploader,
        artworkUri = thumbnailUrl,
        isVideo = type == MediaType.VIDEO_MP4,
        mimeType = mimeType ?: type.mimeType,
        durationMs = durationSec?.let { it * 1000L },
    )
}
