package com.kwan.multidownloader.ui.player

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.kwan.multidownloader.R
import com.kwan.multidownloader.ui.components.AppBottomSheet
import com.kwan.multidownloader.ui.components.LocalGlassEnabled
import com.kwan.multidownloader.ui.components.LocalPlayingMedia
import com.kwan.multidownloader.ui.components.MediaThumbnail
import com.kwan.multidownloader.ui.components.NowPlayingBars
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState

/**
 * Up next: everything queued, in play order, with the current one marked. Tap one to play it,
 * ✕ to take it out, or drag the handle to move it; the player reorders once the finger lifts.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QueueSheet(
    queue: List<QueueEntry>,
    currentIndex: Int,
    reorderable: Boolean,
    onPlay: (index: Int) -> Unit,
    onRemove: (index: Int) -> Unit,
    onMove: (from: Int, to: Int) -> Unit,
    onDismiss: () -> Unit,
) {
    // The order shown, changed live while dragging; back in step with the player whenever it changes.
    var order by remember(queue) { mutableStateOf(queue) }
    var dragFrom by remember { mutableIntStateOf(-1) }
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = queue.indexOfFirst { it.index == currentIndex }.coerceAtLeast(0))
    val reorderState = rememberReorderableLazyListState(listState) { from, to ->
        order = order.toMutableList().apply { add(to.index, removeAt(from.index)) }
    }

    AppBottomSheet(onDismissRequest = onDismiss) {
        Text(
            stringResource(R.string.queue_title),
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.padding(start = 24.dp, end = 24.dp, bottom = 8.dp),
        )
        LazyColumn(state = listState, modifier = Modifier.fillMaxWidth()) {
            items(order, key = { it.media.id }) { entry ->
                ReorderableItem(reorderState, key = entry.media.id) { dragging ->
                    val current = entry.index == currentIndex
                    // On glass, rows are see-through except the one being dragged.
                    val glass = LocalGlassEnabled.current
                    Surface(
                        color = when {
                            !glass -> MaterialTheme.colorScheme.surface
                            dragging -> MaterialTheme.colorScheme.surfaceContainerHigh
                            else -> Color.Transparent
                        },
                        shadowElevation = if (dragging) 4.dp else 0.dp,
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onPlay(entry.index) }
                                .padding(start = 4.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            // With shuffle on, the list is the shuffled play order, which can't be rearranged by hand.
                            if (reorderable) {
                                IconButton(
                                    onClick = {},
                                    modifier = Modifier.draggableHandle(
                                        onDragStarted = { dragFrom = entry.index },
                                        onDragStopped = {
                                            // The player's index of whatever was at the spot it was dropped on.
                                            val to = queue.getOrNull(order.indexOf(entry))?.index
                                            if (dragFrom >= 0 && to != null && to != dragFrom) onMove(dragFrom, to)
                                            dragFrom = -1
                                        },
                                    ),
                                ) {
                                    Icon(Icons.Filled.DragHandle, contentDescription = stringResource(R.string.queue_reorder))
                                }
                            } else {
                                Spacer(Modifier.width(12.dp))
                            }
                            MediaThumbnail(entry.media, Modifier.size(40.dp), markPlaying = false)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    entry.media.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (current) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    listOfNotNull(entry.media.artist, entry.media.formatLabel).joinToString(" · "),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            if (current) {
                                // Same width as the ✕ button, so titles line up. Moving bars while it plays.
                                val label = stringResource(R.string.queue_playing)
                                Box(
                                    modifier = Modifier.size(48.dp).semantics { contentDescription = label },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    NowPlayingBars(
                                        moving = LocalPlayingMedia.current?.moving == true,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            } else {
                                IconButton(onClick = { onRemove(entry.index) }) {
                                    Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.queue_remove))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
