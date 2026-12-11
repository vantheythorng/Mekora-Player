package com.kwan.multidownloader.data.device

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.database.ContentObserver
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import android.util.Log
import androidx.core.content.ContextCompat
import com.kwan.multidownloader.data.MediaStoreSaver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.merge

/**
 * The audio files already on the phone (music, podcasts, recordings: not ringtones, alarms or
 * notification sounds), read from MediaStore and read again whenever it changes. Needs [permission].
 */
class DeviceMediaRepository(private val context: Context) {

    /** READ_MEDIA_AUDIO from Android 13, READ_EXTERNAL_STORAGE before. */
    val permission: String =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) Manifest.permission.READ_MEDIA_AUDIO
        else Manifest.permission.READ_EXTERNAL_STORAGE

    fun hasPermission(): Boolean =
        ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED

    /**
     * Every audio file, kept up to date. Without the permission MediaStore lists only the files
     * this app saved itself (its downloads and clips).
     */
    @OptIn(FlowPreview::class, kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    fun observeTracks(): Flow<List<DeviceTrack>> =
        merge(flowOf(Unit), changes().debounce(CHANGE_DEBOUNCE_MS))
            .mapLatest { query() }
            .flowOn(Dispatchers.IO)

    fun observeFolders(): Flow<List<DeviceFolder>> = observeTracks().map(::groupFolders)

    /** The saved clips' folder, or null while there are none; needs no permission. */
    fun observeClipsFolder(): Flow<DeviceFolder?> = observeTracks().map { it.folderAt(MediaStoreSaver.CLIPS_PATH) }

    fun observeFolder(bucketId: Long): Flow<List<DeviceTrack>> = observeTracks().map { it.inFolder(bucketId) }

    private fun changes(): Flow<Unit> = callbackFlow {
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                trySend(Unit)
            }
        }
        context.contentResolver.registerContentObserver(COLLECTION, true, observer)
        awaitClose { context.contentResolver.unregisterContentObserver(observer) }
    }

    private fun query(): List<DeviceTrack> = try {
        context.contentResolver.query(COLLECTION, PROJECTION, SELECTION, null, null)?.use { c ->
            val id = c.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
            val title = c.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
            val displayName = c.getColumnIndexOrThrow(MediaStore.Audio.Media.DISPLAY_NAME)
            val artist = c.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
            val duration = c.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
            val mimeType = c.getColumnIndexOrThrow(MediaStore.Audio.Media.MIME_TYPE)
            val bucketId = c.getColumnIndexOrThrow(MediaStore.Audio.Media.BUCKET_ID)
            val bucketName = c.getColumnIndexOrThrow(MediaStore.Audio.Media.BUCKET_DISPLAY_NAME)
            val relativePath = c.getColumnIndexOrThrow(MediaStore.Audio.Media.RELATIVE_PATH)
            buildList {
                while (c.moveToNext()) {
                    val trackId = c.getLong(id)
                    val name = c.getString(displayName)
                    add(
                        DeviceTrack(
                            id = trackId,
                            uri = ContentUris.withAppendedId(COLLECTION, trackId).toString(),
                            title = c.getString(title)?.takeIf { it.isNotBlank() } ?: name?.substringBeforeLast('.') ?: "",
                            artist = c.getString(artist)?.takeIf { it.isNotBlank() && it != MediaStore.UNKNOWN_STRING },
                            durationMs = c.getLong(duration).takeIf { it > 0 },
                            mimeType = c.getString(mimeType),
                            bucketId = c.getLong(bucketId),
                            bucketName = c.getString(bucketName) ?: c.getString(relativePath)?.trimEnd('/') ?: "",
                            relativePath = c.getString(relativePath),
                        ),
                    )
                }
            }
        }.orEmpty()
    } catch (e: SecurityException) {
        Log.w(TAG, "No access to the phone's audio", e)
        emptyList()
    }

    private companion object {
        const val TAG = "DeviceMediaRepository"
        const val CHANGE_DEBOUNCE_MS = 500L
        val COLLECTION = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        val PROJECTION = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.DISPLAY_NAME,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.MIME_TYPE,
            MediaStore.Audio.Media.BUCKET_ID,
            MediaStore.Audio.Media.BUCKET_DISPLAY_NAME,
            MediaStore.Audio.Media.RELATIVE_PATH,
        )
        val SELECTION = "${MediaStore.Audio.Media.IS_RINGTONE} = 0 AND ${MediaStore.Audio.Media.IS_ALARM} = 0 AND " +
            "${MediaStore.Audio.Media.IS_NOTIFICATION} = 0"
    }
}
