package com.kwan.multidownloader.ui.home

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.kwan.multidownloader.data.DownloadRepository
import com.kwan.multidownloader.data.device.DeviceMediaRepository
import com.kwan.multidownloader.data.device.downloadsByStoreId
import com.kwan.multidownloader.data.device.toPlayable
import com.kwan.multidownloader.domain.Status
import com.kwan.multidownloader.playback.PlayableMedia
import com.kwan.multidownloader.ui.downloads.mediaActions
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import org.koin.androidx.compose.koinViewModel
import org.koin.core.parameter.parametersOf

/** One phone folder's audio, by title; the app's own downloads in it play as downloads. */
class FolderViewModel(
    bucketId: Long,
    device: DeviceMediaRepository,
    downloads: DownloadRepository,
) : ViewModel() {
    /** Null until loaded. */
    val tracks: StateFlow<List<PlayableMedia>?> =
        combine(device.observeFolder(bucketId), downloads.observe(Status.COMPLETED)) { tracks, done ->
            val byStoreId = downloadsByStoreId(done)
            tracks.map { it.toPlayable(byStoreId) }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
}

/**
 * A phone folder: Play all, then its tracks. Tapping one plays the folder in order from there.
 * Its files are never changed: the ⋮ menu has Play next, Add to queue, Share, Open with and Clip
 * audio ([onClip], which makes a new file). Goes back by
 * itself ([onEmpty]) if the folder ends up with nothing in it.
 */
@Composable
fun FolderScreen(
    bucketId: Long,
    onPlay: (items: List<PlayableMedia>, startIndex: Int) -> Unit,
    /** Play all: always starts the list, even when its first song is already playing. */
    onPlayAll: (List<PlayableMedia>) -> Unit,
    onAddToQueue: (List<PlayableMedia>) -> Unit,
    onPlayNext: (List<PlayableMedia>) -> Unit,
    onClip: (PlayableMedia) -> Unit,
    onEmpty: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: FolderViewModel = koinViewModel { parametersOf(bucketId) },
) {
    val tracks by viewModel.tracks.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val loaded = tracks

    LaunchedEffect(loaded) {
        if (loaded != null && loaded.isEmpty()) onEmpty()
    }

    if (loaded == null) {
        Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        return
    }

    TrackList(
        tracks = loaded,
        onPlay = onPlay,
        onPlayAll = onPlayAll,
        actionsFor = { media ->
            mediaActions(
                media,
                context,
                onAddToQueue = { onAddToQueue(listOf(it)) },
                onPlayNext = { onPlayNext(listOf(it)) },
                onClip = onClip,
            )
        },
        modifier = modifier,
    )
}
