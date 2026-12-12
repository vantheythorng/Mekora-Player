package com.kwan.multidownloader.ui.downloads

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.core.net.toUri
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kwan.multidownloader.R
import com.kwan.multidownloader.data.db.DownloadEntity
import com.kwan.multidownloader.domain.Status
import com.kwan.multidownloader.playback.PlayableMedia
import com.kwan.multidownloader.share.ShareIntents
import com.kwan.multidownloader.ui.components.AppAlertDialog
import com.kwan.multidownloader.ui.components.AppDropdownMenu
import com.kwan.multidownloader.ui.components.DialogAction

/** One entry of a download's ⋮ menu, in the Library list and the full-screen player. */
data class RowAction(val icon: ImageVector, val labelRes: Int, val onClick: () -> Unit)

/**
 * What a download's ⋮ menu offers for its status. [onPlayNext] and [onAddToQueue] add "Play next"
 * and "Add to queue" for finished files. [inPlayer] is the full-screen player's shorter menu, for
 * what's already playing: Share, Share link and Clip audio only.
 */
fun rowActions(
    item: DownloadEntity,
    viewModel: DownloadsViewModel,
    context: Context,
    onAddToQueue: ((DownloadEntity) -> Unit)? = null,
    onPlayNext: ((DownloadEntity) -> Unit)? = null,
    inPlayer: Boolean = false,
): List<RowAction> {
    val shareLink = RowAction(Icons.Filled.Link, R.string.action_share_link) {
        context.startSafely(ShareIntents.shareLink(item.sourceUrl, item.title))
    }
    return when (item.status) {
        Status.PAUSED -> listOf(
            RowAction(Icons.Filled.PlayArrow, R.string.action_resume) { viewModel.resume(item.id) },
            RowAction(Icons.Filled.Close, R.string.action_cancel) { viewModel.cancel(item.id) },
        )
        Status.QUEUED, Status.FETCHING, Status.DOWNLOADING, Status.CONVERTING -> listOf(
            RowAction(Icons.Filled.Pause, R.string.action_pause) { viewModel.pause(item.id) },
            RowAction(Icons.Filled.Close, R.string.action_cancel) { viewModel.cancel(item.id) },
        )
        Status.DONE -> listOfNotNull(
            onPlayNext?.takeIf { item.contentUri != null }?.let { next ->
                RowAction(Icons.Filled.PlayArrow, R.string.queue_play_next) { next(item) }
            },
            onAddToQueue?.takeIf { item.contentUri != null }?.let { add ->
                RowAction(Icons.AutoMirrored.Filled.PlaylistAdd, R.string.action_add_to_queue) { add(item) }
            },
            item.contentUri?.let { uri ->
                RowAction(Icons.Filled.Share, R.string.action_share) {
                    context.startSafely(ShareIntents.share(uri.toUri(), item.mimeType ?: item.type.mimeType, item.title))
                }
            },
            shareLink,
            // A tap plays in the app; this hands the file to another app instead.
            item.contentUri?.takeUnless { inPlayer }?.let { uri ->
                RowAction(Icons.AutoMirrored.Filled.OpenInNew, R.string.action_open_with) {
                    context.startSafely(ShareIntents.open(uri.toUri(), item.mimeType ?: item.type.mimeType))
                }
            },
            item.contentUri?.let {
                RowAction(Icons.Filled.ContentCut, R.string.action_clip) { viewModel.startClip(item) }
            },
            item.contentUri?.takeUnless { inPlayer }?.let {
                RowAction(Icons.Filled.Edit, R.string.action_rename) { viewModel.startRename(item.id) }
            },
            RowAction(Icons.Filled.Delete, R.string.action_delete) { viewModel.askDelete(item) }.takeUnless { inPlayer },
        )
        Status.FAILED, Status.CANCELLED -> listOf(
            RowAction(Icons.Filled.Refresh, R.string.action_retry) { viewModel.retry(item.id) },
            shareLink,
            RowAction(Icons.Filled.Delete, R.string.action_delete) { viewModel.askDelete(item) },
        )
    }
}

/**
 * The ⋮ menu for a phone file, which the app never changes: Play next and Add to queue (when
 * given), Share, Open with (not in the full-screen player, [inPlayer]) and Clip audio (when
 * [onClip] is given; a clip is a new file, the original stays as it is).
 */
fun mediaActions(
    media: PlayableMedia,
    context: Context,
    onAddToQueue: ((PlayableMedia) -> Unit)? = null,
    onPlayNext: ((PlayableMedia) -> Unit)? = null,
    onClip: ((PlayableMedia) -> Unit)? = null,
    inPlayer: Boolean = false,
): List<RowAction> {
    val mimeType = media.mimeType ?: if (media.isVideo) "video/*" else "audio/*"
    return listOfNotNull(
        onPlayNext?.let { next -> RowAction(Icons.Filled.PlayArrow, R.string.queue_play_next) { next(media) } },
        onAddToQueue?.let { add -> RowAction(Icons.AutoMirrored.Filled.PlaylistAdd, R.string.action_add_to_queue) { add(media) } },
        RowAction(Icons.Filled.Share, R.string.action_share) {
            context.startSafely(ShareIntents.share(media.uri.toUri(), mimeType, media.title))
        },
        RowAction(Icons.AutoMirrored.Filled.OpenInNew, R.string.action_open_with) {
            context.startSafely(ShareIntents.open(media.uri.toUri(), mimeType))
        }.takeUnless { inPlayer },
        onClip?.let { clip -> RowAction(Icons.Filled.ContentCut, R.string.action_clip) { clip(media) } },
    )
}

/** A ⋮ button and its menu of [actions]; [title] names the download for screen readers. */
@Composable
fun RowMenu(title: String, actions: List<RowAction>) {
    var open by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { open = true }) {
            Icon(Icons.Filled.MoreVert, contentDescription = stringResource(R.string.row_options, title))
        }
        AppDropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            actions.forEach { action ->
                DropdownMenuItem(
                    text = { Text(stringResource(action.labelRes)) },
                    leadingIcon = { Icon(action.icon, contentDescription = null) },
                    onClick = {
                        open = false
                        action.onClick()
                    },
                )
            }
        }
    }
}

/**
 * The Clip audio sheet, Rename dialog and Delete confirmation, and the share sheet for a finished
 * clip. Shown at the app root, so the ⋮ menu opens them from Library, Home and the full-screen
 * player alike.
 */
@Composable
fun DownloadDialogs(viewModel: DownloadsViewModel) {
    val rename by viewModel.rename.collectAsStateWithLifecycle()
    val clip by viewModel.clip.collectAsStateWithLifecycle()
    val deleting by viewModel.deleting.collectAsStateWithLifecycle()
    val context = LocalContext.current

    LaunchedEffect(viewModel) {
        viewModel.clipReady.collect { ready -> context.startSafely(ShareIntents.shareClip(context, ready.file, ready.title)) }
    }
    val resources = LocalResources.current
    LaunchedEffect(viewModel) {
        viewModel.clipSaved.collect { folder ->
            Toast.makeText(context, resources.getString(R.string.clip_saved, folder), Toast.LENGTH_SHORT).show()
        }
    }

    clip?.let { state ->
        ClipSheet(
            state = state,
            onDuration = viewModel::setClipDuration,
            onRangeChange = viewModel::setClipRange,
            onSend = viewModel::sendClip,
            onSave = viewModel::saveClip,
            onDismiss = viewModel::dismissClip,
        )
    }

    rename?.let { state ->
        RenameDialog(
            state = state,
            onConfirm = viewModel::confirmRename,
            onEdit = viewModel::clearRenameError,
            onDismiss = viewModel::dismissRename,
        )
    }

    deleting?.let { request ->
        DeleteDialog(request, onConfirm = viewModel::confirmDelete, onDismiss = viewModel::dismissDelete)
    }
}

/** "Do you want to delete?" with what happens to the file (or how many, for a selection); Delete in red, Cancel keeps everything. */
@Composable
private fun DeleteDialog(request: DeleteRequest, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    val count = request.ids.size
    AppAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.download_delete_title)) },
        text = {
            Text(
                when {
                    request.title == null -> pluralStringResource(R.plurals.download_delete_many, count, count)
                    request.hasFile -> stringResource(R.string.download_delete_file, request.title)
                    else -> stringResource(R.string.download_delete_no_file, request.title)
                },
            )
        },
        confirm = DialogAction(stringResource(R.string.action_delete), onConfirm, destructive = true),
        dismiss = DialogAction(stringResource(R.string.action_cancel), onDismiss),
    )
}

fun Context.startSafely(intent: Intent) {
    try {
        startActivity(intent)
    } catch (e: ActivityNotFoundException) {
        Toast.makeText(this, R.string.no_app_to_open, Toast.LENGTH_SHORT).show()
    }
}
