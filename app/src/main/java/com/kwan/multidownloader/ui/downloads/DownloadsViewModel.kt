package com.kwan.multidownloader.ui.downloads

import android.util.Log
import androidx.core.net.toUri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kwan.multidownloader.data.AudioClipper
import com.kwan.multidownloader.data.DownloadRepository
import com.kwan.multidownloader.data.MediaStoreSaver
import com.kwan.multidownloader.data.RenameResult
import com.kwan.multidownloader.data.db.DownloadEntity
import com.kwan.multidownloader.domain.FileNames
import com.kwan.multidownloader.domain.MediaType
import com.kwan.multidownloader.domain.Status
import com.kwan.multidownloader.playback.PlayableMedia
import java.io.File
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class DownloadsTab(val statuses: Set<Status>) {
    ACTIVE(Status.ACTIVE),
    COMPLETED(Status.COMPLETED),
    FAILED(Status.FAILED_OR_CANCELLED),
}

/**
 * A Delete to confirm: [ids] to delete; [title] names a single download (null for a selection);
 * [hasFile] is false for one that never finished, which only leaves the list.
 */
data class DeleteRequest(
    val ids: List<String>,
    val title: String?,
    val hasFile: Boolean,
    val isSelection: Boolean = false,
)

/**
 * What a clip is cut from: a finished download or a file on the phone. [label] names it on the
 * sheet; [downloadId] is set for a download, whose saved file names the clip.
 */
data class ClipSource(
    val uri: String,
    val title: String?,
    val label: String,
    val hasVideo: Boolean,
    val downloadId: String? = null,
)

/**
 * The open Clip audio sheet for [source]. [durationMs] is 0 until known; [progress] is non-null while
 * the clip is being made; [failed] is set when the last try didn't work.
 */
data class ClipState(
    val source: ClipSource,
    val durationMs: Long,
    val startMs: Long,
    val endMs: Long,
    val progress: Float? = null,
    val failed: Boolean = false,
) {
    val lengthMs: Long get() = endMs - startMs
    val canSend: Boolean get() = progress == null && durationMs > 0 && lengthMs >= MIN_CLIP_MS

    companion object {
        const val MIN_CLIP_MS = 1_000L
        /** The range a new clip starts with, from the beginning. */
        const val DEFAULT_CLIP_MS = 30_000L
    }
}

/** A finished clip, ready for the share sheet. */
data class ClipReady(val file: File, val title: String?)

/** [name] is the file name without its [extension]; [error] is the last failed attempt, if any. */
data class RenameState(
    val id: String,
    val name: String,
    val extension: String,
    val error: RenameResult? = null,
    val saving: Boolean = false,
)

class DownloadsViewModel(
    private val repository: DownloadRepository,
    private val clipper: AudioClipper,
    private val saver: MediaStoreSaver,
) : ViewModel() {

    private val _typeFilter = MutableStateFlow<MediaType?>(null)
    /** File type shown on every tab; null shows all. */
    val typeFilter: StateFlow<MediaType?> = _typeFilter.asStateFlow()

    private val _query = MutableStateFlow("")

    fun setQuery(text: String) {
        _query.value = text
    }

    /** Downloads on any tab matching the search page's text, newest first; none while it's blank. */
    val searchResults: StateFlow<List<DownloadEntity>> =
        combine(repository.observeAll(), _query) { all, query ->
            val words = query.trim().split(WHITESPACE).filter { it.isNotEmpty() }
            if (words.isEmpty()) emptyList() else all.filter { it.matches(words) }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _selectedTab = MutableStateFlow(DownloadsTab.ACTIVE)
    /** The Library tab showing; a download notification can switch it. */
    val selectedTab: StateFlow<DownloadsTab> = _selectedTab.asStateFlow()

    /** Also clears the selection, which only ever covers one tab. */
    fun selectTab(tab: DownloadsTab) {
        if (_selectedTab.value != tab) clearSelection()
        _selectedTab.value = tab
    }

    /** Every download per tab, before the type filter. */
    private val unfiltered: Map<DownloadsTab, StateFlow<List<DownloadEntity>>> = DownloadsTab.entries.associateWith { tab ->
        repository.observe(tab.statuses).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    }

    val tabs: Map<DownloadsTab, StateFlow<List<DownloadEntity>>> = unfiltered.mapValues { (_, items) ->
        combine(items, _typeFilter) { all, type ->
            if (type == null) all else all.filter { it.type == type }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    }

    /** Whether the type filter hides downloads on a tab, so an empty list can say so. */
    val hidesSome: Map<DownloadsTab, StateFlow<Boolean>> = unfiltered.mapValues { (tab, items) ->
        combine(items, tabs.getValue(tab)) { all, shown -> all.size > shown.size }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)
    }

    /** Also clears the selection, so bulk share/delete never acts on rows the filter hides. */
    fun setTypeFilter(type: MediaType?) {
        _typeFilter.value = type
        clearSelection()
    }

    /** Multi-select on the Completed tab, for bulk share or delete. */
    private val _selection = MutableStateFlow<Set<String>>(emptySet())

    /** Ids still on the Completed tab; anything deleted meanwhile drops out. */
    val selection: StateFlow<Set<String>> =
        combine(_selection, tabs.getValue(DownloadsTab.COMPLETED)) { ids, completed ->
            ids intersect completed.mapTo(HashSet()) { it.id }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptySet())

    fun toggleSelection(id: String) = _selection.update { if (id in it) it - id else it + id }

    fun clearSelection() {
        _selection.value = emptySet()
    }

    private val _deleting = MutableStateFlow<DeleteRequest?>(null)
    /** A Delete waiting to be confirmed, or null. */
    val deleting: StateFlow<DeleteRequest?> = _deleting.asStateFlow()

    /** Asks before deleting one download (its ⋮ or Home's hold menu). */
    fun askDelete(item: DownloadEntity) {
        _deleting.value = DeleteRequest(listOf(item.id), title = item.title ?: item.sourceUrl, hasFile = item.contentUri != null)
    }

    /** Asks before deleting the selected downloads. */
    fun askDeleteSelected() {
        val ids = selection.value.toList().ifEmpty { return }
        _deleting.value = DeleteRequest(ids, title = null, hasFile = true, isSelection = true)
    }

    fun confirmDelete() {
        val request = _deleting.value ?: return
        _deleting.value = null
        if (request.isSelection) clearSelection()
        launch { request.ids.forEach { repository.delete(it, deleteFile = true) } }
    }

    /** Cancel: nothing is deleted, and a selection stays selected. */
    fun dismissDelete() {
        _deleting.value = null
    }

    private val _rename = MutableStateFlow<RenameState?>(null)
    /** The open Rename dialog, or null when it's closed. */
    val rename: StateFlow<RenameState?> = _rename.asStateFlow()

    fun startRename(id: String) = launch {
        val current = repository.fileName(id)
        if (current == null) {
            _rename.value = RenameState(id, name = "", extension = "", error = RenameResult.MISSING)
            return@launch
        }
        val dot = current.lastIndexOf('.')
        _rename.value = if (dot > 0) {
            RenameState(id, name = current.substring(0, dot), extension = current.substring(dot + 1))
        } else {
            RenameState(id, name = current, extension = "")
        }
    }

    fun confirmRename(newName: String) {
        val state = _rename.value ?: return
        if (state.saving) return
        _rename.value = state.copy(saving = true, error = null)
        launch {
            val result = repository.rename(state.id, newName)
            _rename.update { open ->
                when {
                    open?.id != state.id -> open
                    result == RenameResult.RENAMED || result == RenameResult.UNCHANGED -> null
                    else -> open.copy(saving = false, error = result)
                }
            }
        }
    }

    fun clearRenameError() = _rename.update { it?.copy(error = null) }

    fun dismissRename() {
        _rename.value = null
    }

    private val _clip = MutableStateFlow<ClipState?>(null)
    /** The open Clip audio sheet, or null when it's closed. */
    val clip: StateFlow<ClipState?> = _clip.asStateFlow()

    private val _clipReady = Channel<ClipReady>(Channel.BUFFERED)
    /** Each finished clip, once, for the screen to share. */
    val clipReady: Flow<ClipReady> = _clipReady.receiveAsFlow()

    private var clipJob: Job? = null

    fun startClip(item: DownloadEntity) {
        val uri = item.contentUri ?: return
        val source = ClipSource(uri, item.title, label = item.title ?: item.sourceUrl, hasVideo = item.type == MediaType.VIDEO_MP4, downloadId = item.id)
        openClip(source, durationMs = (item.durationSec ?: 0) * 1000L)
    }

    /** A file on the phone, from a folder or the player. */
    fun startClip(media: PlayableMedia) {
        openClip(ClipSource(media.uri, media.title, label = media.title, hasVideo = media.isVideo), durationMs = media.durationMs ?: 0)
    }

    private fun openClip(source: ClipSource, durationMs: Long) {
        _clip.value = ClipState(source, durationMs, startMs = 0, endMs = minOf(durationMs, ClipState.DEFAULT_CLIP_MS))
    }

    /** The player's exact length replaces the one from the site; the range stays inside it. */
    fun setClipDuration(durationMs: Long) = _clip.update { state ->
        when {
            state == null || durationMs <= 0 || durationMs == state.durationMs -> state
            state.durationMs == 0L -> state.copy(durationMs = durationMs, startMs = 0, endMs = minOf(durationMs, ClipState.DEFAULT_CLIP_MS))
            else -> {
                val end = state.endMs.coerceAtMost(durationMs)
                state.copy(durationMs = durationMs, startMs = state.startMs.coerceAtMost(end), endMs = end)
            }
        }
    }

    /** Snapped to whole seconds (the very end excepted), so the labels show exactly what's sent. */
    fun setClipRange(startMs: Long, endMs: Long) = _clip.update { state ->
        if (state == null || state.progress != null) return@update state
        fun snap(ms: Long) = ((ms + 500) / 1000 * 1000).coerceIn(0, state.durationMs)
        val end = if (endMs >= state.durationMs) state.durationMs else snap(endMs)
        state.copy(startMs = snap(startMs).coerceAtMost(end), endMs = end, failed = false)
    }

    private val _clipSaved = Channel<String>(Channel.BUFFERED)
    /** The folder each saved clip went to, once, for the screen to say so. */
    val clipSaved: Flow<String> = _clipSaved.receiveAsFlow()

    /** Makes the clip, then opens the share sheet for it. */
    fun sendClip() = makeClip { state, file -> _clipReady.send(ClipReady(file, state.source.title)) }

    /** Makes the clip and keeps it in Music/MekoraPlayer/Clips, named after the song and the range. */
    fun saveClip() = makeClip { state, file ->
        val name = "${file.nameWithoutExtension} (${clipLabel(state.startMs)}-${clipLabel(state.endMs)}).$CLIP_EXTENSION"
        saver.saveClip(file, name, AudioClipper.MIME_TYPE)
        _clipSaved.send(MediaStoreSaver.CLIPS_PATH)
    }

    private fun makeClip(then: suspend (ClipState, File) -> Unit) {
        val state = _clip.value?.takeIf { it.canSend } ?: return
        val uri = state.source.uri.toUri()
        _clip.value = state.copy(progress = 0f, failed = false)
        clipJob = viewModelScope.launch {
            try {
                // A download: same name as its saved file, as an .m4a. A phone file, or a download whose
                // file can't be read: the title.
                val name = state.source.downloadId?.let { repository.fileName(it) }
                    ?.substringBeforeLast('.')?.takeIf { it.isNotBlank() }
                    ?.let { "$it.$CLIP_EXTENSION" }
                    ?: FileNames.forTitle(state.source.title, fallback = "Clip", extension = CLIP_EXTENSION)
                val file = clipper.clip(
                    source = uri,
                    hasVideo = state.source.hasVideo,
                    startMs = state.startMs,
                    endMs = state.endMs,
                    name = name,
                    onProgress = { p -> _clip.update { it?.copy(progress = p) } },
                )
                then(state, file)
                _clip.value = null
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Clipping ${state.source.downloadId ?: "a phone file"} failed", e)
                _clip.update { it?.copy(progress = null, failed = true) }
            }
        }
    }

    /** Closing the sheet also stops a clip that's still being made. */
    fun dismissClip() {
        clipJob?.cancel()
        clipJob = null
        _clip.value = null
    }

    fun pause(id: String) = launch { repository.pause(id) }
    fun resume(id: String) = launch { repository.resume(id) }
    fun cancel(id: String) = launch { repository.cancel(id) }
    fun retry(id: String) = launch { repository.retry(id) }
    private fun launch(block: suspend () -> Unit) {
        viewModelScope.launch { block() }
    }

    /** 1m05s style: no colons, which some file managers can't show in names. */
    private fun clipLabel(ms: Long): String {
        val seconds = ms / 1000
        return if (seconds >= 60) "%dm%02ds".format(seconds / 60, seconds % 60) else "${seconds}s"
    }

    private companion object {
        const val TAG = "DownloadsViewModel"
        const val CLIP_EXTENSION = "m4a"
    }
}

private val WHITESPACE = Regex("""\s+""")

/** Every word appears in the title (or the link, before the title is known) or the uploader, ignoring case. */
private fun DownloadEntity.matches(words: List<String>): Boolean = words.all { word ->
    (title ?: sourceUrl).contains(word, ignoreCase = true) || uploader?.contains(word, ignoreCase = true) == true
}
