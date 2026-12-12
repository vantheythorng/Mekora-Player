# Plans

Plans for work in progress, kept in the repo so any session can pick them up. Build them in this order:

1. [player-queue.md](player-queue.md): "Add to queue", the Up next list with drag to reorder, and next/previous. Committed (411c6b3).
2. [home-device-media.md](home-device-media.md): Home tab with recent downloads and a grid of the phone's audio folders. Committed (411c6b3).
3. [playlists-favorites.md](playlists-favorites.md): ♡ Favorite and Add to playlist above the full-screen play controls, your playlists on Home, and a playlist screen. Committed (411c6b3); its instrumented tests haven't run yet.
4. [glass-controls.md](glass-controls.md): a glass look (Haze 2.2.0 `hazeGlass`) on the Floating bar, every container button, chips, the mini player, every Home card and slider thumbs, with its own Settings screen; a round slider thumb either way; content isn't blurred. Committed (6819b3c).
5. [bottom-nav-styles.md](bottom-nav-styles.md): pick the bottom bar in a Settings dialog: Compact, Full size (the default) or the Floating round bar. Committed (9e036e3, ce57897).
6. [language-khmer.md](language-khmer.md): a Language setting, English (default) or Khmer, with flags; the app ignores the phone's language; Khmer translation of every string (draft, needs a native speaker's review). Committed (13cebf2).
7. [first-run-setup.md](first-run-setup.md): on a new install (and the first start after updating to it), a step-by-step setup (language, theme, glass, bottom bar, app icon, background battery use, then the personal-use notice) before the app opens. Committed.
8. [app-icon.md](app-icon.md): the app icon redrawn as vectors, Default (coral on navy) or Monochrome (slate on obsidian), with a real themed-icon layer; chosen in setup or Settings. Committed.
9. [settings-pages.md](settings-pages.md): Settings as a short list of rows (Downloads, Sharing, Appearance, Language, Downloader, Privacy, About), each showing its current values and opening its own page. Built, not committed.

## State (updated 2026-12-12)

- **Branch `develop`**, a straight line with no merge commits, not pushed: GitHub still has the old history, so pushing needs a force-push. The old history is in the local branch `backup/develop-before-rebuild`.
- **Committed since the plans:** the Mekora Player rename, the in-app player, Home, playlists, clips, notification links, inset fixes, cookie import, the Floating bar, the language setting, the Slate & Obsidian colours, the Geist typeface and the top-bar scroll tint. See `git log`.
- **Not committed:** nothing.
- **Not yet tried on a device:** most of the above since the in-app player, notably glass, Khmer text (clipping), the colours, the font, the scroll tint, setup and the app icon. The instrumented tests (`MigrationTest`, `PlaylistDaoTest`) haven't run.
- **Checks** (lint on the app sources only):
  ```
  ./gradlew :app:assembleDebug :app:testDebugUnitTest :app:lintDebug -x :app:generateDebugAndroidTestLintModel -x :app:lintAnalyzeDebugAndroidTest
  ```
- **Test devices:** a Galaxy S10+ (Android 12) and an Android 17 phone (full glass, with refraction). Ask before installing a build over either.
