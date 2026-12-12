package com.kwan.multidownloader.ui.downloads

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.SearchBarDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kwan.multidownloader.R
import com.kwan.multidownloader.data.db.DownloadEntity
import com.kwan.multidownloader.domain.MediaType
import com.kwan.multidownloader.domain.Status
import com.kwan.multidownloader.share.ShareIntents
import com.kwan.multidownloader.ui.components.AppDropdownMenu
import com.kwan.multidownloader.ui.components.LocalBottomContentPadding
import com.kwan.multidownloader.ui.components.LocalGlassEnabled
import com.kwan.multidownloader.ui.components.LocalTopContentPadding
import com.kwan.multidownloader.ui.components.MediaThumbnail
import com.kwan.multidownloader.ui.components.TopBarOverContent
import com.kwan.multidownloader.ui.components.animatedTopBarColor
import com.kwan.multidownloader.ui.components.dropUnlessResumed
import com.kwan.multidownloader.ui.components.errorText
import com.kwan.multidownloader.ui.components.formatDate
import com.kwan.multidownloader.ui.components.formatSize
import com.kwan.multidownloader.ui.components.statusLabel
import com.kwan.multidownloader.ui.components.topBarHeight
import com.kwan.multidownloader.ui.theme.softTint
import com.kwan.multidownloader.work.DownloadNotifications

@Composable
fun DownloadsScreen(
    viewModel: DownloadsViewModel,
    onPlay: (DownloadEntity) -> Unit,
    onAddToQueue: (List<DownloadEntity>) -> Unit,
    onPlayNext: (List<DownloadEntity>) -> Unit,
    modifier: Modifier = Modifier,
) {
    val selected by viewModel.selectedTab.collectAsStateWithLifecycle()
    val items by viewModel.tabs.getValue(selected).collectAsStateWithLifecycle()
    val selection by viewModel.selection.collectAsStateWithLifecycle()
    val typeFilter by viewModel.typeFilter.collectAsStateWithLifecycle()
    val hidesSome by viewModel.hidesSome.getValue(selected).collectAsStateWithLifecycle()
    val searchResults by viewModel.searchResults.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val selecting = selection.isNotEmpty()

    BackHandler(enabled = selecting) { viewModel.clearSelection() }

    // Like the other screens' top bars: the search bar, the tabs and the status bar behind them turn
    // surfaceContainerHigh while the list is scrolled. Read from the list itself, as this top area isn't
    // a TopAppBar (Material 3 only tints its search bar along with hiding it on scroll).
    val listState = rememberLazyListState()
    val scrolled by remember { derivedStateOf { listState.canScrollBackward } }
    val topColor = animatedTopBarColor(scrolled && items.isNotEmpty())

    val glass = LocalGlassEnabled.current
    // Glass: the list scrolls under the search bar and tabs, which are glass over it.
    TopBarOverContent(
        modifier = modifier.fillMaxSize(),
        top = {
            Column {
                // The app has no shared top bar here: search, or the selection bar while selecting. Drawn behind
                // the status bar, which the app's Scaffold leaves to this screen.
                Column(
                    modifier = Modifier
                        .background(
                            when {
                                selecting -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = if (glass) 0.6f else 1f)
                                glass -> Color.Transparent
                                else -> topColor
                            },
                        )
                        .windowInsetsPadding(TopAppBarDefaults.windowInsets),
                ) {
                    if (!selecting) {
                        DownloadsSearchBar(
                            onQueryChange = viewModel::setQuery,
                            results = searchResults,
                            scrolled = scrolled && items.isNotEmpty(),
                            actions = { TypeFilterMenu(selected = typeFilter, onSelect = viewModel::setTypeFilter) },
                        ) { item ->
                            // Selection is a Completed-tab mode, so results only get the row actions.
                            DownloadRow(
                                item,
                                rowActions(item, viewModel, context, onAddToQueue = { onAddToQueue(listOf(it)) }, onPlayNext = { onPlayNext(listOf(it)) }),
                                selected = null,
                                onClick = { if (item.isPlayable) onPlay(item) },
                                onLongClick = {},
                            )
                            HorizontalDivider()
                        }
                    } else {
                        SelectionBar(
                            count = selection.size,
                            onClear = viewModel::clearSelection,
                            onShare = {
                                val files = items.filter { it.id in selection }.mapNotNull { item ->
                                    item.contentUri?.let { it.toUri() to (item.mimeType ?: item.type.mimeType) }
                                }
                                context.startSafely(ShareIntents.shareMultiple(files))
                            }.dropUnlessResumed(),
                            onAddToQueue = {
                                onAddToQueue(items.filter { it.id in selection })
                                viewModel.clearSelection()
                            },
                            onDelete = viewModel::askDeleteSelected,
                        )
                    }
                }
                PrimaryTabRow(selectedTabIndex = selected.ordinal, containerColor = if (glass) Color.Transparent else topColor) {
                    DownloadsTab.entries.forEach { tab ->
                        Tab(
                            selected = tab == selected,
                            onClick = { viewModel.selectTab(tab) },
                            text = { Text(stringResource(tab.titleRes)) },
                        )
                    }
                }
            }
        },
    ) {
        if (items.isEmpty()) {
            Box(modifier = Modifier.padding(top = LocalTopContentPadding.current)) {
                EmptyTab(selected, filtered = hidesSome)
            }
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(top = LocalTopContentPadding.current, bottom = LocalBottomContentPadding.current),
            ) {
                items(items, key = { it.id }) { item ->
                    // Only finished files can be multi-selected (long-press to start).
                    val selectable = item.status == Status.DONE && item.contentUri != null
                    DownloadRow(
                        item = item,
                        actions = if (selecting) emptyList() else rowActions(item, viewModel, context, onAddToQueue = { onAddToQueue(listOf(it)) }, onPlayNext = { onPlayNext(listOf(it)) }),
                        selected = if (selecting && selectable) item.id in selection else null,
                        onClick = {
                            when {
                                !selecting -> if (item.isPlayable) onPlay(item)
                                selectable -> viewModel.toggleSelection(item.id)
                            }
                        },
                        onLongClick = { if (selectable) viewModel.toggleSelection(item.id) },
                    )
                    HorizontalDivider()
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SelectionBar(count: Int, onClear: () -> Unit, onShare: () -> Unit, onAddToQueue: () -> Unit, onDelete: () -> Unit) {
    TopAppBar(
        title = { Text(pluralStringResource(R.plurals.share_selected, count, count)) },
        navigationIcon = {
            IconButton(onClick = onClear) {
                Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.share_clear_selection))
            }
        },
        actions = {
            IconButton(onClick = onAddToQueue) {
                Icon(Icons.AutoMirrored.Filled.PlaylistAdd, contentDescription = stringResource(R.string.action_add_to_queue))
            }
            IconButton(onClick = onShare) {
                Icon(Icons.Filled.Share, contentDescription = stringResource(R.string.action_share))
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Filled.Delete, contentDescription = stringResource(R.string.action_delete))
            }
        },
        windowInsets = WindowInsets(0),
        expandedHeight = topBarHeight(),
        // The area around it paints secondaryContainer, status bar included.
        colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
    )
}

/**
 * The search bar's file type filter: a tinted circle naming the current choice (All, MP3 or MP4),
 * opening a menu of the three with the current one ticked. The choice applies to every tab.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TypeFilterMenu(selected: MediaType?, onSelect: (MediaType?) -> Unit) {
    var open by remember { mutableStateOf(false) }
    val current = typeLabel(selected)
    val description = stringResource(R.string.filter_type, current)
    Box(modifier = Modifier.padding(horizontal = 4.dp)) {
        Surface(
            onClick = { open = true },
            shape = CircleShape,
            color = MaterialTheme.colorScheme.softTint,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
            // As tall as the search field beside it.
            modifier = Modifier.size(SearchBarDefaults.InputFieldHeight).semantics { contentDescription = description },
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(current, style = MaterialTheme.typography.labelMedium, maxLines = 1)
            }
        }
        AppDropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            listOf(null, MediaType.AUDIO_MP3, MediaType.VIDEO_MP4).forEach { type ->
                DropdownMenuItem(
                    text = { Text(typeLabel(type)) },
                    onClick = {
                        onSelect(type)
                        open = false
                    },
                    trailingIcon = if (type == selected) {
                        { Icon(Icons.Filled.Check, contentDescription = null) }
                    } else {
                        null
                    },
                    modifier = Modifier.semantics { this.selected = type == selected },
                )
            }
        }
    }
}

/** [filtered]: the tab has downloads, just none of the chosen file type. */
@Composable
private fun EmptyTab(tab: DownloadsTab, filtered: Boolean) {
    val icon = when (tab) {
        DownloadsTab.ACTIVE -> Icons.Filled.Download
        DownloadsTab.COMPLETED -> Icons.Filled.CheckCircle
        DownloadsTab.FAILED -> Icons.Filled.ErrorOutline
    }
    Column(
        modifier = Modifier.fillMaxSize().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.outline, modifier = Modifier.size(48.dp))
        Text(
            stringResource(if (filtered) R.string.empty_filtered else tab.emptyRes),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        if (tab == DownloadsTab.ACTIVE && !filtered) {
            Text(
                stringResource(R.string.empty_active_hint),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}

private val DownloadsTab.titleRes: Int
    get() = when (this) {
        DownloadsTab.ACTIVE -> R.string.tab_active
        DownloadsTab.COMPLETED -> R.string.tab_completed
        DownloadsTab.FAILED -> R.string.tab_failed
    }

private val DownloadsTab.emptyRes: Int
    get() = when (this) {
        DownloadsTab.ACTIVE -> R.string.empty_active
        DownloadsTab.COMPLETED -> R.string.empty_completed
        DownloadsTab.FAILED -> R.string.empty_failed
    }

/** [selected] is null outside selection mode (or for rows that can't be selected), else the checkbox state. */
@Composable
private fun DownloadRow(
    item: DownloadEntity,
    actions: List<RowAction>,
    selected: Boolean?,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    val context = LocalContext.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            // Less on the end, where the ⋮ button's own padding takes over.
            .padding(start = 16.dp, end = 4.dp, top = 12.dp, bottom = 12.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            if (selected != null) {
                Checkbox(checked = selected, onCheckedChange = null)
            }
            MediaThumbnail(item, Modifier.size(ThumbnailSize))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    item.title ?: item.sourceUrl,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                // Finished: when it finished, its size and type; otherwise when it was added, and the type.
                val subtitle = listOfNotNull(
                    formatDate(context, item.completedAt ?: item.createdAt),
                    item.sizeBytes?.takeIf { item.status == Status.DONE }?.let { formatSize(context, it) },
                    if (item.type == MediaType.AUDIO_MP3) "MP3" else "MP4",
                ).joinToString(" · ")
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            // Hidden while selecting, so a stray tap can't act on one row.
            if (actions.isNotEmpty()) RowMenu(item.title ?: item.sourceUrl, actions)
        }

        // Lined up with the title, past the logo, and short of the ⋮ button.
        val detailsPadding = Modifier.padding(start = ThumbnailSize + 12.dp, end = 12.dp)
        if (item.status.isActive) {
            ActiveProgress(item, detailsPadding)
        } else if (item.status != Status.DONE) {
            Text(
                if (item.status == Status.FAILED) errorText(LocalResources.current, item.errorKind, item.error)
                else statusLabel(item.status),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
                modifier = detailsPadding.padding(top = 8.dp),
            )
        }
    }
}

@Composable
private fun typeLabel(type: MediaType?): String = when (type) {
    null -> stringResource(R.string.filter_all)
    MediaType.AUDIO_MP3 -> "MP3"
    MediaType.VIDEO_MP4 -> "MP4"
}

private val ThumbnailSize = 48.dp

/** Finished, with a file to play. */
private val DownloadEntity.isPlayable: Boolean get() = status == Status.DONE && contentUri != null

@Composable
private fun ActiveProgress(item: DownloadEntity, modifier: Modifier = Modifier) {
    Column(modifier = modifier.padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        if (item.status == Status.DOWNLOADING) {
            LinearProgressIndicator(progress = { item.progress / 100f }, modifier = Modifier.fillMaxWidth())
        } else if (item.status != Status.PAUSED) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        }
        val details = listOfNotNull(
            statusLabel(item.status),
            "${item.progress.toInt()}%".takeIf { item.status == Status.DOWNLOADING || item.status == Status.PAUSED },
            item.speed?.takeIf { item.status == Status.DOWNLOADING },
            item.etaSec?.takeIf { item.status == Status.DOWNLOADING }
                ?.let { stringResource(R.string.eta, DownloadNotifications.formatEta(it)) },
        ).joinToString(" · ")
        Text(details, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
