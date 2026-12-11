package com.kwan.multidownloader.data.device

import com.kwan.multidownloader.data.db.DownloadEntity
import com.kwan.multidownloader.domain.MediaType
import com.kwan.multidownloader.domain.Platform
import com.kwan.multidownloader.domain.Status
import com.kwan.multidownloader.playback.PlayableMedia
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DeviceMediaTest {

    private fun track(id: Long, title: String, bucketId: Long, bucketName: String) = DeviceTrack(
        id = id,
        uri = "content://media/external/audio/media/$id",
        title = title,
        artist = "Artist",
        durationMs = 1_000,
        mimeType = "audio/mpeg",
        bucketId = bucketId,
        bucketName = bucketName,
        relativePath = "Music/$bucketName/",
    )

    private fun download(id: String, contentUri: String?, status: Status = Status.DONE) = DownloadEntity(
        id = id,
        sourceUrl = "https://youtu.be/$id",
        platform = Platform.YOUTUBE,
        title = "Downloaded $id",
        uploader = "Channel",
        thumbnailUrl = "https://i.ytimg.com/$id.jpg",
        durationSec = 60,
        type = MediaType.AUDIO_MP3,
        quality = "192k",
        status = status,
        contentUri = contentUri,
        createdAt = 0,
    )

    @Test fun groups_tracks_by_folder_sorted_by_name_ignoring_case() {
        val folders = groupFolders(
            listOf(
                track(1, "b song", bucketId = 10, bucketName = "rock"),
                track(2, "A song", bucketId = 10, bucketName = "rock"),
                track(3, "Only", bucketId = 20, bucketName = "Jazz"),
            ),
        )
        assertEquals(listOf("Jazz", "rock"), folders.map { it.name })
        assertEquals(listOf(1, 2), folders.map { it.trackCount })
        // The cover is the folder's first track by title.
        assertEquals(2L, folders[1].cover.id)
    }

    @Test fun finds_the_clips_folder_by_its_path() {
        val clip = track(5, "Song (0s-30s)", bucketId = 30, bucketName = "Clips").copy(relativePath = "Music/MekoraPlayer/Clips/")
        val tracks = listOf(clip, track(6, "Other", bucketId = 40, bucketName = "Clips").copy(relativePath = "Music/Other/Clips/"))
        val folder = tracks.folderAt("Music/MekoraPlayer/Clips")
        assertEquals(30L, folder?.bucketId)
        assertEquals(1, folder?.trackCount)
        assertNull(listOf(tracks[1]).folderAt("Music/MekoraPlayer/Clips"))
    }

    @Test fun lists_a_folders_tracks_by_title() {
        val tracks = listOf(
            track(1, "beta", bucketId = 10, bucketName = "x"),
            track(2, "Alpha", bucketId = 10, bucketName = "x"),
            track(3, "Other", bucketId = 20, bucketName = "y"),
        )
        assertEquals(listOf(2L, 1L), tracks.inFolder(10).map { it.id })
    }

    @Test fun a_phone_file_that_is_a_download_plays_as_the_download() {
        val downloads = downloadsByStoreId(listOf(download("abc", "content://media/external/audio/media/7")))
        val media = track(7, "file name", bucketId = 1, bucketName = "MultiDownloader").toPlayable(downloads)
        assertEquals(PlayableMedia.downloadMediaId("abc"), media.id)
        assertEquals("abc", media.downloadId)
        assertEquals("Downloaded abc", media.title)
    }

    @Test fun any_other_phone_file_plays_as_itself() {
        val media = track(8, "Song", bucketId = 1, bucketName = "Music").toPlayable(emptyMap())
        assertEquals(PlayableMedia.deviceMediaId(8), media.id)
        assertNull(media.downloadId)
        assertNull(media.artworkUri)
        assertEquals("MP3", media.formatLabel)
    }

    @Test fun downloads_without_a_mediastore_id_are_left_out() {
        val byId = downloadsByStoreId(
            listOf(download("a", null), download("b", "content://media/external/audio/media/notanumber"), download("c", "content://media/external/audio/media/5")),
        )
        assertEquals(setOf(5L), byId.keys)
    }

    @Test fun format_labels_for_common_audio_types() {
        fun label(mime: String?) = PlayableMedia("device:1", "u", "t", null, null, isVideo = false, mimeType = mime).formatLabel
        assertEquals("M4A", label("audio/mp4"))
        assertEquals("FLAC", label("audio/flac"))
        assertEquals("OGG", label("audio/ogg"))
        assertEquals("MATROSKA", label("audio/x-matroska"))
        assertEquals("MP3", label(null))
    }
}
