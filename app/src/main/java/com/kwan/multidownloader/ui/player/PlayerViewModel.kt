package com.kwan.multidownloader.ui.player

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.Player
import com.kwan.multidownloader.data.DownloadRepository
import com.kwan.multidownloader.data.PlaylistRepository
import com.kwan.multidownloader.data.db.DownloadEntity
import com.kwan.multidownloader.data.db.PlaylistSummary
import com.kwan.multidownloader.playback.PlayableMedia
import com.kwan.multidownloader.playback.PlayerConnection
import com.kwan.multidownloader.playback.PlayMode
import com.kwan.multidownloader.playback.SleepTimer
import com.kwan.multidownloader.playback.toPlayable
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * What's in the player, with what the controls need. [download] is set when [media] is one of
 * the app's downloads (for its ⋮ menu), null for a phone file. [durationMs] is 0 until known.
 * [queue] is everything queued, in play order; [currentIndex] is the player's index of [media].
 */
data class NowPlaying(
    val media: PlayableMedia,
    val download: DownloadEntity?,
    val showPlay: Boolean,
    val isPlaying: Boolean,
    val durationMs: Long,
    val queue: List<QueueEntry>,
    val currentIndex: Int,
    val hasNext: Boolean,
    val hasPrevious: Boolean,
    val playMode: PlayMode,
)

/** Something queued, and its [index] in the player's queue. */
data class QueueEntry(val index: Int, val media: PlayableMedia)

/** The mini player bar and the full-screen player, app-wide. */
class PlayerViewModel(
    private val connection: PlayerConnection,
    repository: DownloadRepository,
    private val playlists: PlaylistRepository,
) : ViewModel() {

    /** The player's state next to every download, by download id. */
    private val loaded = combine(connection.state, repository.observeAll()) { state, all ->
        state to all.associateBy { it.id }
    }

    val nowPlaying: StateFlow<NowPlaying?> = loaded.map { (state, downloads) ->
        state ?: return@map null
        // A download is shown as it is now (a rename, say); a phone file as it was queued.
        fun fresh(media: PlayableMedia): PlayableMedia? =
            media.downloadId?.let { downloads[it]?.toPlayable() } ?: media.takeIf { it.downloadId == null }
        val current = fresh(state.current) ?: return@map null
        NowPlaying(
            media = current,
            download = current.downloadId?.let { downloads[it] },
            showPlay = state.showPlay,
            isPlaying = state.isPlaying,
            durationMs = state.durationMs,
            // In play order, so with shuffle on Up next shows what really comes next.
            queue = state.playOrder.mapNotNull { index -> fresh(state.queue[index])?.let { QueueEntry(index, it) } },
            currentIndex = state.currentIndex,
            hasNext = state.hasNext,
            hasPrevious = state.hasPrevious,
            playMode = PlayMode.of(state.shuffle, state.repeat),
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    private val currentId = nowPlaying.map { it?.media?.id }.distinctUntilChanged()

    /** Whether the song playing is in Favorites. */
    @OptIn(ExperimentalCoroutinesApi::class)
    val isFavorite: StateFlow<Boolean> = currentId
        .flatMapLatest { id -> id?.let(playlists::observeIsFavorite) ?: flowOf(false) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    /** The user's own playlists (not Favorites), for Add to playlist. */
    val userPlaylists: StateFlow<List<PlaylistSummary>> = playlists.observePlaylists()
        .map { all -> all.filterNot { it.isFavorites } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** The playlists the song playing is in. */
    @OptIn(ExperimentalCoroutinesApi::class)
    val playlistsWithCurrent: StateFlow<Set<Long>> = currentId
        .flatMapLatest { id -> id?.let(playlists::observePlaylistIdsContaining)?.map { it.toSet() } ?: flowOf(emptySet()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptySet())

    /** Into Favorites, or out of it if [isFavorite]. */
    fun toggleFavorite(media: PlayableMedia, isFavorite: Boolean) {
        viewModelScope.launch { playlists.toggleFavorite(media, isFavorite) }
    }

    /** Adds [media] to the playlist, or takes it out if [isIn]. */
    fun togglePlaylist(playlistId: Long, media: PlayableMedia, isIn: Boolean) {
        viewModelScope.launch {
            if (isIn) playlists.removeFrom(playlistId, media.id) else playlists.addTo(playlistId, media)
        }
    }

    /** Makes a playlist named [name] with [media] in it. */
    fun createPlaylistWith(name: String, media: PlayableMedia) {
        viewModelScope.launch { playlists.addTo(playlists.create(name), media) }
    }

    /** The sleep timer that's set, or null. */
    val sleepTimer: StateFlow<SleepTimer?> = connection.sleepTimer

    fun setPlayMode(mode: PlayMode) = connection.setPlayMode(mode)
    fun sleepIn(minutes: Int) = connection.sleepIn(minutes)
    fun sleepAtEndOfTrack() = connection.sleepAtEndOfTrack()
    fun cancelSleepTimer() = connection.cancelSleepTimer()

    /** For the video surface. */
    val player: StateFlow<Player?> = connection.player

    private val _expanded = MutableStateFlow(false)
    /** Whether the full-screen player is open (it only shows while something is loaded). */
    val expanded: StateFlow<Boolean> = _expanded.asStateFlow()

    init {
        // A deleted download (or one whose file went) leaves the queue, and the player closes once
        // nothing's left; a renamed one gets its new title in the notification. Phone files deleted
        // elsewhere just fail to play, and the player moves on.
        viewModelScope.launch {
            loaded.collect { (state, downloads) ->
                if (state == null) {
                    _expanded.value = false
                    return@collect
                }
                val gone = state.queue
                    .filter { media -> media.downloadId?.let { downloads[it]?.toPlayable() == null } == true }
                    .mapTo(HashSet()) { it.id }
                when {
                    gone.size == state.queue.mapTo(HashSet()) { it.id }.size -> connection.close()
                    gone.isNotEmpty() -> connection.removeFromQueue(gone)
                }
                state.queue.forEach { media ->
                    val now = media.downloadId?.let { downloads[it]?.toPlayable() } ?: return@forEach
                    if (now.title != media.title || now.artist != media.artist) connection.updateMetadata(now)
                }
            }
        }
    }

    /** Starts a new queue of [items] from [startIndex]. */
    fun play(items: List<PlayableMedia>, startIndex: Int = 0) = connection.play(items, startIndex)

    /** Adds to the end of Up next; returns how many were new to it. */
    fun addToQueue(items: List<PlayableMedia>): Int = connection.addToQueue(items)
    /** Right after the song playing now. */
    fun playNext(items: List<PlayableMedia>) = connection.playNext(items)
    fun playQueueItem(index: Int) = connection.playQueueItem(index)
    fun removeFromQueue(index: Int) = connection.removeFromQueue(index)
    fun moveInQueue(from: Int, to: Int) = connection.moveInQueue(from, to)
    fun next() = connection.next()
    fun previous() = connection.previous()
    fun togglePlayPause() = connection.togglePlayPause()
    fun seekTo(positionMs: Long) = connection.seekTo(positionMs)
    fun position(): Long = connection.currentPosition()
    fun setVideoEnabled(enabled: Boolean) = connection.setVideoEnabled(enabled)

    fun close() {
        _expanded.value = false
        connection.close()
    }

    fun expand() {
        _expanded.value = true
    }

    fun collapse() {
        _expanded.value = false
    }
}
