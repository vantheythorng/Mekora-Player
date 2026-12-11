package com.kwan.multidownloader.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kwan.multidownloader.data.DownloadRepository
import com.kwan.multidownloader.data.PlaylistRepository
import com.kwan.multidownloader.data.db.DownloadEntity
import com.kwan.multidownloader.data.db.PlaylistSummary
import com.kwan.multidownloader.data.device.DeviceFolder
import com.kwan.multidownloader.data.device.DeviceMediaRepository
import com.kwan.multidownloader.domain.Status
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** The Home tab: recent finished downloads, and the phone's audio folders once allowed. */
class HomeTabViewModel(
    downloads: DownloadRepository,
    private val device: DeviceMediaRepository,
    private val playlistRepository: PlaylistRepository,
) : ViewModel() {

    /** The runtime permission Home asks for to list the phone's audio. */
    val permission: String = device.permission

    private val _allowed = MutableStateFlow(device.hasPermission())
    val allowed: StateFlow<Boolean> = _allowed.asStateFlow()

    /** After the permission dialog, and whenever Home comes back (it may have changed in Settings). */
    fun refreshPermission() {
        _allowed.value = device.hasPermission()
    }

    /** The newest finished downloads, newest first. */
    val recent: StateFlow<List<DownloadEntity>> = downloads.observe(Status.COMPLETED)
        .map { all -> all.filter { it.contentUri != null }.sortedByDescending { it.completedAt ?: it.createdAt }.take(RECENT_COUNT) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** Saved clips, shown first among the folders even without the permission; null while there are none. */
    val clips: StateFlow<DeviceFolder?> = device.observeClipsFolder()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** The phone's other audio folders; null until loaded, or while not allowed. */
    @OptIn(ExperimentalCoroutinesApi::class)
    val folders: StateFlow<List<DeviceFolder>?> = _allowed
        .flatMapLatest { allowed -> if (allowed) device.observeFolders() else flowOf(null) }
        .combine(clips) { folders, clips -> folders?.filter { it.bucketId != clips?.bucketId } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** Favorites first, then the user's own. */
    val playlists: StateFlow<List<PlaylistSummary>> = playlistRepository.observePlaylists()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** Makes an empty playlist, then hands over its id. */
    fun createPlaylist(name: String, onCreated: (Long) -> Unit) {
        viewModelScope.launch { onCreated(playlistRepository.create(name)) }
    }

    private companion object {
        const val RECENT_COUNT = 10
    }
}
