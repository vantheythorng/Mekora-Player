package com.kwan.multidownloader.ui.player

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.kwan.multidownloader.R
import com.kwan.multidownloader.data.settings.BottomBarStyle
import com.kwan.multidownloader.ui.components.GlassSurface
import com.kwan.multidownloader.ui.components.LocalAppBackdrop
import com.kwan.multidownloader.ui.components.LocalBottomBarStyle
import com.kwan.multidownloader.ui.components.LocalGlassEnabled
import com.kwan.multidownloader.ui.components.MediaThumbnail

/**
 * The snackbar-style player above the bottom tabs: thumbnail, title, play/pause and close, with
 * how far it has played along the bottom. Tapping it opens the full-screen player.
 */
@Composable
fun MiniPlayer(
    nowPlaying: NowPlaying,
    position: () -> Long,
    onExpand: () -> Unit,
    onPlayPause: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val media = nowPlaying.media
    val positionMs = rememberPlaybackPosition(position)
    val colors = MaterialTheme.colorScheme
    val glass = LocalGlassEnabled.current
    // Glass: over the screen when it floats with the Floating bar; in a Compact or Full size bar it sits
    // below the content, so it gets the plain local backdrop.
    val backdrop = if (LocalBottomBarStyle.current == BottomBarStyle.FLOATING) LocalAppBackdrop.current else null
    val progressColor = if (glass) colors.primary else colors.inversePrimary
    val progressTrack = (if (glass) colors.onSurface else colors.inverseOnSurface).copy(alpha = 0.2f)
    val shape = RoundedCornerShape(12.dp)
    val placed = modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp)
    val body: @Composable () -> Unit = {
        Column(modifier = Modifier.clickable(onClickLabel = stringResource(R.string.player_open), onClick = onExpand)) {
            Row(
                modifier = Modifier.padding(start = 8.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                MediaThumbnail(media, Modifier.size(44.dp), markPlaying = false)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        media.title,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        listOfNotNull(media.artist, media.formatLabel).joinToString(" · "),
                        style = MaterialTheme.typography.bodySmall,
                        color = LocalContentColor.current.copy(alpha = 0.7f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                IconButton(onClick = onPlayPause) {
                    Icon(
                        if (nowPlaying.showPlay) Icons.Filled.PlayArrow else Icons.Filled.Pause,
                        contentDescription = stringResource(if (nowPlaying.showPlay) R.string.player_play else R.string.player_pause),
                    )
                }
                IconButton(onClick = onClose) {
                    Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.player_close))
                }
            }
            LinearProgressIndicator(
                progress = { if (nowPlaying.durationMs > 0) (positionMs.toFloat() / nowPlaying.durationMs).coerceIn(0f, 1f) else 0f },
                modifier = Modifier.fillMaxWidth().height(2.dp),
                color = progressColor,
                trackColor = progressTrack,
                gapSize = 0.dp,
                drawStopIndicator = {},
            )
        }
    }
    if (glass) {
        GlassSurface(shape = shape, fallbackColor = colors.inverseSurface, modifier = placed, backdrop = backdrop, role = null) { body() }
    } else {
        Surface(
            shape = shape,
            color = colors.inverseSurface,
            contentColor = colors.inverseOnSurface,
            shadowElevation = 6.dp,
            modifier = placed,
            content = body,
        )
    }
}
