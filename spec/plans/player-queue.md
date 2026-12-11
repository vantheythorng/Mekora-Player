# Plan A: Player queue — "Add to queue", an Up next list, and next/previous

Status: Built, not committed. It builds, and the unit tests and lint pass; not yet tried on a device.

## Context
The in-app player plays one file at a time. The user wants a queue:
- **"Add to queue"** in a download's ⋮ menu, and in Library's multi-select bar, so files play one after another;
- **a handle below the big play button** in the full-screen player that opens the **Up next** list;
- **in Up next:** jump to a file, remove it, and **drag to reorder**;
- **next / previous buttons** beside the play button.

Decisions made with the user:
- tapping a finished download in Library **starts a new queue** with just that file;
- "Add to queue" adds to the **end** (there's no separate "Play next").

The queue is Media3's own playlist on the service's player. It plays through automatically, and the notification and lock screen get next and previous for free.

## Changes

### `playback/PlayerConnection.kt`
- **`PlayerState` gains:**
  - `queue: List<String>` (the media ids, in order);
  - `currentIndex: Int`;
  - `hasNext`;
  - `hasPrevious` (`isCommandAvailable(COMMAND_SEEK_TO_PREVIOUS)`, which is always true once something is loaded, because previous restarts the file after 3 s).

  They're filled in `publish()`, which already runs on every `onEvents`, timeline changes included.
- **`play(item)`:** `setMediaItem` already replaces the whole playlist, so a tap starts a new queue. The "same item already loaded → just resume" shortcut applies only when it's the only item.
- **New functions:**
  - `addToQueue(items: List<DownloadEntity>)` adds the ones not already queued to the end with `addMediaItems`. If nothing is loaded, it starts playing the first. It returns how many were added, so the UI can say "Added" or "Already in Up next".
  - `removeFromQueue(index)` (`removeMediaItem`).
  - `moveInQueue(from, to)` (`moveMediaItem`).
  - `playQueueItem(index)` (`seekToDefaultPosition(index)` + `play`).
  - `next()` / `previous()` (`seekToNext` / `seekToPrevious`).
- **Building a `MediaItem`:** move it into a small `mediaItemFor(item)` helper, shared by `play` and `addToQueue`.
- **Renames:** `updateMetadata(item)` updates the item at whatever index it's queued, not just the current one.

### `ui/player/PlayerViewModel.kt`
- **`NowPlaying` gains:**
  - `queue: List<DownloadEntity>` (the queue's ids mapped to downloads through `observeAll()`, with any that are gone left out);
  - `currentIndex`, `hasNext`, `hasPrevious`.
- **A deleted file:** replace "close the player when the download is gone" with "remove each gone or unplayable download from the queue". Removing the current one moves on to the next file, and the player closes only when the queue ends up empty.
- **Rename updates:** they apply to any queued download.
- **New functions:** `addToQueue(items)`, `removeFromQueue`, `moveInQueue`, `playQueueItem`, `next`, `previous`, passed through to the connection.

### ⋮ menu and multi-select — `ui/downloads/RowActions.kt`, `DownloadsScreen.kt`, `MainActivity.kt`
- **New ⋮ action for DONE items:** `rowActions(...)` gets `onAddToQueue: ((DownloadEntity) -> Unit)?`, which adds **Add to queue** (`Icons.AutoMirrored.Filled.PlaylistAdd`).
  - Library passes `playerViewModel::addToQueue` (through `DownloadsScreen`'s new `onAddToQueue` parameter, next to `onPlay`).
  - The full-screen player passes `null`, because its menu is for the file that's already playing.
- **Selection bar:** `SelectionBar` gets a third icon, **Add to queue**, which queues the selected files in list order and then clears the selection.
- **Feedback:** a toast says "Added to Up next" or "Already in Up next" (one, or the count for a selection).

### Full-screen player — `ui/player/FullScreenPlayer.kt`
- **Controls row:** `[previous]  [ big play/pause ]  [next]`. Next is disabled when there's no next file. Previous is always on, because it restarts the current file.
- **Up next handle below it:** a pill-shaped `Surface` with a drag-handle bar, the `QueueMusic` icon and "Up next · N" (the number of files after the current one).
  - Tapping it, or swiping up on it (`detectVerticalDragGestures`), opens the list.
  - It's hidden when the queue only holds the current file.

### New `ui/player/QueueSheet.kt`
A `ModalBottomSheet` titled **Up next**, with a `LazyColumn` of every queued file. Each row has:
- a drag handle;
- a 40dp `MediaThumbnail`;
- the title and "uploader · MP3/MP4";
- a remove ✕ (not shown on the current file).

The current file is marked with an equalizer icon and the primary color. Tapping a row plays that file.

**Reordering:** the [Reorderable](https://github.com/Calvin-LL/Reorderable) library (`sh.calvin.reorderable:reorderable`, Apache-2.0):
- `rememberReorderableLazyListState`; the drag handle is `Modifier.draggableHandle()`.
- While dragging, the order lives in a local list. It's sent with `moveInQueue(from, to)` when the finger lifts, so the player only reorders once.
- Rows are keyed by media id. Duplicates are prevented by `addToQueue`.

### Supporting
- **`gradle/libs.versions.toml` + `app/build.gradle.kts`:** add the Reorderable dependency. Only my lines get committed; the user's own pending change in `app/build.gradle.kts` stays out.
- **`ui/settings/LicencesScreen.kt`:** add a "Reorderable" (Apache-2.0) entry, plus its `licence_use_reorderable` string.
- **`res/values/strings.xml`:** Add to queue, Up next, "Up next · %d", Added to Up next / %d added, Already in Up next, Next, Previous, Remove from Up next.

## Verification
- `./gradlew :app:assembleDebug :app:testDebugUnitTest`, plus lint with the androidTest lint tasks skipped (`-x :app:generateDebugAndroidTestLintModel -x :app:lintAnalyzeDebugAndroidTest`). Those tasks only fail because of the user's pending `app/build.gradle.kts` change.
- On a device:
  - **Building a queue:** tap a file (a new queue of one, no handle shown). ⋮ → Add to queue on two more → toast, and the handle shows "Up next · 2". Adding the same one again says "Already in Up next".
  - **The handle:** tap it and swipe up on it; both open the sheet. The current file is marked.
  - **In the sheet:** tap a row to jump to it. Remove one with ✕. Drag to reorder, then check that it plays in the new order.
  - **Next/previous:** next skips, and is disabled on the last file. Previous restarts the file, or goes back within the first 3 s.
  - **Playing through:** when a file ends, the next one starts by itself. The notification shows next and previous.
  - **Selection:** long-press several in Completed → Add to queue → they're appended in list order and the selection clears.
  - **Deleting:** delete a queued file → it leaves the queue. Delete the playing one → the next one plays. Delete the last one → the player closes.
  - **Starting over:** tap another file in Library → a new queue with only that file.
