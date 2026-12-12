# Plan G: First-run setup

Status: Committed (2026-12-12). Compiles and the unit tests pass; not yet tried on a device.

## What
On a new install, and once after updating from a version without setup, the app opens a setup flow instead of the app, one step per screen:

1. **Language:** a welcome, English 🇬🇧 or ខ្មែរ 🇰🇭. Picking one saves it and recreates the activity; setup stays on this step (`rememberSaveable`).
2. **Theme:** Dark (the default), Light or System.
3. **Glass:** Plain or Glass, with the Glass screen's live preview (`GlassPreview`). Uses `Settings.withGlass`, so Glass also picks the Floating bar.
4. **Bottom bar:** a preview (`BottomBarPreview`: the app's real bar, tappable, over a made-up grid of cards, so Floating's glass has something to blur), then Compact, Full size or Floating, each with a line on what it is. Locked on Floating while glass is on, as in Settings.
5. **App icon:** Default or Monochrome, each drawn as a launcher shows it ([app-icon.md](app-icon.md)). It changes on the home screen once the app is in the background.
6. **Battery:** what background use is for, its state, and a button to the system "allow in background" dialog (the battery page when Restricted). Optional; re-read on resume.
7. **Notice:** the personal-use notice; **Accept and start** saves `noticeAccepted` and `setupDone` and opens the app. Shown to everyone, even someone who accepted it before (decided 2026-12-12: the app is still in testing, with no real users, so updates get the full flow).

Every choice is saved as it's made, so the theme and glass change on screen at once. **Skip** (top right) jumps to the notice, which must still be accepted. Back goes to the previous step. Dots at the top show the step.

## How
- `ui/setup/SetupScreen.kt`; `MainActivity.AppRoot` shows it instead of the app while `!settings.setupDone`, inside its own `ProvideGlass` (no app backdrop).
- `Settings.setupDone`, stored as `setup_done`; missing means not done, so a new install and an update from before setup both get it (decided 2026-12-12: updating users should see it once, to find glass and the app icon). `SetupScreen` gets the loaded settings from `AppRoot`, so an updating user's own choices show from the first frame.
- The old first-run notice dialog stays only as a fallback (setup done, notice not accepted), and in the share sheet.
- Strings in English and Khmer (draft).

## Not included
- Notifications permission: still asked when the first download is queued.
