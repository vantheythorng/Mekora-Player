# Plan D: Glass controls (Haze)

Status: Built, not committed (2026-12-12). Compiles and the unit tests pass; not yet tried on a device.

## Context
The user wants a glassy look on **controls**, not on the content:
- the **bottom navigation**, in the **Floating** style only ([bottom-nav-styles.md](bottom-nav-styles.md)); Compact and Full size stay plain;
- **every button with a container** (filled, tonal, outlined, chips, the back button, the player's controls); plain icon and text buttons stay plain;
- the **mini player**;
- **Home**: the New playlist tile and the permission card (cover cards keep their title under the art);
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
   - **Glass is off by default** (decided 2026-12-12, reversing that morning's "glass by default"): a new install starts dark, with the Full size bar, glass off and English. Glass is opt-in from Settings → Appearance → Glass.
   - **Glass effects** switch (off by default). Off: every glass surface draws as a plain surface in its normal colour, and the slider thumb as a solid circle; no Haze modifier is applied at all.
   - **Turning the switch on also switches the bottom bar to Floating**, the only style with a glass bar (decided 2026-12-12). It's one `update` (glass on + `bottomBarStyle = FLOATING`), so the bar changes as the switch flips, and the Bottom bar row's summary shows "Floating". Only the user's tap does this: a restart doesn't change the bar, and someone who picked Compact or Full size before glass shipped keeps it until they flip the switch. Turning glass off leaves the bar as it is.
   - **While glass is on, the Bottom bar setting is locked on Floating** (decided 2026-12-12, replacing "Compact and Full size stay pickable, marked no glass"): the row is dimmed with "Glass uses the Floating bar. Turn glass off to change it." The bar shown is `Settings.shownBottomBar`, Floating whenever glass is on, so a Compact or Full choice saved earlier can't leave glass without its bar.
   - **Style:** Frosted (`GlassStyle.regular`) or Clear (`GlassStyle.clear`, the default since 2026-12-12), as a `ChoiceRow` dialog.
   - **Sliders**, each with a reset to default:
     - Tint: how coloured the glass is (`tint` alpha, 0–30%);
     - Blur: how much it blurs what's behind (`optics.blurRadius`);
     - Refraction: how much it bends what's behind (`optics.refractionStrength`);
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
- The share receiver's sheet: it opens over another app, which glass can't read, so it stays plain.
- The licences screen: Haze is a supporting library, so it stays off the list (main projects only).

## Decisions (2026-12-12)
1. **Buttons:** all buttons with a container get glass (the user: "all button, mini player, home cards get glass"). `AppButton(kind = FILLED | TONAL | OUTLINED)`, `GlassIconButton` and `GlassChip` in `ui/components/GlassControls.kt` draw the Material component they replace when glass is off. A filled button, a selected chip and play/pause are smoked glass in the primary colour, so the main action still stands out.
2. **Mini player:** glass. Over the screen content when it floats with the Floating bar; over a plain local backdrop in Compact and Full size. Its progress line uses the primary colour on glass (the inverse colours with glass off).
3. **Home cards:** the title and detail stay under the art, glass on or off (decided 2026-12-12, replacing a glass caption panel over the art). With glass on, only the New playlist tile and the permission card are glass.
4. **Clip audio sheet and switchers** (asked 2026-12-12): the Clip sheet is glass over the app behind it (`AppBottomSheet` in `ui/components/GlassSheet.kt`). Haze reads `HazeInput.Sources` across the sheet's own window; the full-screen player is recorded into the same backdrop (`zIndex = 1`), so a sheet opened from the player bends the player. Its tint is at least 60% for the text. The Video/Audio and MP3/MP4 switches are `SegmentedSwitch`: a glass capsule with a smoked lens sliding to the choice. The Glass screen's preview stays pinned above the settings.

## How it was built
- **Kotlin 2.4.21, KSP 2.3.15:** every `haze-glass` version is compiled with Kotlin 2.4.20+, so the project's Kotlin moved up from 2.2.10. Compose stays on 1.12.1.
- **Backdrops:** an effect can't sample an ancestor `hazeSource`, so:
  - the Floating bar, its indicator lens and the floating mini player read `LocalAppBackdrop`, the `NavHost`'s `hazeSource` (recorded over the page colour);
  - Home cards: none since the caption panel was dropped (their title is under the art);
  - slider thumbs read their own track;
  - everything else (buttons, chips, the back button) gets a local page-colour backdrop inside `GlassSurface`, so it shows tint, highlight and rim but nothing to bend.
- **One style:** `ProvideGlass` builds one `GlassStyle` from `GlassSettings` and provides it through `LocalGlassStyle`; each surface adds only its shape (and the emphasis tint).
- **Tint** is the page colour (`surface`), 0–80%, default 25%, so text on glass stays readable in light and dark.
- **Sliders:** `AppSlider` (state-based `Slider` with a `RoundSliderThumb` and a 6dp track, no gap or stop dot) for the seek bar and the Glass screen; the Clip range slider uses the same thumb and track.
- **Glass screen:** `ui/settings/GlassScreen.kt`, `GlassRoute`, from Settings → Appearance → Glass. The bottom bar stays, with Settings selected. Sliders preview the unsaved value on that screen while held and save when let go. Blur is disabled below Android 12 and Refraction below 13 ("Not available on this phone"). The Bottom bar dialog adds "(no glass)" to Compact and Full size while glass is on.
5. **Every sheet and dialog, and the Settings switches** (asked 2026-12-12): all bottom sheets (`AppBottomSheet`: format, Clip audio, Up next, Add to playlist) and all dialogs (`AppAlertDialog`: confirmations, rename, playlist name, cookie warning, first-run notice, Settings choices) are glass over the app, in `ui/components/GlassOverlays.kt`, tinted at least 60%. Up next rows are see-through except the one being dragged. Settings' switches are `AppSwitch`: a glass track, smoked when on, with a glass thumb of the opposite tone.
6. **Top bars** (asked 2026-12-12): with glass on, every top bar is see-through and the content scrolls under it. The bar is a tinted blur (`haze-blur`, `BarBlur` in `AppTopBar.kt`), not glass: glass's outline and rim drew a hard line along the bar. The blur runs 24dp past the bar's bottom and fades out there, so content blurs into view; tint at least 50%, radius from the Blur and Style settings. The shared bar glasses the NavHost's backdrop; the NavHost drops its top padding and screens add `LocalTopContentPadding` to their scrolling content. Library (search and tabs) and Playlist draw their own bars, so `TopBarOverContent` overlays the bar on the screen's content with a backdrop of its own. With glass off, bars and content stack as before.
7. **Floating bar indicator:** no border (no edge outline or rim light); its tint alone sets it off.
8. **Dialog actions** (iOS style): `AppAlertDialog` takes `DialogAction`s (label, action, enabled, destructive) and draws them as a footer: a thin line across the dialog, then the actions as text side by side, each an equal share (`weight(1f)`) split by thin lines; Cancel or Close on the left, the main action on the right in bold, destructive ones (Delete) in red. Glass on or off.
9. **Bottom blur:** whenever the bar is Floating, glass on or off, a blur (`BottomEdgeBlur`) along the screen's bottom edge under the bar only: the system navigation bar and the bar's bottom margin, solid at the edge and fading out by the bar's bottom. Nothing blurs behind the bar or the mini player.
10. **Reduce transparency / Increase contrast** (asked 2026-12-12): two switches on the Glass screen, mapped to Haze's `GlassAccessibilitySettings` through `LocalGlassAccessibilitySettings` in `ProvideGlass`; Defaults (from the user's screenshot, 2026-12-12): Style Clear, Reduce transparency off, Increase contrast on; glass itself stays off by default. Reduce transparency's opaque base is the app's page colour, and it raises the top and bottom blurs' tint to at least 80% (they aren't glass, so Haze's setting doesn't reach them). Stored as `glass_reduce_transparency` and `glass_increase_contrast`.
11. **No shine** (asked 2026-12-12): Haze centres its specular highlight on each surface, and it showed as a spot (on the bottom bar especially). Glass has no highlight anywhere (`specularIntensity(0f)` in the app style), and the Shine slider and its stored value are gone. Haze's own Increase contrast forces the shine back up to 0.58, so the app applies Increase contrast itself (tone contrast 0.16 and a 0.32 black edge shadow, Haze's values) instead of passing it to Haze.
12. **Menus** (asked 2026-12-12): every dropdown menu (`AppDropdownMenu`: the card, row and player ⋮ menus, the Library type filter) and the format sheet's quality list (`AppExposedDropdownMenu`) are glass over the app backdrop, with the sheets' tint floor, 16dp corners and no shadow (it would show through). Material's menus with glass off. **Send in the clip sheet and the player's play/pause** are plain glass, not emphasis glass, which read as a solid disc with onPrimary content.
13. **Light mode page** (asked 2026-12-12): glass over the near-white light page (`#F8FAFC`) was hard to see. With glass on in light, the page (background and surface) takes `surfaceContainerHigh` (`#E8ECF1`, `withGlassPage` in Theme.kt), and glass, sheets, dialogs, menus and the bar blurs are tinted toward `surfaceContainerLowest` (white) instead of the page (`LocalGlassTint`). Fills on the page that were about its grey (`surfaceVariant` artwork placeholders, the `primaryContainer` Favorites tile, the `surfaceContainerHigh`/`Highest` search field and filled cards) turn white (`surfaceContainerLowest`), as they vanished into it. Dark, and light with glass off, are unchanged.
