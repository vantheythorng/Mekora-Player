package com.kwan.multidownloader.ui.components

import android.util.Size
import androidx.core.net.toUri
import coil3.ImageLoader
import coil3.asImage
import coil3.decode.DataSource
import coil3.fetch.FetchResult
import coil3.fetch.Fetcher
import coil3.fetch.ImageFetchResult
import coil3.key.Keyer
import coil3.request.Options
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** The cover art inside a media file on the phone (an MP3's ID3 picture, say), by content URI. */
data class AudioArt(val uri: String)

/**
 * Loads [AudioArt] through MediaStore's thumbnail, which reads the cover embedded in the file.
 * A file without one fails to load, and the caller's fallback icon shows instead.
 */
class AudioArtFetcher(private val data: AudioArt, private val options: Options) : Fetcher {
    override suspend fun fetch(): FetchResult {
        val bitmap = withContext(Dispatchers.IO) {
            options.context.contentResolver.loadThumbnail(data.uri.toUri(), Size(SIZE_PX, SIZE_PX), null)
        }
        return ImageFetchResult(image = bitmap.asImage(), isSampled = true, dataSource = DataSource.DISK)
    }

    class Factory : Fetcher.Factory<AudioArt> {
        override fun create(data: AudioArt, options: Options, imageLoader: ImageLoader): Fetcher = AudioArtFetcher(data, options)
    }

    /** So covers are kept in the memory cache. */
    class Key : Keyer<AudioArt> {
        override fun key(data: AudioArt, options: Options): String = "audio-art:${data.uri}"
    }

    private companion object {
        const val SIZE_PX = 512
    }
}
