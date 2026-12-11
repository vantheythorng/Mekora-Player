package com.kwan.multidownloader.ui.player

import android.os.SystemClock
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowRightAlt
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.compose.ContentFrame
import com.kwan.multidownloader.R
import com.kwan.multidownloader.data.db.PlaylistSummary
import com.kwan.multidownloader.playback.PlayMode
import com.kwan.multidownloader.playback.SleepTimer
import com.kwan.multidownloader.ui.components.MediaThumbnail
import com.kwan.multidownloader.ui.components.formatDuration
import com.kwan.multidownloader.ui.downloads.RowAction
import com.kwan.multidownloader.ui.downloads.RowMenu
import kotlin.math.abs
import kotlinx.coroutines.delay

/**
 * The full-screen player, one for MP3 and MP4: the thumbnail (or an MP4's video, with a Video /
 * Audio switch), title, a seek bar with times, previous / play-pause / next, the Up next handle,
 * and the download's ⋮ menu. Back or the arrow goes back to the bar.
 */
@OptIn(UnstableApi::class) // ContentFrame
@Composable
fun FullScreenPlayer(
    nowPlaying: NowPlaying,
    player: Player?,
    position: () -> Long,
    actions: List<RowAction>,
    onCollapse: () -> Unit,
    onPlayPause: () -> Unit,
    onSeek: (Long) -> Unit,
    onVideoEnabled: (Boolean) -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onPlayQueueItem: (index: Int) -> Unit,
    onRemoveFromQueue: (index: Int) -> Unit,
    onMoveInQueue: (from: Int, to: Int) -> Unit,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    playlists: List<PlaylistSummary>,
    playlistsWithCurrent: Set<Long>,
    onTogglePlaylist: (PlaylistSummary) -> Unit,
    onCreatePlaylist: (name: String) -> Unit,
    sleepTimer: SleepTimer?,
    onPlayMode: (PlayMode) -> Unit,
    onSleepIn: (minutes: Int) -> Unit,
    onSleepAtEndOfTrack: () -> Unit,
    onCancelSleepTimer: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val media = nowPlaying.media
    val title = media.title
    val isVideo = media.isVideo
    // Every track opens on Audio (the thumbnail), MP4s included; switch to Video to watch it.
    var videoMode by rememberSaveable(media.id) { mutableStateOf(false) }
    val showVideo = isVideo && videoMode && player != null

    var queueOpen by rememberSaveable { mutableStateOf(false) }
    var playlistSheetOpen by rememberSaveable { mutableStateOf(false) }
    var naming by rememberSaveable { mutableStateOf(false) }
    val context = LocalContext.current
    val resources = LocalResources.current

    BackHandler(onBack = onCollapse)

    // Video is decoded only while it's on screen: not in Audio mode, the bar, or the background.
    LifecycleStartEffect(showVideo) {
        onVideoEnabled(showVideo)
        onStopOrDispose { onVideoEnabled(false) }
    }

    Surface(modifier = modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 24.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                IconButton(onClick = onCollapse, modifier = Modifier.align(Alignment.CenterStart)) {
                    Icon(Icons.Filled.KeyboardArrowDown, contentDescription = stringResource(R.string.player_collapse))
                }
                if (isVideo) {
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.align(Alignment.Center)) {
                        SegmentedButton(
                            selected = videoMode,
                            onClick = { videoMode = true },
                            shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                        ) { Text(stringResource(R.string.player_video)) }
                        SegmentedButton(
                            selected = !videoMode,
                            onClick = { videoMode = false },
                            shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                        ) { Text(stringResource(R.string.player_audio)) }
                    }
                }
                Box(modifier = Modifier.align(Alignment.CenterEnd)) {
                    RowMenu(title, actions)
                }
            }

            Box(
                modifier = Modifier.weight(1f).fillMaxWidth().padding(vertical = 24.dp),
                contentAlignment = Alignment.Center,
            ) {
                if (showVideo) {
                    ContentFrame(player = player, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
                } else {
                    MediaThumbnail(
                        media,
                        Modifier.widthIn(max = 360.dp).aspectRatio(1f),
                        cornerRadius = 16.dp,
                        iconSize = 64.dp,
                    )
                }
            }

            Text(
                title,
                style = MaterialTheme.typography.titleLarge,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth(),
            )
            media.artist?.let {
                Text(
                    it,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                )
            }

            Spacer(Modifier.height(16.dp))
            SeekBar(positionMs = rememberPlaybackPosition(position), durationMs = nowPlaying.durationMs, onSeek = onSeek)

            // Shuffle, Repeat, Favorite, Add to playlist and the sleep timer as chips, just above the
            // controls. Each chip's label says its state, so they need no toasts.
            Spacer(Modifier.height(8.dp))
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                contentPadding = PaddingValues(horizontal = 4.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                item {
                    // One chip for how the queue plays; each tap moves to the next mode.
                    val mode = nowPlaying.playMode
                    FilterChip(
                        selected = mode != PlayMode.IN_ORDER,
                        onClick = { onPlayMode(mode.next) },
                        label = { Text(stringResource(mode.labelRes)) },
                        leadingIcon = { Icon(mode.icon, contentDescription = null, modifier = Modifier.size(FilterChipDefaults.IconSize)) },
                    )
                }
                item {
                    FilterChip(
                        selected = isFavorite,
                        onClick = onToggleFavorite,
                        label = { Text(stringResource(R.string.player_favorite)) },
                        leadingIcon = {
                            Icon(
                                if (isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                                contentDescription = null,
                                modifier = Modifier.size(FilterChipDefaults.IconSize),
                            )
                        },
                    )
                }
                item {
                    AssistChip(
                        onClick = { playlistSheetOpen = true },
                        label = { Text(stringResource(R.string.player_playlist)) },
                        leadingIcon = {
                            Icon(Icons.AutoMirrored.Filled.PlaylistAdd, contentDescription = null, modifier = Modifier.size(AssistChipDefaults.IconSize))
                        },
                    )
                }
                item {
                    SleepTimerChip(
                        timer = sleepTimer,
                        onSleepIn = onSleepIn,
                        onSleepAtEndOfTrack = onSleepAtEndOfTrack,
                        onCancel = onCancelSleepTimer,
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(24.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onPrevious, enabled = nowPlaying.hasPrevious, modifier = Modifier.size(56.dp)) {
                    Icon(Icons.Filled.SkipPrevious, contentDescription = stringResource(R.string.player_previous), modifier = Modifier.size(32.dp))
                }
                FilledIconButton(onClick = onPlayPause, modifier = Modifier.size(72.dp)) {
                    Icon(
                        if (nowPlaying.showPlay) Icons.Filled.PlayArrow else Icons.Filled.Pause,
                        contentDescription = stringResource(if (nowPlaying.showPlay) R.string.player_play else R.string.player_pause),
                        modifier = Modifier.size(36.dp),
                    )
                }
                IconButton(onClick = onNext, enabled = nowPlaying.hasNext, modifier = Modifier.size(56.dp)) {
                    Icon(Icons.Filled.SkipNext, contentDescription = stringResource(R.string.player_next), modifier = Modifier.size(32.dp))
                }
            }

            Spacer(Modifier.height(16.dp))
            if (nowPlaying.queue.size > 1) {
                UpNextHandle(
                    count = nowPlaying.queue.size - 1 - nowPlaying.queue.indexOfFirst { it.index == nowPlaying.currentIndex }.coerceAtLeast(0),
                    onOpen = { queueOpen = true },
                )
            } else {
                // Keeps the controls where they are when the handle comes and goes.
                Spacer(Modifier.height(UpNextHandleHeight))
            }
            Spacer(Modifier.height(8.dp))
        }
    }

    if (queueOpen && nowPlaying.queue.size > 1) {
        QueueSheet(
            queue = nowPlaying.queue,
            currentIndex = nowPlaying.currentIndex,
            reorderable = nowPlaying.playMode != PlayMode.SHUFFLE,
            onPlay = onPlayQueueItem,
            onRemove = onRemoveFromQueue,
            onMove = onMoveInQueue,
            onDismiss = { queueOpen = false },
        )
    }

    if (playlistSheetOpen) {
        AddToPlaylistSheet(
            playlists = playlists,
            containing = playlistsWithCurrent,
            onToggle = { playlist ->
                val message = if (playlist.id in playlistsWithCurrent) R.string.playlist_removed_from else R.string.playlist_added_to
                onTogglePlaylist(playlist)
                Toast.makeText(context, resources.getString(message, playlist.name), Toast.LENGTH_SHORT).show()
            },
            onNew = { naming = true },
            onDismiss = { playlistSheetOpen = false },
        )
    }

    if (naming) {
        PlaylistNameDialog(
            title = stringResource(R.string.playlist_new),
            confirmLabel = stringResource(R.string.playlist_create),
            onConfirm = { name ->
                naming = false
                playlistSheetOpen = false
                onCreatePlaylist(name)
                Toast.makeText(context, resources.getString(R.string.playlist_added_to, name), Toast.LENGTH_SHORT).show()
            },
            onDismiss = { naming = false },
        )
    }
}

private val UpNextHandleHeight = 48.dp

private val PlayMode.labelRes: Int
    get() = when (this) {
        PlayMode.IN_ORDER -> R.string.player_in_order
        PlayMode.REPEAT_ALL -> R.string.player_repeat_all
        PlayMode.REPEAT_ONE -> R.string.player_repeat_one
        PlayMode.SHUFFLE -> R.string.player_shuffle
    }

private val PlayMode.icon: ImageVector
    get() = when (this) {
        PlayMode.IN_ORDER -> Icons.AutoMirrored.Filled.ArrowRightAlt
        PlayMode.REPEAT_ALL -> Icons.Filled.Repeat
        PlayMode.REPEAT_ONE -> Icons.Filled.RepeatOne
        PlayMode.SHUFFLE -> Icons.Filled.Shuffle
    }

/**
 * The sleep timer chip: "Timer", the time left, or "End of track" once set. It opens a menu of
 * 15, 30, 45 or 60 minutes, End of track, and Turn off.
 */
@Composable
private fun SleepTimerChip(
    timer: SleepTimer?,
    onSleepIn: (minutes: Int) -> Unit,
    onSleepAtEndOfTrack: () -> Unit,
    onCancel: () -> Unit,
) {
    var open by remember { mutableStateOf(false) }
    // Counts down once a second while a timed one is set.
    val leftMs by produceState<Long?>(null, timer) {
        while (timer is SleepTimer.Until) {
            value = (timer.elapsedRealtimeMs - SystemClock.elapsedRealtime()).coerceAtLeast(0)
            delay(1_000)
        }
        value = null
    }
    Box {
        FilterChip(
            selected = timer != null,
            onClick = { open = true },
            label = {
                Text(
                    when {
                        leftMs != null -> formatDuration(((leftMs!! + 999) / 1000).toInt())
                        timer == SleepTimer.EndOfTrack -> stringResource(R.string.player_sleep_end_of_track)
                        else -> stringResource(R.string.player_timer)
                    },
                )
            },
            leadingIcon = { Icon(Icons.Outlined.Timer, contentDescription = null, modifier = Modifier.size(FilterChipDefaults.IconSize)) },
        )
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            Text(
                stringResource(R.string.player_sleep_timer),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            )
            SleepMinutes.forEach { minutes ->
                DropdownMenuItem(
                    text = { Text(pluralStringResource(R.plurals.player_sleep_minutes, minutes, minutes)) },
                    onClick = {
                        open = false
                        onSleepIn(minutes)
                    },
                )
            }
            DropdownMenuItem(
                text = { Text(stringResource(R.string.player_sleep_end_of_track)) },
                onClick = {
                    open = false
                    onSleepAtEndOfTrack()
                },
            )
            if (timer != null) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.player_sleep_off)) },
                    onClick = {
                        open = false
                        onCancel()
                    },
                )
            }
        }
    }
}

private val SleepMinutes = listOf(15, 30, 45, 60)

/** Below the controls: a grabber bar over "Up next · N"; tap it or swipe up on it to see the queue. */
@Composable
private fun UpNextHandle(count: Int, onOpen: () -> Unit) {
    val swipe = with(LocalDensity.current) { 24.dp.toPx() }
    Surface(
        onClick = onOpen,
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier
            .height(UpNextHandleHeight)
            .pointerInput(onOpen) {
                var dragged = 0f
                detectVerticalDragGestures(
                    onDragStart = { dragged = 0f },
                    onDragEnd = { if (dragged < -swipe) onOpen() },
                ) { _, dy -> dragged += dy }
            },
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Box(
                modifier = Modifier
                    .padding(bottom = 4.dp)
                    .size(width = 32.dp, height = 4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.AutoMirrored.Filled.QueueMusic, contentDescription = null, modifier = Modifier.size(18.dp))
                Text(stringResource(R.string.queue_handle, count), style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

/** Drag to pick a time; it seeks when let go. The played time on the left, the length on the right. */
@Composable
private fun SeekBar(positionMs: Long, durationMs: Long, onSeek: (Long) -> Unit) {
    var draggingMs by remember { mutableStateOf<Float?>(null) }
    // After letting go, the thumb stays on the chosen time until the player reports a position
    // from after the seek; the last one read is from before it, and would pull the thumb back.
    var seek by remember { mutableStateOf<PendingSeek?>(null) }
    val pending = seek
    val caughtUp = pending != null && positionMs != pending.releasedAtMs && abs(positionMs - pending.targetMs) < SEEK_NEAR_MS
    LaunchedEffect(pending, caughtUp) {
        if (pending == null) return@LaunchedEffect
        if (!caughtUp) delay(SEEK_HOLD_MS)
        seek = null
    }
    val max = durationMs.coerceAtLeast(1L).toFloat()
    val shownMs = draggingMs ?: pending?.takeIf { !caughtUp }?.targetMs?.toFloat() ?: positionMs.toFloat()
    Column(modifier = Modifier.fillMaxWidth()) {
        Slider(
            value = shownMs.coerceIn(0f, max),
            onValueChange = { draggingMs = it },
            onValueChangeFinished = {
                draggingMs?.let {
                    seek = PendingSeek(targetMs = it.toLong(), releasedAtMs = positionMs)
                    onSeek(it.toLong())
                }
                draggingMs = null
            },
            valueRange = 0f..max,
            enabled = durationMs > 0,
        )
        Row(modifier = Modifier.fillMaxWidth()) {
            Text(time(shownMs.toLong()), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.weight(1f))
            Text(time(durationMs), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** A seek the player hasn't reported yet: where to, and the position shown when it was asked for. */
private data class PendingSeek(val targetMs: Long, val releasedAtMs: Long)

/** Positions this close to the seek target count as the player having got there. */
private const val SEEK_NEAR_MS = 1_000L

/** Give up holding the thumb after this, in case the player lands somewhere else. */
private const val SEEK_HOLD_MS = 1_500L

private fun time(ms: Long): String = formatDuration((ms.coerceAtLeast(0L) / 1000).toInt())
