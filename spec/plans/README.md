# Plans

Plans for work in progress, kept in the repo so any session can pick them up. Build them in this order:

1. [player-queue.md](player-queue.md): "Add to queue", the Up next list with drag to reorder, and next/previous. Built, not committed.
2. [home-device-media.md](home-device-media.md): Home tab with recent downloads and a grid of the phone's audio folders. Built, not committed.
3. [playlists-favorites.md](playlists-favorites.md): ♡ Favorite and Add to playlist above the full-screen play controls, your playlists on Home, and a playlist screen (remove, drag to reorder, rename, delete). Built, not committed; its instrumented tests haven't run yet.
4. [glass-controls.md](glass-controls.md): a glass look (Haze 2.2.0 `hazeGlass`) on the tab bar, folder cards, sliders and chosen buttons, and a round slider thumb either way; content isn't blurred. Planned, not started; has open questions.
5. [bottom-nav-styles.md](bottom-nav-styles.md): pick the bottom bar in a Settings dialog: Compact, Full size or a new Floating round bar; replaces the "Compact top and bottom bars" switch. Build before plan 4 (shares its content-behind-the-bar work). Built.
6. [language-khmer.md](language-khmer.md): a Language setting, English (default) or Khmer, with flags; the app ignores the phone's language; Khmer translation of every string. Planned, not started; has open questions.

## State (updated 2026-12-11, after all three plans were built)

- **Branch `develop`**, rebuilt as a straight line with no merge commits. It isn't pushed: GitHub still has the old history, so pushing needs a force-push once git is logged in to GitHub. The old history is in the local branch `backup/develop-before-rebuild`.
- **Done and committed:**
  - safe clicks (`dropUnlessResumed()` in `ui/components/DropUnlessResumed.kt`);
  - the clip preview's play position and times;
  - bottom tabs Home (blank) · Download · Library · Settings.
- **Done but not committed: the in-app player.**
  - What it does: a snackbar-style bar above the tabs, a full-screen player (MP4 Video/Audio switch, seek bar, ⋮ menu) and background playback.
  - Where it lives: the `playback/` and `ui/player/` folders, plus `ui/downloads/RowActions.kt` and `ui/components/MediaThumbnail.kt`.
  - Its other changes: edits to `MainActivity.kt`, `DownloadsScreen.kt`, `ClipSheet.kt`, `AppModules.kt`, the manifest, `strings.xml`, `libs.versions.toml` and `app/build.gradle.kts` (the media3-session and media3-ui-compose lines).
  - It builds, and the unit tests and lint pass. It hasn't been tried on a device yet.
  - Plans 1–3 are built on top of it, also uncommitted. None of it has been tried on a device. The database is now version 3 (`app/schemas/.../3.json` is new and belongs in the commit).
- **Changes after the plans, at the user's request:** Home is the start screen (the nested `HomeGraph`), and Home's See all opens `DownloadedTracksScreen` (every finished download as a track list, in the Home graph) instead of the Library tab.
  - The app is named Mekora Player (package id and GitHub repo unchanged); new downloads go to `MekoraPlayer` folders, APKs are `Mekora-Player_…apk`. The full-screen player opens on Audio for every track.
  - The full-screen player has a row of chips above the controls: a play mode chip (`PlayMode`: Play (in order) → Repeat all → Repeat one → Shuffle, the last playing the queue once in random order), Favorite, Playlist, and a sleep Timer (15/30/45/60 min or End of track; "End of track" uses a custom session command, `PlaybackService.PAUSE_AT_END_COMMAND`). Up next follows the shuffled order, and can't be dragged while shuffle is on.
  - Play next (`PlayerConnection.playNext`) is in every track ⋮ menu and in the long-press menu on Home's Recent downloads.
  - The full-screen player's ⋮ is short, for what's playing: Share, Share link and Clip audio for a download, Share for a phone file (no Open with, Rename or Delete there: `inPlayer = true`).
  - The Download tab's site logos open that site's app, or its Play Store page (`share/PlatformApps.kt`, with `<queries>` in the manifest).
  - The Clip audio sheet has Save: the clip goes to `Music/MekoraPlayer/Clips` (`MediaStoreSaver.CLIPS_PATH`), and Home shows a Clips folder card first under Folders, even without the phone-media permission (MediaStore always lists the app's own files).
- **`app/build.gradle.kts` holds an uncommitted change by the user:** it removes the Compose BOM from `androidTestImplementation`. Leave it out of commits: stage only your own lines. Because of it, `:app:lintDebug` fails on the androidTest model. Run lint on the app sources only:
  ```
  ./gradlew :app:assembleDebug :app:testDebugUnitTest :app:lintDebug -x :app:generateDebugAndroidTestLintModel -x :app:lintAnalyzeDebugAndroidTest
  ```
- **Test device:** a Galaxy S10+ (Android 12) is used for testing, and the app is installed on it. Ask before installing a build over it.
