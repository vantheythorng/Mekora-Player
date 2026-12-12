package com.kwan.multidownloader.ui.home

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.kwan.multidownloader.R
import com.kwan.multidownloader.data.DownloadRepository
import com.kwan.multidownloader.data.db.DownloadEntity
import com.kwan.multidownloader.domain.Status
import com.kwan.multidownloader.playback.PlayableMedia
import com.kwan.multidownloader.playback.toPlayable
import com.kwan.multidownloader.ui.downloads.DownloadsViewModel
import com.kwan.multidownloader.ui.downloads.rowActions
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import org.koin.androidx.compose.koinViewModel

/** Every finished download, newest first. */
class DownloadedTracksViewModel(downloads: DownloadRepository) : ViewModel() {
    /** Null until loaded. */
    val tracks: StateFlow<List<DownloadEntity>?> = downloads.observe(Status.COMPLETED)
        .map { all -> all.filter { it.contentUri != null }.sortedByDescending { it.completedAt ?: it.createdAt } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
}

/**
 * Home's See all: every finished download as a track list, newest first. Tapping one plays the
 * list from there; the ⋮ menu is the same as in Library.
 */
@Composable
fun DownloadedTracksScreen(
    downloadsViewModel: DownloadsViewModel,
    onPlay: (items: List<PlayableMedia>, startIndex: Int) -> Unit,
    /** Play all: always starts the list, even when its first song is already playing. */
    onPlayAll: (List<PlayableMedia>) -> Unit,
    onAddToQueue: (List<PlayableMedia>) -> Unit,
    onPlayNext: (List<PlayableMedia>) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: DownloadedTracksViewModel = koinViewModel(),
) {
    val downloads by viewModel.tracks.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val loaded = downloads

    when {
        loaded == null -> Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        loaded.isEmpty() -> Box(modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
            Text(
                stringResource(R.string.home_no_downloads),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        else -> {
            val byId = loaded.associateBy { PlayableMedia.downloadMediaId(it.id) }
            TrackList(
                tracks = loaded.mapNotNull { it.toPlayable() },
                onPlay = onPlay,
                onPlayAll = onPlayAll,
                actionsFor = { media ->
                    byId[media.id]?.let { item ->
                        rowActions(
                            item,
                            downloadsViewModel,
                            context,
                            onAddToQueue = { it.toPlayable()?.let { m -> onAddToQueue(listOf(m)) } },
                            onPlayNext = { it.toPlayable()?.let { m -> onPlayNext(listOf(m)) } },
                        )
                    }.orEmpty()
                },
                modifier = modifier,
            )
        }
    }
}
