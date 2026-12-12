package com.kwan.multidownloader.playback

import android.content.ComponentName
import android.content.Context
import android.os.Bundle
import android.os.SystemClock
import android.util.Log
import androidx.annotation.OptIn
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import androidx.core.os.bundleOf
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.common.util.Util
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture
import com.kwan.multidownloader.data.RecentPlayRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * What the player has loaded: [queue] in play order, the current one's place in it, whether to
 * offer Play (paused, ended or not started) rather than Pause, whether it's playing right now,
 * and the current one's length once known (else 0).
 */
data class PlayerState(
    val queue: List<PlayableMedia>,
    val playOrder: List<Int>,
    val currentIndex: Int,
    val showPlay: Boolean,
    val isPlaying: Boolean,
    val durationMs: Long,
    val hasNext: Boolean,
    val hasPrevious: Boolean,
    val shuffle: Boolean,
    val repeat: RepeatMode,
) {
    val current: PlayableMedia get() = queue[currentIndex]
}

/** Off plays the queue once; All starts it over; One plays the current track again and again. */
enum class RepeatMode(val player: Int) {
    OFF(Player.REPEAT_MODE_OFF),
    ALL(Player.REPEAT_MODE_ALL),
    ONE(Player.REPEAT_MODE_ONE),
    ;

    companion object {
        fun of(player: Int): RepeatMode = entries.firstOrNull { it.player == player } ?: OFF
    }
}

/**
 * The play mode chip's four steps, in the order a tap moves through them: the queue once in order,
 * the queue again and again, the current track again and again, or the queue once in random order.
 */
enum class PlayMode(val shuffle: Boolean, val repeat: RepeatMode) {
    IN_ORDER(shuffle = false, repeat = RepeatMode.OFF),
    REPEAT_ALL(shuffle = false, repeat = RepeatMode.ALL),
    REPEAT_ONE(shuffle = false, repeat = RepeatMode.ONE),
    SHUFFLE(shuffle = true, repeat = RepeatMode.OFF),
    ;

    val next: PlayMode get() = entries[(ordinal + 1) % entries.size]

    companion object {
        /** Shuffle wins: with it on, that's the mode whatever repeat is set to. */
        fun of(shuffle: Boolean, repeat: RepeatMode): PlayMode = when {
            shuffle -> SHUFFLE
            repeat == RepeatMode.ALL -> REPEAT_ALL
            repeat == RepeatMode.ONE -> REPEAT_ONE
            else -> IN_ORDER
        }
    }
}

/** A sleep timer: pause at [Until.elapsedRealtimeMs], or when the current track ends. */
sealed interface SleepTimer {
    data class Until(val elapsedRealtimeMs: Long) : SleepTimer
    data object EndOfTrack : SleepTimer
}

/**
 * The app's one link to [PlaybackService], through a [MediaController] it connects on first use.
 * Call from the main thread.
 */
@OptIn(UnstableApi::class)
class PlayerConnection(private val context: Context, private val recentPlays: RecentPlayRepository) {
    private val _state = MutableStateFlow<PlayerState?>(null)
    /** What's loaded, or null when nothing is. */
    val state: StateFlow<PlayerState?> = _state.asStateFlow()

    private val _player = MutableStateFlow<Player?>(null)
    /** The connected controller, for the video surface; null until connected. */
    val player: StateFlow<Player?> = _player.asStateFlow()

    private var controller: MediaController? = null
    private var connecting: ListenableFuture<MediaController>? = null
    private val pending = mutableListOf<(MediaController) -> Unit>()

    private val _sleepTimer = MutableStateFlow<SleepTimer?>(null)
    /** The sleep timer that's set, or null. */
    val sleepTimer: StateFlow<SleepTimer?> = _sleepTimer.asStateFlow()
    private val scope = MainScope()
    private var sleepJob: Job? = null

    /** The last song noted in Recently played, so pausing and playing it again doesn't count twice. */
    private var lastPlayedId: String? = null

    private val listener = object : Player.Listener {
        override fun onEvents(player: Player, events: Player.Events) {
            publish(player)
            notePlayed(player)
        }

        override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
            // "End of track" has done its job: pausing once is all it was for.
            if (reason == Player.PLAY_WHEN_READY_CHANGE_REASON_END_OF_MEDIA_ITEM && _sleepTimer.value == SleepTimer.EndOfTrack) {
                cancelSleepTimer()
            }
        }
    }

    /**
     * Starts a new queue of [items], playing from [startIndex]; if it's just the one item already
     * loaded on its own, carries on instead. Audio only.
     */
    fun play(items: List<PlayableMedia>, startIndex: Int = 0) {
        if (items.isEmpty()) return
        val mediaItems = items.map(::mediaItemFor)
        val start = startIndex.coerceIn(items.indices)
        withController { c ->
            if (items.size == 1 && c.mediaItemCount == 1 && c.currentMediaItem?.mediaId == items[0].id) {
                if (Util.shouldShowPlayButton(c)) Util.handlePlayPauseButtonAction(c)
                return@withController
            }
            c.setVideoEnabled(false)
            c.setMediaItems(mediaItems, start, C.TIME_UNSET)
            c.prepare()
            c.play()
        }
    }

    /**
     * Adds [items] to the end of the queue, leaving out any already in it; with nothing loaded,
     * the first starts playing. Returns how many were added.
     */
    fun addToQueue(items: List<PlayableMedia>): Int {
        val queued = _state.value?.queue.orEmpty().mapTo(HashSet()) { it.id }
        val toAdd = items.distinctBy { it.id }.filter { it.id !in queued }.map(::mediaItemFor)
        if (toAdd.isEmpty()) return 0
        withController { c ->
            if (c.mediaItemCount == 0) {
                c.setVideoEnabled(false)
                c.setMediaItems(toAdd)
                c.prepare()
                c.play()
            } else {
                c.addMediaItems(toAdd)
            }
        }
        return toAdd.size
    }

    /**
     * Puts [items] right after the current track, moving any already queued up to there; the one
     * playing now stays where it is. With nothing loaded, they start playing.
     */
    fun playNext(items: List<PlayableMedia>) {
        val wanted = items.distinctBy { it.id }
        if (wanted.isEmpty()) return
        withController { c ->
            if (c.mediaItemCount == 0) {
                c.setVideoEnabled(false)
                c.setMediaItems(wanted.map(::mediaItemFor))
                c.prepare()
                c.play()
                return@withController
            }
            val currentId = c.currentMediaItem?.mediaId
            val ids = wanted.mapTo(HashSet()) { it.id }
            for (index in c.mediaItemCount - 1 downTo 0) {
                if (index != c.currentMediaItemIndex && c.getMediaItemAt(index).mediaId in ids) c.removeMediaItem(index)
            }
            val toAdd = wanted.filter { it.id != currentId }.map(::mediaItemFor)
            if (toAdd.isNotEmpty()) c.addMediaItems(c.currentMediaItemIndex + 1, toAdd)
        }
    }

    fun playQueueItem(index: Int) {
        val c = controller ?: return
        if (index !in 0 until c.mediaItemCount) return
        c.seekToDefaultPosition(index)
        c.play()
    }

    fun removeFromQueue(index: Int) {
        val c = controller ?: return
        if (index in 0 until c.mediaItemCount) c.removeMediaItem(index)
    }

    /** Takes these media ids out of the queue, wherever they are. */
    fun removeFromQueue(ids: Set<String>) {
        val c = controller ?: return
        for (index in c.mediaItemCount - 1 downTo 0) {
            if (c.getMediaItemAt(index).mediaId in ids) c.removeMediaItem(index)
        }
    }

    fun moveInQueue(from: Int, to: Int) {
        val c = controller ?: return
        if (from != to && from in 0 until c.mediaItemCount && to in 0 until c.mediaItemCount) c.moveMediaItem(from, to)
    }

    fun next() {
        controller?.seekToNext()
    }

    /** Back to the start of this one, or to the one before within its first few seconds. */
    fun previous() {
        controller?.seekToPrevious()
    }

    /** After a rename: the notification, lock screen and queue show the new title. */
    fun updateMetadata(media: PlayableMedia) {
        val c = controller ?: return
        for (index in 0 until c.mediaItemCount) {
            val queued = c.getMediaItemAt(index)
            if (queued.mediaId == media.id) c.replaceMediaItem(index, queued.buildUpon().setMediaMetadata(metadataFor(media)).build())
        }
    }

    /** Pause, or play (from the start once it has ended). */
    fun togglePlayPause() {
        controller?.let { Util.handlePlayPauseButtonAction(it) }
    }

    fun setPlayMode(mode: PlayMode) {
        controller?.run {
            shuffleModeEnabled = mode.shuffle
            repeatMode = mode.repeat.player
        }
    }

    /** Pauses after [minutes]; a new timer replaces the one that's set. */
    fun sleepIn(minutes: Int) {
        cancelSleepTimer()
        val until = SystemClock.elapsedRealtime() + minutes * 60_000L
        _sleepTimer.value = SleepTimer.Until(until)
        sleepJob = scope.launch {
            delay(until - SystemClock.elapsedRealtime())
            controller?.pause()
            _sleepTimer.value = null
        }
    }

    /** Pauses when the track playing now ends. */
    fun sleepAtEndOfTrack() {
        cancelSleepTimer()
        val c = controller ?: return
        c.sendCustomCommand(PlaybackService.PAUSE_AT_END_COMMAND, bundleOf(PlaybackService.EXTRA_ENABLED to true))
        _sleepTimer.value = SleepTimer.EndOfTrack
    }

    fun cancelSleepTimer() {
        sleepJob?.cancel()
        sleepJob = null
        if (_sleepTimer.value == SleepTimer.EndOfTrack) {
            controller?.sendCustomCommand(PlaybackService.PAUSE_AT_END_COMMAND, bundleOf(PlaybackService.EXTRA_ENABLED to false))
        }
        _sleepTimer.value = null
    }

    fun seekTo(positionMs: Long) {
        controller?.seekTo(positionMs)
    }

    /** Stops and unloads; the bar and the notification go away. */
    fun close() {
        cancelSleepTimer()
        controller?.run {
            stop()
            clearMediaItems()
        }
    }

    fun currentPosition(): Long = controller?.currentPosition ?: 0L

    /** Video is only decoded while the full-screen player shows it. */
    fun setVideoEnabled(enabled: Boolean) {
        controller?.setVideoEnabled(enabled)
    }

    private fun Player.setVideoEnabled(enabled: Boolean) {
        val disabled = C.TRACK_TYPE_VIDEO in trackSelectionParameters.disabledTrackTypes
        if (disabled == !enabled) return
        trackSelectionParameters = trackSelectionParameters.buildUpon()
            .setTrackTypeDisabled(C.TRACK_TYPE_VIDEO, !enabled)
            .build()
    }

    private fun mediaItemFor(media: PlayableMedia): MediaItem =
        MediaItem.Builder()
            .setMediaId(media.id)
            .setUri(media.uri)
            .setMimeType(media.mimeType)
            .setMediaMetadata(metadataFor(media))
            .build()

    /** Carries everything [PlayableMedia] holds, so the queue can be read back from the controller. */
    private fun metadataFor(media: PlayableMedia): MediaMetadata =
        MediaMetadata.Builder()
            .setTitle(media.title)
            .setArtist(media.artist)
            .setArtworkUri(media.artworkUri?.toUri())
            .setExtras(
                Bundle().apply {
                    putString(EXTRA_URI, media.uri)
                    putBoolean(EXTRA_IS_VIDEO, media.isVideo)
                    putString(EXTRA_MIME_TYPE, media.mimeType)
                    media.durationMs?.let { putLong(EXTRA_DURATION_MS, it) }
                },
            )
            .build()

    private fun MediaItem.toPlayable(): PlayableMedia {
        val extras = mediaMetadata.extras
        return PlayableMedia(
            id = mediaId,
            uri = extras?.getString(EXTRA_URI) ?: localConfiguration?.uri?.toString().orEmpty(),
            title = mediaMetadata.title?.toString().orEmpty(),
            artist = mediaMetadata.artist?.toString(),
            artworkUri = mediaMetadata.artworkUri?.toString(),
            isVideo = extras?.getBoolean(EXTRA_IS_VIDEO) ?: false,
            mimeType = extras?.getString(EXTRA_MIME_TYPE),
            durationMs = extras?.takeIf { it.containsKey(EXTRA_DURATION_MS) }?.getLong(EXTRA_DURATION_MS),
        )
    }

    private fun withController(action: (MediaController) -> Unit) {
        controller?.let {
            action(it)
            return
        }
        pending += action
        if (connecting != null) return
        val token = SessionToken(context, ComponentName(context, PlaybackService::class.java))
        val future = MediaController.Builder(context, token)
            .setListener(object : MediaController.Listener {
                override fun onDisconnected(controller: MediaController) = reset()
            })
            .buildAsync()
        connecting = future
        future.addListener({
            val connected = try {
                future.get()
            } catch (e: Exception) {
                Log.w(TAG, "Couldn't connect to the player", e)
                connecting = null
                pending.clear()
                return@addListener
            }
            connecting = null
            controller = connected
            connected.addListener(listener)
            _player.value = connected
            val actions = pending.toList()
            pending.clear()
            actions.forEach { it(connected) }
            publish(connected)
        }, ContextCompat.getMainExecutor(context))
    }

    private fun reset() {
        sleepJob?.cancel()
        sleepJob = null
        _sleepTimer.value = null
        controller?.removeListener(listener)
        controller = null
        _player.value = null
        _state.value = null
    }

    /** Notes the current song in Recently played once it starts playing. */
    private fun notePlayed(player: Player) {
        if (!player.isPlaying) return
        val item = player.currentMediaItem ?: return
        if (item.mediaId == lastPlayedId) return
        lastPlayedId = item.mediaId
        val media = item.toPlayable()
        scope.launch { recentPlays.record(media) }
    }

    private fun publish(player: Player) {
        if (player.currentMediaItem == null || player.mediaItemCount == 0) {
            _state.value = null
            return
        }
        _state.value = PlayerState(
            queue = List(player.mediaItemCount) { index -> player.getMediaItemAt(index).toPlayable() },
            playOrder = playOrder(player),
            currentIndex = player.currentMediaItemIndex,
            showPlay = Util.shouldShowPlayButton(player),
            isPlaying = player.isPlaying,
            durationMs = player.duration.takeIf { d -> d != C.TIME_UNSET && d > 0 } ?: 0L,
            hasNext = player.hasNextMediaItem(),
            hasPrevious = player.isCommandAvailable(Player.COMMAND_SEEK_TO_PREVIOUS),
            shuffle = player.shuffleModeEnabled,
            repeat = RepeatMode.of(player.repeatMode),
        )
    }

    /** The queue's indexes in the order they'll play: shuffled when shuffle is on. */
    private fun playOrder(player: Player): List<Int> {
        val timeline = player.currentTimeline
        val count = player.mediaItemCount
        if (timeline.windowCount != count) return List(count) { it }
        val shuffle = player.shuffleModeEnabled
        val order = ArrayList<Int>(count)
        var index = timeline.getFirstWindowIndex(shuffle)
        while (index != C.INDEX_UNSET && order.size < count) {
            order += index
            index = timeline.getNextWindowIndex(index, Player.REPEAT_MODE_OFF, shuffle)
        }
        return if (order.size == count) order else List(count) { it }
    }

    private companion object {
        const val TAG = "PlayerConnection"
        const val EXTRA_URI = "uri"
        const val EXTRA_IS_VIDEO = "is_video"
        const val EXTRA_MIME_TYPE = "mime_type"
        const val EXTRA_DURATION_MS = "duration_ms"
    }
}
