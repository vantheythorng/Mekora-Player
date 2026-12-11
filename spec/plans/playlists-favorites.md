# Plan C: Favorites and playlists

Status: Built, not committed. It builds, and the unit tests and lint pass; not yet tried on a device. The instrumented tests (`MigrationTest` v2→v3, `PlaylistDaoTest`) are written but haven't run: they need the Compose BOM back in `androidTestImplementation`. Built after [player-queue.md](player-queue.md) (Plan A) and [home-device-media.md](home-device-media.md) (Plan B). It uses their `PlayableMedia`, multi-file `play(items, startIndex)`, Reorderable dependency, Home layout and nested Home graph.

## Context
The user wants to keep songs they like and group them:
- **Just above the play controls** in the full-screen player, a row with **♡ Favorite** (toggle) and **Add to playlist**.
- **Add to playlist** lets you add the song to an existing playlist or **create a new one** on the spot.
- **Home** shows the playlists in a row under Recent downloads: **Favorites** first, then the user's own, with a **+ New playlist** card at the end.
- **Inside a playlist:** play it, **remove songs**, **drag to reorder**, and **rename or delete** the playlist. Favorites can't be renamed or deleted.

Decisions made with the user:
- they're called **playlists**, because the bottom tab is already "Library";
- they appear as a **row under Recent downloads** on Home;
- removing a song or deleting a playlist **never touches the file**.

Both downloads and phone files can go in playlists (anything the player plays).

## Data: Room v2 → v3
- **New `data/db/PlaylistEntity.kt`:**
  ```kotlin
  @Entity(tableName = "playlists", indices = [Index(value = ["systemKey"], unique = true)])
  data class PlaylistEntity(
      @PrimaryKey(autoGenerate = true) val id: Long = 0,
      val name: String,
      val systemKey: String? = null,   // "favorites" for the built-in Favorites, null for the user's own
      val createdAt: Long,
  )
  ```
- **New `data/db/PlaylistItemEntity.kt`:**
  ```kotlin
  @Entity(
      tableName = "playlist_items",
      primaryKeys = ["playlistId", "mediaId"],          // a song is in a playlist at most once
      foreignKeys = [ForeignKey(PlaylistEntity::class, ["id"], ["playlistId"], onDelete = CASCADE)],
      indices = [Index("mediaId")],
  )
  data class PlaylistItemEntity(
      val playlistId: Long,
      val mediaId: String,        // PlayableMedia.id: "download:<uuid>" or "device:<MediaStore _ID>"
      val position: Int,
      val addedAt: Long,
      // What was known when it was added, so the list shows without the phone-media permission or query:
      val title: String, val artist: String?, val uri: String, val artworkUri: String?, val isVideo: Boolean,
  )
  ```
- **`AppDatabase`:** `version = 3`, `entities += both`, `AutoMigration(from = 2, to = 3)`. The migration only adds tables. Commit the new exported `app/schemas/.../3.json` with it.
- **New `PlaylistDao`:**
  - `observePlaylists()`: each playlist with its song count and first `mediaId` (for its cover). Favorites first, then by `createdAt`.
  - `observeItems(playlistId)` by `position`.
  - `observeIsIn(systemKey = "favorites", mediaId): Flow<Boolean>`.
  - `observePlaylistIdsContaining(mediaId)`, for the checkmarks in the Add to playlist sheet.
  - `insertPlaylist`, `rename`, `deletePlaylist` (its items go by cascade).
  - `addItem`, with `position = MAX(position) + 1`, and `INSERT OR IGNORE` so adding twice does nothing.
  - `removeItem`, and `removeFromAll(mediaId)`.
  - `@Transaction setOrder(playlistId, mediaIds)`, which rewrites the positions after a drag.
- **New `data/PlaylistRepository.kt`** (Koin `single`):
  - `favoritesId()` makes sure the Favorites row exists (`INSERT OR IGNORE` with `systemKey = "favorites"`, name from a string resource), and is called on first use.
  - `toggleFavorite(media)`, `create(name): Long`, `addTo(playlistId, media)`, `removeFrom`, `rename`, `delete`, `move`.
  - Items are turned back into `PlayableMedia`, joining in live data:
    - `download:` ids use the current `DownloadEntity`, for a renamed title or the thumbnail.
    - `device:` ids use `DeviceMediaRepository`.
    - When neither is found, the row is marked **unavailable**: shown greyed out with "Not on this phone", and skipped when playing. It isn't removed automatically, because with the permission off every phone file looks missing.
- **Deleting a download also removes it from every playlist:** `DownloadRepository.delete()` calls `playlistDao.removeFromAll("download:$id")`.

## Full-screen player — `ui/player/FullScreenPlayer.kt`
- **A new actions row** directly above the `[previous] [play/pause] [next]` row, under the seek bar:
  - **♡ Favorite:** `Icons.Filled.Favorite` in the primary color when it's a favorite, `FavoriteBorder` when not. Tapping toggles it, with a short "Added to Favorites" / "Removed from Favorites" toast.
  - **Add to playlist** (`Icons.AutoMirrored.Filled.PlaylistAdd`) opens the sheet below.
  - Both use `IconButton`s with content descriptions. The state comes from `PlayerViewModel` (`isFavorite`, from `observeIsIn` on the current media id).
- **New `ui/player/AddToPlaylistSheet.kt`:** a `ModalBottomSheet` titled "Add to playlist".
  - **+ New playlist** at the top opens a name dialog. Create → the playlist is made, the song is added, and the sheet closes with "Added to <name>".
  - Below that, the user's playlists (not Favorites), each with a checkmark if the song is already in it. Tapping one adds the song, or removes it if it's already there, with a toast either way.
- **New `ui/player/PlaylistNameDialog.kt`:** an `AlertDialog` with a text field, used for both New and Rename. The name is trimmed, and Save stays disabled while it's blank. Duplicate names are allowed.

## Home — `ui/home/HomeTab.kt`, `HomeTabViewModel`
- **"Playlists" section** under Recent downloads: a full-span header, then a `LazyRow` of cards.
  - **Favorites:** a heart on a tinted square, "Favorites", "%d songs". Always shown, even when empty.
  - **Each user playlist:** a square cover from its first song (`MediaThumbnail` / `AudioArt`), or a playlist icon when it's empty, plus the name and the song count.
  - **+ New playlist:** opens `PlaylistNameDialog`, then the new (empty) playlist.
  - Tapping a card → `PlaylistRoute(id)` inside the Home graph.
- The order on Home becomes: permission card → Recent downloads → **Playlists** → Folders.

## Playlist screen — new `ui/home/PlaylistScreen.kt` + `PlaylistViewModel`
- **Its own top bar,** like Library, because the name can change while it's open. `AppRoot` hides the shared top bar on `PlaylistRoute`, as it does on `LibraryRoute`.
  - It has a back arrow, the playlist name, and a ⋮ with **Rename** and **Delete** (not for Favorites).
  - Delete asks first ("Delete <name>? The songs stay on your phone."), then goes back.
- **Header:** "%d songs" and a **Play all** button.
- **Rows** (`LazyColumn` with Reorderable, the same setup as the Up next sheet in Plan A):
  - a drag handle, the art, the title, "artist · MP3/MP4", and a ⋮ with **Remove from playlist** and **Add to queue**;
  - tapping a row plays the playlist from that song as a new queue, skipping unavailable rows;
  - a drag keeps the order locally and calls `move` (`setOrder`) when the finger lifts.
- **Empty playlist:** "No songs yet. Add songs from the player with Add to playlist."
- **Navigation:** add `composable<PlaylistRoute>` to the Home `navigation<HomeGraph>` block. `@Serializable data class PlaylistRoute(val id: Long)`. If the playlist is deleted while open, it goes back.

## Strings and DI
- **`strings.xml`:** Favorite, Unfavorite, Added to Favorites, Removed from Favorites, Favorites, Add to playlist, New playlist, Playlist name, Create, Save, Rename, Delete playlist + confirmation text, Added to %s, Removed from %s, Playlists, %d songs (plural), Play all, Remove from playlist, Not on this phone, and the empty-playlist text.
- **`di/AppModules.kt`:** `single { get<AppDatabase>().playlistDao() }`, `singleOf(::PlaylistRepository)`, `viewModelOf(::PlaylistViewModel)`. `PlayerViewModel` and `HomeTabViewModel` get `PlaylistRepository` injected.

## Verification
- `./gradlew :app:assembleDebug :app:testDebugUnitTest` and lint, as in the [README](README.md).
- **Instrumented tests** in `app/src/androidTest/.../data/db/`:
  - `MigrationTest`: `v2_to_v3_keeps_downloads_and_adds_playlist_tables`.
  - New `PlaylistDaoTest`:
    - adding twice keeps one row;
    - positions go up as items are added;
    - `setOrder` rewrites them;
    - deleting a playlist removes its items;
    - `removeFromAll` takes a media id out of every playlist.
  - These need the Compose BOM back in `androidTestImplementation`. Until then, run them once the user's pending `app/build.gradle.kts` change is sorted out.
- **On a device:**
  - **Favorites:** in the full-screen player, tap ♡ → it fills and a toast shows. Home's Favorites card says 1 song. Tap again → it's removed.
  - **New playlist:** Add to playlist → New playlist "Gym" → the song is added. Open the sheet again → "Gym" is checked. Tapping it removes the song.
  - **Home:** the Playlists row shows Favorites first, then Gym with the song's cover, then + New playlist.
  - **Inside a playlist:**
    - Play all plays it in order, and tapping the 2nd song starts there with the rest in Up next.
    - Remove a song, drag to reorder, and check that the order is kept after restarting the app.
    - Rename and Delete work for Gym and aren't offered for Favorites.
  - **Deleting a download** in Library → it disappears from every playlist.
  - **Phone files:** take away the phone-media permission → its songs show as "Not on this phone" and are skipped, and they come back once it's allowed again.
