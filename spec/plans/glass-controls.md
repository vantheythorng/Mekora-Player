# Plan D: Glass controls (Haze)

Status: Planned, not started (2026-12-12).

## Context
The user wants a glassy look on **controls**, not on the content:
- the **bottom navigation**, in the **Floating** style only ([bottom-nav-styles.md](bottom-nav-styles.md)); Compact and Full size stay plain;
- **buttons**;
- the **folder cards** on Home;
- **sliders**: the full-screen player's seek bar and the Clip audio range slider.

Separately, and **whether glass is on or not**: the sliders' Material 3 thumb, a vertical bar ("|"), becomes a round thumb.

Lists, text and artwork stay as they are. Nothing on the content itself is blurred or tinted.

Library: [Haze](https://chrisbanes.github.io/haze/latest/) by Chris Banes, Apache-2.0, its `haze-glass` module: `Modifier.hazeGlass(...)` draws refraction, depth blur, tint, specular highlights and a rim light, clipped to a rounded shape.

## How glass works, and what that means here
Glass bends and blurs **what is drawn behind it**. Every glass surface needs a backdrop:
- Content drawn behind it is marked `Modifier.hazeSource(state)`; the glass reads it with `HazeInput.Backdrop(state)`.
- Over a plain background there is nothing to bend: the glass shows only its tint, highlight and rim. That still reads as glass, but subtler.

So for each surface:

| Surface | Backdrop | Change needed |
| --- | --- | --- |
| Floating tab bar | The screen's content scrolling under it | None: the Floating style already draws content behind the bar |
| Folder cards | The folder's own cover art | The name and track count move onto a glass panel over the bottom of the art |
| Buttons | Whatever is behind each one | Only buttons over art or content get the full effect (see Buttons) |
| Slider thumbs | The slider's own track under the thumb | A round glass thumb that bends the track beneath it; the track stays a plain bar |

## What each Android version shows
From the Haze docs: full glass (refraction, chromatic aberration, surface profile) needs the preferred rendering path; otherwise it falls back. **Confirm the exact API levels on devices** before promising them.

| Device | Expected look |
| --- | --- |
| Android 13+ (preferred path) | Full glass: refraction, blur, tint, highlights |
| Android 12 / 12L, e.g. the Galaxy S10+ | Fallback: blur with tint, a radial highlight and soft rim; no refraction |
| Android 10 / 11 (minSdk 29) | Fallback: tinted scrim, highlight and rim; no blur |

The design must work on the fallback: no meaning may depend on refraction alone.

## Steps

1. **Dependencies** (`libs.versions.toml`, `app/build.gradle.kts`): `dev.chrisbanes.haze:haze` and `dev.chrisbanes.haze:haze-glass`, both **2.2.0**. Haze 2.2.0 needs Compose UI 1.12.2; the project is on 1.12.1, so Gradle takes the patch update. It doesn't need Compose 1.13, so compileSdk stays.
2. **One place for the look**, new `ui/components/Glass.kt`:
   - the app's glass styles, each `remember`ed (styles compare by identity): one based on `GlassStyle.regular` for surfaces with text (tab bar, buttons), one on `GlassStyle.clear` over photos (folder cards);
   - tint and `fallbackColor` from the theme, so light and dark both read well;
   - a `LocalHazeState` for the screen's content, provided from `MainActivity`.
3. **Tab bar, Floating style only** (`MainActivity.kt`, `FloatingNavigationBar.kt`; decided 2026-12-12):
   - Glass needs content behind the bar, which only the Floating style has. Compact and Full size sit below the content, with nothing to see through, so they get no glass, whatever the switch says.
   - `rememberHazeState()` in `AppRoot`; `hazeSource` on the `NavHost`. Content already runs behind the Floating bar and every scrolling screen already leaves `LocalBottomContentPadding`, so nothing else moves.
   - The Floating bar's container becomes transparent, with `hazeGlass(input = HazeInput.Backdrop(state), style = …)`, keeping its `CircleShape` and shadow.
   - **Indicator:** the capsule behind the whole selected item (icon and label) becomes a glass lens over the bar. It's sized to the full item on purpose, so the lens is big enough to show refraction and shine; a pill behind the icon alone would be too small to read as glass. It keeps sliding between tabs; with glass off it stays the tinted capsule.
   - The mini player floating above the bar: see open question 2.
4. **Folder cards** (`HomeTab.kt`, `FolderCard`, and the Clips card):
   - `hazeSource` on the card's artwork, a glass panel over its bottom part holding the name and track count;
   - draw each card's glass on its own: no `hazeGlassContainer` (the docs measured containers as slower in scrolling grids).
5. **Buttons:** a `GlassButton` (glass surface + `clickable`, since Haze adds no click or semantics) used for the buttons the user picks (open question 1).
6. **Sliders** (`FullScreenPlayer.kt` seek bar, `ClipSheet.kt` range slider):
   - **Round thumb, always:** replace Material 3's vertical-bar thumb with a round one through the slider's `thumb` slot (both thumbs of the range slider), in a shared `ui/components/RoundSliderThumb.kt`. This ships even with glass off, on every Android version.
   - **Glass on top:** with glass on, the round thumb is a `hazeGlass` circle over the track (`hazeSource` on the track); with it off or on the fallback path, it's a solid round thumb in the theme's primary colour.
   - The thumb keeps the slider's touch target (48dp) and its pressed state; dragging must stay smooth while the seek bar updates many times a second.
7. **Glass controls in Settings** (decided 2026-12-12: users control the effect), Settings → Appearance → **Glass**, its own screen opened from a row:
   - **Glass is the app's default look** (decided 2026-12-12): a new install starts with glass on and the Floating bar ([bottom-nav-styles.md](bottom-nav-styles.md) defaults to Floating since then).
   - **Glass effects** switch (on by default). Off: every glass surface draws as a plain surface in its normal colour, and the slider thumb as a solid circle; no Haze modifier is applied at all.
   - **Turning the switch on also switches the bottom bar to Floating**, the only style with a glass bar (decided 2026-12-12). It's one `update` (glass on + `bottomBarStyle = FLOATING`), so the bar changes as the switch flips, and the Bottom bar row's summary shows "Floating". Only the user's tap does this: a restart doesn't change the bar, and someone who picked Compact or Full size before glass shipped keeps it until they flip the switch. Turning glass off leaves the bar as it is.
   - Afterwards the user can still pick Compact or Full size; glass then stays on everything else, and the Bottom bar dialog notes under those two "No glass: only the Floating bar has it".
   - **Style:** Frosted (`GlassStyle.regular`, the default) or Clear (`GlassStyle.clear`), as a `ChoiceRow` dialog.
   - **Sliders**, each with a reset to default:
     - Tint: how coloured the glass is (`tint` alpha, 0–30%);
     - Blur: how much it blurs what's behind (`optics.blurRadius`);
     - Refraction: how much it bends what's behind (`optics.refractionStrength`);
     - Shine: the highlight (`specularIntensity`);
     - Strength: the whole effect (`alpha`, 0–100%).
   - **Live preview** at the top of the screen: a glass tile and a slider thumb over a sample cover image, redrawn as the controls move.
   - **On phones that can't draw full glass** (Android 12 and older, e.g. the S10+): the Refraction slider is disabled with "Not available on this phone"; the others still apply to the fallback.
   - Stored in DataStore as one `GlassSettings` (enabled, style, five floats); the app builds one `GlassStyle` from it, `remember`ed on those values, and provides it through `LocalGlassStyle` so every surface follows the settings without its own code. Accessibility (`LocalGlassAccessibilitySettings`) stays derived from the switch.

## Testing
- Galaxy S10+ (Android 12): the fallback look; scrolling Home with 10+ folder cards and the tab bar; first appearance (the docs warn of a pause when a glass surface is first created).
- An Android 13+ emulator or phone: refraction shows.
- Android 10 emulator: the scrim fallback stays readable.
- Light and dark theme, dynamic colour on and off.
- Sliders: the round thumb with glass on and off; seeking while a track plays; both thumbs of the Clip range.
- Glass settings: each slider changes the preview and the real surfaces live; the switch off leaves no glass anywhere; the choices survive a restart; Refraction is disabled on the S10+.
- Turning glass on from Compact or Full size switches the bar to Floating; turning it off keeps Floating; picking Compact afterwards keeps glass on elsewhere with a plain bar.
- Unit: `GlassSettings` round trip through DataStore, and its defaults.
- Release build for performance, not debug.

## Not included
- Blurring or tinting content.
- Bottom sheets and dialogs: they open in their own window and can't see the app behind them.
- The licences screen: Haze is a supporting library, so it stays off the list (main projects only).

## Open questions
1. **Which buttons?** Suggested, because they sit over art or content: the full-screen player's controls (play/pause, next, previous) and chips, over the artwork or video. Buttons on plain backgrounds (Fetch, Play all, dialog buttons) would only get tint and highlight.
2. **The mini player:** glass like the tab bar it sits on, or keep its dark snackbar look?
3. **The other Home cards** (Recent downloads, Playlists): glass panels like the folders, or folders only?
