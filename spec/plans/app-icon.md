# Plan H: App icon (Default and Monochrome)

Status: Committed (2026-12-12). Compiles and the unit tests pass; not yet tried on a device.

## What
- The mark (a play triangle cut around a download arrow) redrawn as vectors from the original bitmap, in two colourways:
  - **Default:** coral `#FF5C49` and white on navy `#18222E`, as before.
  - **Monochrome:** slate `#64748B` and white on obsidian `#0C0E12`, the app's Slate & Obsidian colours.
- A real themed-icon layer (Android 13+): the mark's shape alone, with the 2dp gap around the arrow kept transparent. Before, the `monochrome` layer was a copy of the full-colour bitmap, so themed icons showed a solid blob.
- The icon fills the whole adaptive icon. Before, the foreground bitmap drew a navy rounded square on grey, so launchers showed a square inside their mask; the template's green grid background was never seen.
- Chosen in setup (an App icon step after the bottom bar, each icon drawn as a launcher shows it) and in Settings → Appearance → App icon.

## How
- `tools/app-icon/generate.py app/src/main/res` writes `drawable/ic_launcher_{,mono_}{background,foreground}.xml` and `ic_launcher_monochrome.xml`. Change the mark there, not in the XML.
- `mipmap-anydpi-v26/ic_launcher{,_round,_mono,_mono_round}.xml` are the adaptive icons; minSdk 29, so no density bitmaps (deleted).
- The launcher entry is two `activity-alias`es of `MainActivity` (`.LauncherDefault`, enabled; `.LauncherMonochrome`, disabled), each with the share-target metadata. `MainActivity` itself has no launcher filter.
- `ui/settings/AppIcon.kt`: the choice is saved at once (SharedPreferences `app_icon`); `MainActivity.onStop` enables the chosen alias and disables the other, then republishes the share shortcuts (dynamic shortcuts go with the disabled entry). It waits for the background because switching the entry of the task on screen can close it on some phones.
- Splash: on Android 12+ (`values-v31/themes.xml`) the theme sets no icon, so Android shows the launching entry's: the chosen one. Android 10–11 show the Default.

## Known limits
- The update moves the launcher entry from `MainActivity` to `.LauncherDefault`; some launchers drop the old home screen icon, so it may need adding again once. Switching icons can do the same.
- Notifications, recents opened from a notification, and the app info page show the Default (the application's own icon).
- Android Studio's Run starts the first launcher entry (`.LauncherDefault`); with Monochrome chosen that entry is off, and Run fails with "Activity class {…LauncherDefault} does not exist" (component states survive reinstalls). Set the run configuration's Launch to Specified Activity, `com.kwan.multidownloader.MainActivity`, which is never off. Phones are unaffected.
