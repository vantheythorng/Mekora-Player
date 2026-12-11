# Plan B: Home tab — phone music folders and recent downloads

Status: Built, not committed. It builds, and the unit tests and lint pass; not yet tried on a device.

**Order:** build Plan A ([player-queue.md](player-queue.md)) first. This plan uses its `addToQueue` and multi-file queues.

## Context
The Home tab is blank. The user wants it to:
- show a **"Recent downloads"** row at the top: finished downloads as big thumbnails; tap plays, "See all" opens Library;
- below that, show a **grid of the folders on the phone that hold audio**: all common audio types (MP3, M4A, AAC, OGG/Opus, FLAC, WAV), skipping ringtones, alarms and notification sounds;
- open a folder to a list of its files, played in the app's player.

Phone files are **read-only**. Their ⋮ menu offers only **Play, Add to queue, Share, Open with**: no clip, rename or delete.

## The player has to play files that aren't downloads
Today every player item is a `DownloadEntity` (media id = download id, looked up in Room). That changes to a small model both kinds can share.

- **New `domain/PlayableMedia.kt`:**
  ```kotlin
  data class PlayableMedia(
      val id: String,            // "download:<uuid>" or "device:<MediaStore _ID>"
      val uri: Uri, val title: String, val artist: String?,
      val artworkUri: Uri?,      // a download's thumbnail URL; null for phone files
      val isVideo: Boolean,
      val downloadId: String?,   // set for downloads, so the ⋮ menu can offer download actions
  )
  ```
  - `DownloadEntity.toPlayable()` builds it for downloads.
  - The device repository (below) builds it for phone files.
- **`PlayerConnection`:**
  - `play(items: List<PlayableMedia>, startIndex = 0)` replaces the queue; a single item is just a list of one.
  - `addToQueue(List<PlayableMedia>)`.
  - `mediaItemFor(PlayableMedia)` puts the title, artist, artwork and `isVideo` into `MediaMetadata` (with `isVideo` in `extras`).
  - For phone files without `artworkUri`, Media3 reads the cover embedded in the file (ID3/APIC) for the notification by itself.
- **`PlayerViewModel` / `NowPlaying`:**
  - It describes what's playing from the `MediaItem` metadata (`PlayableMedia`), plus `download: DownloadEntity?` looked up only for `download:` ids.
  - The full-screen ⋮ menu uses `rowActions(download)` when there's a download, else the phone-file actions.
  - The "remove gone downloads from the queue" rule only applies to `download:` ids. A phone file deleted elsewhere fails to play, and Media3 skips to the next one.
- **`MiniPlayer`, `FullScreenPlayer`, `QueueSheet` and `MediaThumbnail`** take `PlayableMedia`. `MediaThumbnail` gets an overload for it, with art loaded as below.

## Phone media
- **New `data/device/DeviceMediaRepository.kt`** (Koin `single`):
  - **The query:** `MediaStore.Audio.Media.EXTERNAL_CONTENT_URI` for `_ID, TITLE, DISPLAY_NAME, ARTIST, DURATION, MIME_TYPE, BUCKET_ID, BUCKET_DISPLAY_NAME, RELATIVE_PATH, DATE_ADDED`.
    - Where `IS_RINGTONE = 0 AND IS_ALARM = 0 AND IS_NOTIFICATION = 0` (all audio MIME types).
    - Runs on `Dispatchers.IO`.
  - **Keeping it current:** a `callbackFlow` with a `ContentObserver` on that URI, debounced 500 ms, re-runs the query when files change.
  - **What it exposes:**
    - `observeFolders(): Flow<List<DeviceFolder>>` (bucket id, name, relative path, track count, first track id for its cover), sorted by name;
    - `observeFolder(bucketId): Flow<List<DeviceTrack>>`, sorted by title.
  - **Downloads stay downloads:** a phone file that is one of the app's downloads (same MediaStore id as a DONE download's `contentUri`) becomes that download's `PlayableMedia`, so it keeps the download ⋮ menu. The app's own folders (Music/MekoraPlayer, Download/MekoraPlayer, and the older MultiDownloader folders) still show in the grid like any other.
- **Cover art for phone files:** Coil can't read covers embedded in audio files. So:
  - New `ui/components/AudioArtFetcher.kt`: a Coil 3 `Fetcher` for an `AudioArt(uri)` model that calls `ContentResolver.loadThumbnail(uri, Size(512, 512), null)`.
  - The app sets up Coil with it: `MultiDownloaderApp` implements `SingletonImageLoader.Factory` and `components { add(AudioArtFetcher.Factory()) }`; the OkHttp fetcher still loads through the service loader.
  - With no cover, the music-note fallback shows, as today.
- **Permission:**
  - Manifest: `READ_MEDIA_AUDIO` (API 33+) and `READ_EXTERNAL_STORAGE` with `maxSdkVersion="32"` (minSdk is 29).
  - Home asks in context: a card "Show music from this phone" with an **Allow** button (`rememberLauncherForActivityResult(RequestPermission)`).
  - If it's permanently denied, the button opens the app's settings page instead.
  - Recent downloads show either way, because they don't need the permission.

## Screens
- **Navigation, `MainActivity.kt`:** Home becomes a nested graph, so a folder opens inside the Home tab (the tab stays selected, with its own back stack):
  ```kotlin
  navigation<HomeGraph>(startDestination = HomeRoute) {
      composable<HomeRoute> { HomeTab(...) }
      composable<FolderRoute> { FolderScreen(...) }   // @Serializable data class FolderRoute(val bucketId: Long, val name: String)
  }
  ```
  - The Home item in `topLevelRoutes` points at `HomeGraph`.
  - The shared top bar shows the folder's name and a back arrow on `FolderRoute`. This generalizes today's Licences-only back handling, still with `dropUnlessResumed` on the entry.
  - The bottom tabs stay visible in a folder.
- **New `ui/home/HomeViewModel`** (named `HomeTabViewModel`, because `HomeViewModel` is the Download screen's). It combines:
  - recent finished downloads: `repository.observe(Status.COMPLETED)`, the newest 10;
  - `observeFolders()` (only once the permission is granted);
  - the permission state.
- **`ui/home/HomeTab.kt`:** one `LazyVerticalGrid(GridCells.Adaptive(150.dp))` with full-span rows for the headers.
  1. A permission card, until allowed.
  2. **"Recent downloads"** with a **See all** button (to Library). Below it, a `LazyRow` of cards: a 140dp rounded `MediaThumbnail`, a 2-line title and MP3/MP4. Tap → `play(listOf(item))` (a new queue, as in Library). Hidden when there are none.
  3. **"Folders"**, then the folder cards: a square cover (the folder's first track's art, or a folder icon), the folder name, and "%d tracks". Tap → `FolderRoute`.
  4. Empty states: "No music found on this phone" (allowed, but nothing found). A short line under the card when not allowed.
- **New `ui/home/FolderScreen.kt` + `FolderViewModel`:**
  - A **Play all** button at the top.
  - Rows: 48dp art, title, "artist · m:ss".
  - Tapping a row plays the folder in order from that track (`play(tracks, startIndex)`), so it continues through the folder.
  - Each row's ⋮ has **Add to queue, Share, Open with** (`ShareIntents.share` / `ShareIntents.open` with the audio URI and MIME type).
  - It updates live through `observeFolder`, and goes back by itself if the folder ends up empty.
- **`res/values/strings.xml`:** Recent downloads, See all, Folders, %d tracks (plural), Show music from this phone + explanation, Allow, Open settings, No music found on this phone, Play all.
- **`di/AppModules.kt`:** `DeviceMediaRepository` and the two new view models.

## Verification
- Build, unit tests and lint, as in Plan A.
- **Unit test:** the folder grouping and the download-matching logic, with the cursor-reading part split out so it can be fed plain rows.
- On a device:
  - **First open, Home:** you see recent downloads plus the Allow card. Allow → the folder grid fills in. Deny twice → the button opens the app's settings.
  - **Recent downloads:** tap a card → it plays in the bar. See all → Library.
  - **Folders:** names and counts match the Files app, and there are no ringtone or notification folders. Covers show for tagged MP3s; the folder icon shows otherwise.
  - **Inside a folder:** tap the 3rd track → it plays, and Up next holds the rest of the folder. Play all starts at track 1. The ⋮ menu offers only Add to queue, Share and Open with.
  - **A phone file in the player:** the full screen shows the cover (or the fallback). The ⋮ menu has no clip, rename or delete. The notification shows the embedded cover.
  - **Live updates:** add or delete an MP3 with another app while Home is open → the grid updates.
  - **A downloaded MP3 opened from its folder** (Music/MekoraPlayer) → the full-screen ⋮ menu shows the download actions.
  - **Navigation:** back from a folder returns to Home, and the Home tab stays selected throughout.
