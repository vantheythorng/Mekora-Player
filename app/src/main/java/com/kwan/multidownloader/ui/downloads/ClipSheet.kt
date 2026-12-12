package com.kwan.multidownloader.ui.downloads

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SaveAlt
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.RangeSliderState
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.kwan.multidownloader.R
import com.kwan.multidownloader.ui.components.AppBottomSheet
import com.kwan.multidownloader.ui.components.AppButton
import com.kwan.multidownloader.ui.components.ButtonKind
import com.kwan.multidownloader.ui.components.LocalGlassEnabled
import com.kwan.multidownloader.ui.components.RoundSliderThumb
import com.kwan.multidownloader.ui.components.RoundThumbTrackHeight
import com.kwan.multidownloader.ui.components.formatDuration
import com.kwan.multidownloader.ui.components.rememberTrackBackdrop
import dev.chrisbanes.haze.hazeSource
import kotlinx.coroutines.delay

/**
 * Picks a stretch of a finished download and sends its audio as a clip, without saving it.
 * Preview plays just that stretch; the player lives only as long as the sheet.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClipSheet(
    state: ClipState,
    onDuration: (Long) -> Unit,
    onRangeChange: (Long, Long) -> Unit,
    onSend: () -> Unit,
    onSave: () -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val currentOnDuration by rememberUpdatedState(onDuration)
    var playing by remember { mutableStateOf(false) }
    var positionMs by remember { mutableLongStateOf(0L) }
    val player = remember {
        // Takes audio focus, so the in-app player pauses while the preview plays.
        ExoPlayer.Builder(context).setAudioAttributes(AudioAttributes.DEFAULT, /* handleAudioFocus = */ true).build().apply {
            // Audio only, so an MP4's picture is never decoded.
            trackSelectionParameters = trackSelectionParameters.buildUpon()
                .setTrackTypeDisabled(C.TRACK_TYPE_VIDEO, true)
                .build()
        }
    }

    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_READY && player.duration != C.TIME_UNSET) currentOnDuration(player.duration)
                if (playbackState == Player.STATE_ENDED) playing = false
            }
        }
        player.addListener(listener)
        state.item.contentUri?.let { player.setMediaItem(MediaItem.fromUri(it.toUri())) }
        player.prepare()
        onDispose {
            player.removeListener(listener)
            player.release()
        }
    }

    // Plays from the start of the range and stops at its end.
    LaunchedEffect(playing) {
        if (!playing) {
            player.pause()
            return@LaunchedEffect
        }
        player.seekTo(state.startMs)
        positionMs = state.startMs
        player.play()
        while (player.currentPosition < state.endMs && player.playbackState != Player.STATE_ENDED) {
            positionMs = player.currentPosition
            delay(50)
        }
        playing = false
    }

    AppBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(stringResource(R.string.clip_title), style = MaterialTheme.typography.titleLarge)
            Text(
                state.item.title ?: state.item.sourceUrl,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )

            if (state.durationMs > 0) {
                val enabled = state.progress == null
                val sliderState = remember(state.durationMs) {
                    RangeSliderState(state.startMs.toFloat(), state.endMs.toFloat(), trackRange = 0f..state.durationMs.toFloat())
                }
                // The range lives in ClipState; set end first when moving right so start isn't clamped to the old end.
                if (state.startMs > sliderState.endValue) {
                    sliderState.endValue = state.endMs.toFloat()
                    sliderState.startValue = state.startMs.toFloat()
                } else {
                    sliderState.startValue = state.startMs.toFloat()
                    sliderState.endValue = state.endMs.toFloat()
                }
                val colors = SliderDefaults.colors()
                // While previewing, the range starts grey and fills with the active colour up to the play position.
                val previewColors = colors.copy(activeTrackColor = colors.inactiveTrackColor)
                val startInteraction = remember { MutableInteractionSource() }
                val endInteraction = remember { MutableInteractionSource() }
                val trackBackdrop = rememberTrackBackdrop()
                RangeSlider(
                    state = sliderState,
                    onValueChange = { range ->
                        playing = false
                        onRangeChange(range.start.toLong(), range.endInclusive.toLong())
                    },
                    enabled = enabled,
                    colors = colors,
                    startThumbInteractionSource = startInteraction,
                    endThumbInteractionSource = endInteraction,
                    // Round thumbs (glass when glass is on) over a thin track they can bend.
                    startThumb = { RoundSliderThumb(startInteraction, enabled, trackBackdrop) },
                    endThumb = { RoundSliderThumb(endInteraction, enabled, trackBackdrop) },
                    track = { rangeState ->
                        SliderDefaults.Track(
                            rangeSliderState = rangeState,
                            enabled = enabled,
                            colors = if (playing) previewColors else colors,
                            drawStopIndicator = null,
                            thumbTrackGapSize = 0.dp,
                            modifier = Modifier.height(RoundThumbTrackHeight).hazeSource(trackBackdrop).drawWithContent {
                                drawContent()
                                if (!playing) return@drawWithContent
                                val duration = state.durationMs.toFloat()
                                // The round thumbs leave no gap in the track, so the played part runs right up to them.
                                val from = size.width * (state.startMs / duration)
                                val to = minOf(size.width * (positionMs / duration), size.width * (state.endMs / duration))
                                if (to <= from) return@drawWithContent
                                val left = if (layoutDirection == LayoutDirection.Rtl) size.width - to else from
                                drawRoundRect(
                                    color = colors.activeTrackColor,
                                    topLeft = Offset(left, 0f),
                                    size = Size(to - from, size.height),
                                    cornerRadius = CornerRadius(size.height / 2),
                                )
                            },
                        )
                    },
                )
                // The ends are the whole file; the middle is the clip, and the play time while previewing.
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        clipTime(0),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.weight(1f))
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            stringResource(R.string.clip_range, clipTime(state.startMs), clipTime(state.endMs)),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        Text(
                            if (playing) stringResource(R.string.clip_playing_at, clipTime(positionMs))
                            else stringResource(R.string.clip_length, clipTime(state.lengthMs)),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    Spacer(Modifier.weight(1f))
                    Text(
                        clipTime(state.durationMs),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                // Until the player knows the length.
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp))
            }

            when {
                state.progress != null -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.clip_making), style = MaterialTheme.typography.bodyMedium)
                    LinearProgressIndicator(progress = { state.progress }, modifier = Modifier.fillMaxWidth())
                }
                state.failed -> Text(
                    stringResource(R.string.clip_failed),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 4.dp)) {
                AppButton(
                    kind = ButtonKind.OUTLINED,
                    onClick = { playing = !playing },
                    enabled = state.durationMs > 0 && state.progress == null,
                    modifier = Modifier.weight(1f),
                    contentPadding = ClipButtonPadding,
                ) {
                    Icon(if (playing) Icons.Filled.Stop else Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(ButtonDefaults.IconSize))
                    Spacer(Modifier.width(ButtonDefaults.IconSpacing))
                    Text(stringResource(if (playing) R.string.clip_stop else R.string.clip_preview))
                }
                AppButton(
                    kind = ButtonKind.TONAL,
                    onClick = {
                        playing = false
                        onSave()
                    },
                    enabled = state.canSend,
                    modifier = Modifier.weight(1f),
                    contentPadding = ClipButtonPadding,
                ) {
                    Icon(Icons.Filled.SaveAlt, contentDescription = null, modifier = Modifier.size(ButtonDefaults.IconSize))
                    Spacer(Modifier.width(ButtonDefaults.IconSpacing))
                    Text(stringResource(R.string.clip_save))
                }
                AppButton(
                    // With glass on, the same glass as Preview and Save, so its label and icon match
                    // theirs; a filled button's glass is a solid primary disc with onPrimary content.
                    kind = if (LocalGlassEnabled.current) ButtonKind.TONAL else ButtonKind.FILLED,
                    onClick = {
                        playing = false
                        onSend()
                    },
                    enabled = state.canSend,
                    modifier = Modifier.weight(1f),
                    contentPadding = ClipButtonPadding,
                ) {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(ButtonDefaults.IconSize))
                    Spacer(Modifier.width(ButtonDefaults.IconSpacing))
                    Text(stringResource(R.string.clip_send))
                }
            }
        }
    }
}

/** Three buttons share the row, so they keep less space at their sides. */
private val ClipButtonPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)

private fun clipTime(ms: Long): String = formatDuration((ms / 1000).toInt())
