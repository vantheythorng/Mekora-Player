package com.kwan.multidownloader.ui.home

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.kwan.multidownloader.R
import com.kwan.multidownloader.playback.PlayableMedia
import com.kwan.multidownloader.ui.components.AppButton
import com.kwan.multidownloader.ui.components.ButtonKind
import com.kwan.multidownloader.ui.components.LocalBottomContentPadding
import com.kwan.multidownloader.ui.components.LocalTopContentPadding
import com.kwan.multidownloader.ui.components.MediaThumbnail
import com.kwan.multidownloader.ui.components.formatDuration
import com.kwan.multidownloader.ui.downloads.RowAction
import com.kwan.multidownloader.ui.downloads.RowMenu

/**
 * A list of tracks: a count and Play all, then one row each with a ⋮ menu of [actionsFor].
 * Tapping a row plays the whole list from there.
 */
@Composable
fun TrackList(
    tracks: List<PlayableMedia>,
    onPlay: (items: List<PlayableMedia>, startIndex: Int) -> Unit,
    /** Play all: always starts the list, even when its first song is already playing. */
    onPlayAll: (List<PlayableMedia>) -> Unit,
    actionsFor: (PlayableMedia) -> List<RowAction>,
    modifier: Modifier = Modifier,
) {
    LazyColumn(modifier = modifier.fillMaxSize(), contentPadding = PaddingValues(top = LocalTopContentPadding.current, bottom = LocalBottomContentPadding.current)) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    pluralStringResource(R.plurals.home_tracks, tracks.size, tracks.size),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
                AppButton(kind = ButtonKind.TONAL, onClick = { onPlayAll(tracks) }, enabled = tracks.isNotEmpty()) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(ButtonDefaults.IconSize))
                    Spacer(Modifier.width(ButtonDefaults.IconSpacing))
                    Text(stringResource(R.string.folder_play_all))
                }
            }
        }
        itemsIndexed(tracks, key = { _, media -> media.id }) { index, media ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onPlay(tracks, index) }
                    .padding(start = 16.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                MediaThumbnail(media, Modifier.size(48.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(media.title, style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Text(
                        listOfNotNull(media.artist, media.formatLabel, media.durationMs?.let { formatDuration((it / 1000).toInt()) })
                            .joinToString(" · "),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                RowMenu(media.title, actionsFor(media))
            }
            HorizontalDivider()
        }
    }
}
