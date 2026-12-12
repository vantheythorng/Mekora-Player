package com.kwan.multidownloader.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.kwan.multidownloader.data.db.DownloadEntity
import com.kwan.multidownloader.domain.MediaType
import com.kwan.multidownloader.playback.PlayableMedia

/**
 * The video's thumbnail, cropped to fill; until it loads, or if there's none or it fails, a music
 * note (MP3) or film (MP4) icon shows through instead. [modifier] sets the size. While it's the
 * song in the player, moving bars cover it ([NowPlayingCover]) unless [markPlaying] is false.
 */
@Composable
fun MediaThumbnail(
    item: DownloadEntity,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 8.dp,
    iconSize: Dp = 24.dp,
    markPlaying: Boolean = true,
) {
    Artwork(
        model = item.thumbnailUrl,
        fallback = if (item.type == MediaType.AUDIO_MP3) Icons.Filled.MusicNote else Icons.Filled.Movie,
        modifier = modifier,
        cornerRadius = cornerRadius,
        iconSize = iconSize,
        overlay = playingOverlay(PlayableMedia.downloadMediaId(item.id), markPlaying),
    )
}

/**
 * The same for anything the player plays: a download's thumbnail, else the file's own cover art.
 * [markPlaying] is false where it's always the song playing (the mini and full-screen player).
 */
@Composable
fun MediaThumbnail(
    media: PlayableMedia,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 8.dp,
    iconSize: Dp = 24.dp,
    markPlaying: Boolean = true,
) {
    Artwork(
        model = media.artworkUri ?: AudioArt(media.uri),
        fallback = if (media.isVideo) Icons.Filled.Movie else Icons.Filled.MusicNote,
        modifier = modifier,
        cornerRadius = cornerRadius,
        iconSize = iconSize,
        overlay = playingOverlay(media.id, markPlaying),
    )
}

/** [NowPlayingCover] when [mediaId] is the song in the player, else nothing. */
@Composable
private fun playingOverlay(mediaId: String, markPlaying: Boolean): @Composable BoxScope.() -> Unit {
    val playing = LocalPlayingMedia.current?.takeIf { markPlaying && it.mediaId == mediaId } ?: return {}
    return { NowPlayingCover(playing.moving) }
}

/**
 * [model] (anything Coil loads) cropped to fill a rounded box, over a [fallback] icon that shows
 * until it loads, or if it can't. [overlay] draws on top, inside the rounded corners.
 */
@Composable
fun Artwork(
    model: Any?,
    fallback: ImageVector,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 8.dp,
    iconSize: Dp = 24.dp,
    overlay: @Composable BoxScope.() -> Unit = {},
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(cornerRadius))
            .background(MaterialTheme.colorScheme.surfaceVariant),
        contentAlignment = Alignment.Center,
    ) {
        Icon(fallback, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(iconSize))
        if (model != null) {
            AsyncImage(
                model = model,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize(),
            )
        }
        overlay()
    }
}
