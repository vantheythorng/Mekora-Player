package com.kwan.multidownloader.ui.home

import android.content.Intent
import android.provider.Settings
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import androidx.core.net.toUri
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kwan.multidownloader.R
import com.kwan.multidownloader.data.db.DownloadEntity
import com.kwan.multidownloader.data.db.PlaylistSummary
import com.kwan.multidownloader.data.device.DeviceFolder
import com.kwan.multidownloader.playback.PlayableMedia
import com.kwan.multidownloader.playback.toPlayable
import com.kwan.multidownloader.ui.components.AppButton
import com.kwan.multidownloader.ui.components.AppDropdownMenu
import com.kwan.multidownloader.ui.components.Artwork
import com.kwan.multidownloader.ui.components.AudioArt
import com.kwan.multidownloader.ui.components.ButtonKind
import com.kwan.multidownloader.ui.components.GlassSurface
import com.kwan.multidownloader.ui.components.LocalBottomContentPadding
import com.kwan.multidownloader.ui.components.LocalGlassEnabled
import com.kwan.multidownloader.ui.components.LocalTopContentPadding
import com.kwan.multidownloader.ui.components.MediaThumbnail
import com.kwan.multidownloader.ui.components.dropUnlessResumed
import com.kwan.multidownloader.ui.downloads.DownloadsViewModel
import com.kwan.multidownloader.ui.downloads.RowAction
import com.kwan.multidownloader.ui.downloads.mediaActions
import com.kwan.multidownloader.ui.downloads.rowActions
import com.kwan.multidownloader.ui.player.PlaylistNameDialog
import org.koin.androidx.compose.koinViewModel

/**
 * The Home tab: rows of recently played songs and recent downloads (See all opens Library),
 * playlists, then the phone's folders that hold audio. Listing the phone's audio needs a
 * permission, asked for here with a card. Holding a song opens a short menu (see [homeActions]);
 * its Clip audio sheet comes from [downloadsViewModel], shown at the app root.
 */
@Composable
fun HomeTab(
    onPlay: (items: List<PlayableMedia>, startIndex: Int) -> Unit,
    onPlayNext: (List<PlayableMedia>) -> Unit,
    onAddToQueue: (List<PlayableMedia>) -> Unit,
    onOpenFolder: (DeviceFolder) -> Unit,
    onSeeAllDownloads: () -> Unit,
    onOpenPlaylist: (id: Long) -> Unit,
    downloadsViewModel: DownloadsViewModel,
    modifier: Modifier = Modifier,
    viewModel: HomeTabViewModel = koinViewModel(),
) {
    val allowed by viewModel.allowed.collectAsStateWithLifecycle()
    val recent by viewModel.recent.collectAsStateWithLifecycle()
    val recentlyPlayed by viewModel.recentlyPlayed.collectAsStateWithLifecycle()
    val folders by viewModel.folders.collectAsStateWithLifecycle()
    val clips = viewModel.clips.collectAsStateWithLifecycle().value?.copy(name = stringResource(R.string.home_clips))
    val playlists by viewModel.playlists.collectAsStateWithLifecycle()
    var naming by rememberSaveable { mutableStateOf(false) }
    val context = LocalContext.current
    fun downloadActions(item: DownloadEntity) = homeActions(
        rowActions(
            item,
            downloadsViewModel,
            context,
            onAddToQueue = { it.toPlayable()?.let { m -> onAddToQueue(listOf(m)) } },
            onPlayNext = { it.toPlayable()?.let { m -> onPlayNext(listOf(m)) } },
        ),
    )
    fun phoneFileActions(media: PlayableMedia) = homeActions(
        mediaActions(
            media,
            context,
            onAddToQueue = { onAddToQueue(listOf(it)) },
            onPlayNext = { onPlayNext(listOf(it)) },
            onClip = downloadsViewModel::startClip,
        ),
    )

    LifecycleResumeEffect(viewModel) {
        viewModel.refreshPermission()
        onPauseOrDispose {}
    }

    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 150.dp),
        contentPadding = PaddingValues(start = 16.dp, top = 16.dp + LocalTopContentPadding.current, end = 16.dp, bottom = 16.dp + LocalBottomContentPadding.current),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier.fillMaxSize(),
    ) {
        if (!allowed) {
            fullWidth { PermissionCard(permission = viewModel.permission, onResult = viewModel::refreshPermission) }
        }

        if (recentlyPlayed.isNotEmpty()) {
            fullWidth { SectionHeader(stringResource(R.string.home_recently_played)) }
            fullWidth {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(recentlyPlayed, key = { it.media.id }) { song ->
                        PlayedCard(
                            song.media,
                            onClick = { onPlay(listOf(song.media), 0) },
                            actions = { song.download?.let(::downloadActions) ?: phoneFileActions(song.media) },
                        )
                    }
                }
            }
        }

        if (recent.isNotEmpty()) {
            fullWidth {
                SectionHeader(stringResource(R.string.home_recent)) {
                    TextButton(onClick = onSeeAllDownloads.dropUnlessResumed()) { Text(stringResource(R.string.home_see_all)) }
                }
            }
            fullWidth {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(recent, key = { it.id }) { item ->
                        val media = item.toPlayable()
                        RecentCard(
                            item,
                            onClick = { media?.let { onPlay(listOf(it), 0) } },
                            actions = { downloadActions(item) },
                        )
                    }
                }
            }
        }

        if (playlists.isNotEmpty()) {
            fullWidth { SectionHeader(stringResource(R.string.home_playlists)) }
            fullWidth {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(playlists, key = { it.id }) { playlist ->
                        PlaylistCard(playlist, onClick = { onOpenPlaylist(playlist.id) }.dropUnlessResumed())
                    }
                    item(key = "new") { NewPlaylistCard(onClick = { naming = true }) }
                }
            }
        }

        if (allowed || clips != null) {
            fullWidth { SectionHeader(stringResource(R.string.home_folders)) }
        }
        if (clips != null) {
            item(key = "clips") {
                FolderCard(clips, fallback = Icons.Filled.ContentCut, onClick = { onOpenFolder(clips) }.dropUnlessResumed())
            }
        }
        if (allowed) {
            when {
                folders == null -> fullWidth {
                    Box(modifier = Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
                folders.orEmpty().isEmpty() && clips == null -> fullWidth {
                    Text(
                        stringResource(R.string.home_no_music),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 8.dp),
                    )
                }
                else -> items(folders.orEmpty(), key = { it.bucketId }) { folder ->
                    FolderCard(folder, onClick = { onOpenFolder(folder) }.dropUnlessResumed())
                }
            }
        }
    }

    if (naming) {
        PlaylistNameDialog(
            title = stringResource(R.string.playlist_new),
            confirmLabel = stringResource(R.string.playlist_create),
            onConfirm = { name ->
                naming = false
                viewModel.createPlaylist(name, onOpenPlaylist)
            },
            onDismiss = { naming = false },
        )
    }
}

@Composable
private fun PlaylistCard(playlist: PlaylistSummary, onClick: () -> Unit) {
    CaptionCard(
        title = if (playlist.isFavorites) stringResource(R.string.playlist_favorites) else playlist.name,
        detail = pluralStringResource(R.plurals.playlist_songs, playlist.songCount, playlist.songCount),
        modifier = Modifier.width(RecentCardWidth).clickable(onClick = onClick),
        artModifier = Modifier.size(RecentCardWidth),
    ) { art ->
        if (playlist.isFavorites) {
            Box(
                // Rounded like the other covers (Artwork's 12dp).
                modifier = art.background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Filled.Favorite, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.size(48.dp))
            }
        } else {
            Artwork(
                model = playlist.coverArtworkUri ?: playlist.coverUri?.let(::AudioArt),
                fallback = Icons.AutoMirrored.Filled.QueueMusic,
                modifier = art,
                cornerRadius = 12.dp,
                iconSize = 48.dp,
            )
        }
    }
}

@Composable
private fun NewPlaylistCard(onClick: () -> Unit) {
    Column(
        modifier = Modifier.width(RecentCardWidth).clickable(onClick = onClick),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        // Glass on: a glass tile; off: an outlined one.
        GlassSurface(
            shape = RoundedCornerShape(12.dp),
            fallbackColor = Color.Transparent,
            modifier = Modifier
                .size(RecentCardWidth)
                .then(
                    if (LocalGlassEnabled.current) Modifier
                    else Modifier.border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp)),
                ),
            role = null,
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(Icons.Filled.Add, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(40.dp))
            }
        }
        Text(stringResource(R.string.playlist_new), style = MaterialTheme.typography.bodyMedium, maxLines = 2)
    }
}

private fun LazyGridScope.fullWidth(content: @Composable () -> Unit) {
    item(span = { GridItemSpan(maxLineSpan) }) { content() }
}

@Composable
private fun SectionHeader(title: String, action: @Composable () -> Unit = {}) {
    Row(modifier = Modifier.fillMaxWidth().padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
        action()
    }
}

/**
 * Asks to read the phone's audio. Once Android stops showing the request (denied twice), the
 * button opens the app's settings page instead.
 */
@Composable
private fun PermissionCard(permission: String, onResult: () -> Unit) {
    val context = LocalContext.current
    val activity = LocalActivity.current
    var deniedForGood by rememberSaveable { mutableStateOf(false) }
    val request = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        onResult()
        if (!granted && activity != null && !ActivityCompat.shouldShowRequestPermissionRationale(activity, permission)) {
            deniedForGood = true
        }
    }
    GlassSurface(
        shape = RoundedCornerShape(12.dp),
        fallbackColor = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = if (LocalGlassEnabled.current) Color.Unspecified else MaterialTheme.colorScheme.onSecondaryContainer,
        role = null,
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.LibraryMusic, contentDescription = null)
                Text(stringResource(R.string.home_permission_title), style = MaterialTheme.typography.titleSmall)
            }
            Text(stringResource(R.string.home_permission_text), style = MaterialTheme.typography.bodyMedium)
            AppButton(
                kind = ButtonKind.TONAL,
                onClick = {
                    if (deniedForGood) {
                        context.startActivity(
                            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, "package:${context.packageName}".toUri())
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                        )
                    } else {
                        request.launch(permission)
                    }
                },
                modifier = Modifier.align(Alignment.End),
            ) {
                Text(stringResource(if (deniedForGood) R.string.home_permission_settings else R.string.home_permission_allow))
            }
        }
    }
}

/** A recent download. */
@Composable
private fun RecentCard(item: DownloadEntity, onClick: () -> Unit, actions: () -> List<RowAction>) {
    SongCard(item.title ?: item.sourceUrl, item.type.extension.uppercase(), onClick, actions) { art ->
        MediaThumbnail(item, art, cornerRadius = 12.dp, iconSize = 40.dp)
    }
}

/** A recently played song, download or phone file: the same card, with its artist when known. */
@Composable
private fun PlayedCard(media: PlayableMedia, onClick: () -> Unit, actions: () -> List<RowAction>) {
    SongCard(media.title, media.artist?.takeIf { it.isNotBlank() } ?: media.formatLabel, onClick, actions) { art ->
        MediaThumbnail(media, art, cornerRadius = 12.dp, iconSize = 40.dp)
    }
}

/**
 * A song in one of Home's rows. Tap to play; hold for a menu of [actions], shown under the cover.
 * They're made when the menu opens, so each row doesn't build every card's menu up front.
 */
@Composable
private fun SongCard(
    title: String,
    detail: String,
    onClick: () -> Unit,
    actions: () -> List<RowAction>,
    art: @Composable (Modifier) -> Unit,
) {
    var menuOpen by remember { mutableStateOf(false) }
    val haptics = LocalHapticFeedback.current
    CaptionCard(
        title = title,
        detail = detail,
        modifier = Modifier
            .width(RecentCardWidth)
            .combinedClickable(
                onClick = onClick,
                onLongClickLabel = stringResource(R.string.home_more_actions),
                onLongClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    menuOpen = true
                },
            ),
        artModifier = Modifier.size(RecentCardWidth),
        overlay = {
            AppDropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                if (menuOpen) {
                    actions().forEach { action ->
                        DropdownMenuItem(
                            text = { Text(stringResource(action.labelRes)) },
                            leadingIcon = { Icon(action.icon, contentDescription = null) },
                            onClick = {
                                menuOpen = false
                                action.onClick()
                            },
                        )
                    }
                }
            }
        },
        art = art,
    )
}

private val RecentCardWidth = 140.dp

/**
 * Home's hold menu: a song's ⋮ menu cut down to Play next, Add to queue, Share, Clip audio and,
 * for a download, Delete (phone files are never changed). In the ⋮ menu's order.
 */
private fun homeActions(all: List<RowAction>): List<RowAction> = all.filter { it.labelRes in HomeActionLabels }

private val HomeActionLabels = setOf(
    R.string.queue_play_next,
    R.string.action_add_to_queue,
    R.string.action_share,
    R.string.action_clip,
    R.string.action_delete,
)

@Composable
private fun FolderCard(folder: DeviceFolder, onClick: () -> Unit, fallback: ImageVector = Icons.Filled.Folder) {
    CaptionCard(
        title = folder.name,
        detail = pluralStringResource(R.plurals.home_tracks, folder.trackCount, folder.trackCount),
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        artModifier = Modifier.fillMaxWidth().aspectRatio(1f),
    ) { art ->
        Artwork(
            model = AudioArt(folder.cover.uri),
            fallback = fallback,
            modifier = art,
            cornerRadius = 12.dp,
            iconSize = 48.dp,
        )
    }
}

/**
 * A Home card: cover art with a title and a detail line under it, glass on or off.
 *
 * @param artModifier the art's size; [art] gets a modifier to fill it.
 * @param overlay drawn over the art, e.g. a menu anchored to it.
 */
@Composable
private fun CaptionCard(
    title: String,
    detail: String,
    modifier: Modifier,
    artModifier: Modifier,
    overlay: @Composable BoxScope.() -> Unit = {},
    art: @Composable (Modifier) -> Unit,
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Box {
            art(artModifier)
            overlay()
        }
        Text(title, style = MaterialTheme.typography.bodyMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
        Text(detail, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
