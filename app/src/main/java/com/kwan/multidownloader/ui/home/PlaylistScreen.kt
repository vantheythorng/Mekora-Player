package com.kwan.multidownloader.ui.home

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RemoveCircleOutline
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.kwan.multidownloader.R
import com.kwan.multidownloader.data.PlaylistRepository
import com.kwan.multidownloader.data.PlaylistSong
import com.kwan.multidownloader.data.db.PlaylistEntity
import com.kwan.multidownloader.playback.PlayableMedia
import com.kwan.multidownloader.ui.components.AppAlertDialog
import com.kwan.multidownloader.ui.components.AppButton
import com.kwan.multidownloader.ui.components.AppDropdownMenu
import com.kwan.multidownloader.ui.components.BackButton
import com.kwan.multidownloader.ui.components.ButtonKind
import com.kwan.multidownloader.ui.components.DialogAction
import com.kwan.multidownloader.ui.components.LocalBottomContentPadding
import com.kwan.multidownloader.ui.components.LocalGlassEnabled
import com.kwan.multidownloader.ui.components.LocalTopContentPadding
import com.kwan.multidownloader.ui.components.MediaThumbnail
import com.kwan.multidownloader.ui.components.TopBarOverContent
import com.kwan.multidownloader.ui.components.appTopBarColors
import com.kwan.multidownloader.ui.components.glassTopBarColors
import com.kwan.multidownloader.ui.components.topBarHeight
import com.kwan.multidownloader.ui.downloads.RowAction
import com.kwan.multidownloader.ui.downloads.RowMenu
import com.kwan.multidownloader.ui.player.PlaylistNameDialog
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel
import org.koin.core.parameter.parametersOf
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState

/** One playlist and its songs. */
class PlaylistViewModel(
    private val playlistId: Long,
    private val repository: PlaylistRepository,
) : ViewModel() {
    /** Loading until first read; [PlaylistState.Gone] once deleted. */
    val playlist: StateFlow<PlaylistState> = repository.observePlaylist(playlistId)
        .map { it?.let(PlaylistState::Loaded) ?: PlaylistState.Gone }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), PlaylistState.Loading)

    /** Null until loaded. */
    val songs: StateFlow<List<PlaylistSong>?> = repository.observeSongs(playlistId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun remove(mediaId: String) {
        viewModelScope.launch { repository.removeFrom(playlistId, mediaId) }
    }

    fun setOrder(mediaIds: List<String>) {
        viewModelScope.launch { repository.setOrder(playlistId, mediaIds) }
    }

    fun rename(name: String) {
        viewModelScope.launch { repository.rename(playlistId, name) }
    }

    fun delete() {
        viewModelScope.launch { repository.delete(playlistId) }
    }
}

sealed interface PlaylistState {
    data object Loading : PlaylistState
    data object Gone : PlaylistState
    data class Loaded(val playlist: PlaylistEntity) : PlaylistState
}

/**
 * A playlist: its own top bar (the name can change here) with Rename and Delete for the user's
 * own, Play all, then the songs. Tap one to play the playlist from there; drag the handle to
 * reorder (saved when the finger lifts). Songs that can't be found show greyed out and are
 * skipped. Goes back ([onGone]) once the playlist is deleted.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlaylistScreen(
    playlistId: Long,
    onBack: () -> Unit,
    onGone: () -> Unit,
    onPlay: (items: List<PlayableMedia>, startIndex: Int) -> Unit,
    /** Play all: always starts the list, even when its first song is already playing. */
    onPlayAll: (List<PlayableMedia>) -> Unit,
    onAddToQueue: (List<PlayableMedia>) -> Unit,
    onPlayNext: (List<PlayableMedia>) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: PlaylistViewModel = koinViewModel { parametersOf(playlistId) },
) {
    val state by viewModel.playlist.collectAsStateWithLifecycle()
    val songs by viewModel.songs.collectAsStateWithLifecycle()
    var renaming by rememberSaveable { mutableStateOf(false) }
    var confirmingDelete by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(state) {
        if (state == PlaylistState.Gone) onGone()
    }
    val playlist = (state as? PlaylistState.Loaded)?.playlist
    val name = when {
        playlist == null -> ""
        playlist.isFavorites -> stringResource(R.string.playlist_favorites)
        else -> playlist.name
    }

    val topBarScroll = TopAppBarDefaults.pinnedScrollBehavior()
    val glass = LocalGlassEnabled.current
    // Glass: the songs scroll under the bar, which is glass over them.
    TopBarOverContent(
        modifier = modifier.fillMaxSize().nestedScroll(topBarScroll.nestedScrollConnection),
        top = {
            TopAppBar(
                title = { Text(name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                navigationIcon = { BackButton(onBack) },
                actions = {
                    if (playlist != null && !playlist.isFavorites) {
                        PlaylistMenu(onRename = { renaming = true }, onDelete = { confirmingDelete = true })
                    }
                },
                // Behind the status bar (the app's Scaffold leaves it to this bar), so the tint reaches the top.
                windowInsets = TopAppBarDefaults.windowInsets,
                expandedHeight = topBarHeight(),
                colors = if (glass) glassTopBarColors() else appTopBarColors(),
                scrollBehavior = topBarScroll,
            )
        },
    ) {
        val loaded = songs
        when {
            playlist == null || loaded == null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            loaded.isEmpty() -> Box(Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
                Text(
                    stringResource(R.string.playlist_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
            else -> SongList(
                songs = loaded,
                onPlay = { song ->
                    val playable = loaded.filter { it.available }.map { it.media }
                    onPlay(playable, playable.indexOfFirst { it.id == song.media.id }.coerceAtLeast(0))
                },
                onPlayAll = { onPlayAll(loaded.filter { it.available }.map { it.media }) },
                onRemove = { viewModel.remove(it.media.id) },
                onAddToQueue = { onAddToQueue(listOf(it.media)) },
                onPlayNext = { onPlayNext(listOf(it.media)) },
                onReorder = viewModel::setOrder,
            )
        }
    }

    if (renaming && playlist != null) {
        PlaylistNameDialog(
            title = stringResource(R.string.playlist_rename),
            confirmLabel = stringResource(R.string.rename_save),
            initial = playlist.name,
            onConfirm = { newName ->
                renaming = false
                viewModel.rename(newName)
            },
            onDismiss = { renaming = false },
        )
    }

    if (confirmingDelete && playlist != null) {
        AppAlertDialog(
            onDismissRequest = { confirmingDelete = false },
            title = { Text(stringResource(R.string.playlist_delete)) },
            text = { Text(stringResource(R.string.playlist_delete_confirm, playlist.name)) },
            confirm = DialogAction(
                stringResource(R.string.action_delete),
                onClick = {
                    confirmingDelete = false
                    viewModel.delete()
                },
                destructive = true,
            ),
            dismiss = DialogAction(stringResource(R.string.action_cancel), { confirmingDelete = false }),
        )
    }
}

@Composable
private fun PlaylistMenu(onRename: () -> Unit, onDelete: () -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { open = true }) {
            Icon(Icons.Filled.MoreVert, contentDescription = stringResource(R.string.playlist_more))
        }
        AppDropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.playlist_rename)) },
                leadingIcon = { Icon(Icons.Filled.Edit, contentDescription = null) },
                onClick = {
                    open = false
                    onRename()
                },
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.playlist_delete)) },
                leadingIcon = { Icon(Icons.Filled.Delete, contentDescription = null) },
                onClick = {
                    open = false
                    onDelete()
                },
            )
        }
    }
}

@Composable
private fun SongList(
    songs: List<PlaylistSong>,
    onPlay: (PlaylistSong) -> Unit,
    onPlayAll: () -> Unit,
    onRemove: (PlaylistSong) -> Unit,
    onAddToQueue: (PlaylistSong) -> Unit,
    onPlayNext: (PlaylistSong) -> Unit,
    onReorder: (mediaIds: List<String>) -> Unit,
) {
    // The order shown, changed live while dragging; back in step whenever the saved order changes.
    var order by remember(songs) { mutableStateOf(songs) }
    val listState = rememberLazyListState()
    // The header is item 0, so songs are one further down the list than in [order].
    val reorderState = rememberReorderableLazyListState(listState) { from, to ->
        val fromIndex = order.indexOfFirst { it.media.id == from.key }
        val toIndex = order.indexOfFirst { it.media.id == to.key }
        if (fromIndex >= 0 && toIndex >= 0) order = order.toMutableList().apply { add(toIndex, removeAt(fromIndex)) }
    }
    val available = songs.count { it.available }

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = LocalTopContentPadding.current, bottom = LocalBottomContentPadding.current),
    ) {
        item(key = "header") {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    pluralStringResource(R.plurals.playlist_songs, songs.size, songs.size),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
                AppButton(kind = ButtonKind.TONAL, onClick = onPlayAll, enabled = available > 0) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(ButtonDefaults.IconSize))
                    Spacer(Modifier.width(ButtonDefaults.IconSpacing))
                    Text(stringResource(R.string.folder_play_all))
                }
            }
        }
        items(order, key = { it.media.id }) { song ->
            ReorderableItem(reorderState, key = song.media.id) { dragging ->
                Surface(shadowElevation = if (dragging) 4.dp else 0.dp) {
                    Column {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(enabled = song.available) { onPlay(song) }
                                .padding(start = 4.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            IconButton(
                                onClick = {},
                                modifier = Modifier.draggableHandle(
                                    onDragStopped = {
                                        val ids = order.map { it.media.id }
                                        if (ids != songs.map { it.media.id }) onReorder(ids)
                                    },
                                ),
                            ) {
                                Icon(Icons.Filled.DragHandle, contentDescription = stringResource(R.string.queue_reorder))
                            }
                            Row(
                                modifier = Modifier.weight(1f).alpha(if (song.available) 1f else 0.5f),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                MediaThumbnail(song.media, Modifier.size(48.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(song.media.title, style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        if (song.available) listOfNotNull(song.media.artist, song.media.formatLabel).joinToString(" · ")
                                        else stringResource(R.string.playlist_unavailable),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                            RowMenu(
                                song.media.title,
                                listOfNotNull(
                                    RowAction(Icons.Filled.PlayArrow, R.string.queue_play_next) { onPlayNext(song) }
                                        .takeIf { song.available },
                                    RowAction(Icons.AutoMirrored.Filled.PlaylistAdd, R.string.action_add_to_queue) { onAddToQueue(song) }
                                        .takeIf { song.available },
                                    RowAction(Icons.Filled.RemoveCircleOutline, R.string.playlist_remove_song) { onRemove(song) },
                                ),
                            )
                        }
                        HorizontalDivider()
                    }
                }
            }
        }
    }
}
