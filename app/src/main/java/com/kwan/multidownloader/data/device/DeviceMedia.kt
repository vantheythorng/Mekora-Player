package com.kwan.multidownloader.data.device

import com.kwan.multidownloader.data.db.DownloadEntity
import com.kwan.multidownloader.playback.PlayableMedia
import com.kwan.multidownloader.playback.toPlayable

/** An audio file on the phone, as MediaStore lists it. [uri] is its content URI. */
data class DeviceTrack(
    val id: Long,
    val uri: String,
    val title: String,
    val artist: String?,
    val durationMs: Long?,
    val mimeType: String?,
    val bucketId: Long,
    val bucketName: String,
    val relativePath: String?,
)

/** A folder on the phone holding audio: [cover] is its first track, whose cover art stands for it. */
data class DeviceFolder(
    val bucketId: Long,
    val name: String,
    val relativePath: String?,
    val trackCount: Int,
    val cover: DeviceTrack,
)

/** One card per folder, by name (ignoring case); its cover is its first track by title. */
fun groupFolders(tracks: List<DeviceTrack>): List<DeviceFolder> =
    tracks.groupBy { it.bucketId }
        .map { (bucketId, inFolder) ->
            val first = inFolder.sortedWith(TrackOrder).first()
            DeviceFolder(bucketId, first.bucketName, first.relativePath, inFolder.size, first)
        }
        .sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.name })

/** The folder at [relativePath] (saved clips, say), or null when it has nothing in it. */
fun List<DeviceTrack>.folderAt(relativePath: String): DeviceFolder? =
    filter { it.relativePath?.trimEnd('/') == relativePath.trimEnd('/') }.let(::groupFolders).firstOrNull()

/** A folder's tracks, in the order its list shows them. */
fun List<DeviceTrack>.inFolder(bucketId: Long): List<DeviceTrack> = filter { it.bucketId == bucketId }.sortedWith(TrackOrder)

private val TrackOrder = compareBy<DeviceTrack, String>(String.CASE_INSENSITIVE_ORDER) { it.title }.thenBy { it.id }

/**
 * Something to play: the app's own download when this file is one (same MediaStore id as a finished
 * download's file), so it keeps the download's ⋮ menu; otherwise the phone file as it is.
 */
fun DeviceTrack.toPlayable(downloadsByStoreId: Map<Long, DownloadEntity>): PlayableMedia =
    downloadsByStoreId[id]?.toPlayable()
        ?: PlayableMedia(
            id = PlayableMedia.deviceMediaId(id),
            uri = uri,
            title = title,
            artist = artist,
            artworkUri = null,
            isVideo = false,
            mimeType = mimeType,
            durationMs = durationMs,
        )

/** Finished downloads by the MediaStore id at the end of their content URI. */
fun downloadsByStoreId(downloads: List<DownloadEntity>): Map<Long, DownloadEntity> =
    downloads.mapNotNull { download ->
        download.contentUri?.substringAfterLast('/')?.toLongOrNull()?.let { it to download }
    }.toMap()
