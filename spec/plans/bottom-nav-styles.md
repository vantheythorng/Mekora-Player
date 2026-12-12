# Plan E: Bottom bar styles (Compact, Full size, Floating)

Status: Built (2026-12-12).

## Context
Today Settings → Appearance has a switch, **"Compact top and bottom bars"** (`Settings.compactBars`, default on): on gives the 56dp `CompactNavigationBar`, off gives Material 3's 80dp `NavigationBar`. The same switch sets the top bars' height (56dp or 64dp, `topBarHeight()`).

The user wants:
- a third style, a **floating round** bottom bar: a pill-shaped bar that floats above the bottom edge, with space around it;
- the switch replaced by a **dialog to pick one of the three**: Compact, Full size, Floating.

## The three styles

| Style | Shape | Height | Labels | Content |
| --- | --- | --- | --- | --- |
| Compact (today's "on") | Full-width bar, square edges | 56dp + system nav inset | Under icons | Stops above the bar |
| Full size (today's "off") | Material 3 `NavigationBar` | 80dp + system nav inset | Under icons, pill behind the selected one | Stops above the bar |
| Floating (new) | Fully rounded pill, 16dp from the sides, 12dp above the system nav area | 64dp | Under icons, soft-tint pill behind the selected one | Passes behind the bar (open question 2) |

The selected tab uses `softTint` (Theme.kt) in Full size and Floating, like today.

## Steps

1. **Setting** (`data/settings/SettingsRepository.kt`):
   - new `enum class BottomBarStyle { COMPACT, FULL, FLOATING }`, `Settings.bottomBarStyle`, stored as its name under a new key `bottom_bar_style`;
   - **migration:** when `bottom_bar_style` is missing, read the old `compact_navigation` boolean: true → `COMPACT`, false → `FULL`, missing → `COMPACT` (today's default). Nobody's choice changes on update. Drop `compactBars` once nothing reads it.
2. **Settings screen** (`SettingsScreen.kt`, `AppearanceSection`): replace the switch with the existing `ChoiceRow` (a row that opens a radio-button dialog, as Default format and Theme already do): title "Bottom bar", options Compact / Full size / Floating, the current one as its summary. New strings; remove `settings_compact_bars` and its hint.
3. **Floating bar** (new `ui/components/FloatingNavigationBar.kt`), next to `CompactNavigationBar`:
   - a `Surface` with `CircleShape` (fully rounded ends), the navigation bar's container colour and a shadow so it reads as floating;
   - padded by the system navigation and horizontal insets plus its margins, and capped at 480dp wide, centred, so it doesn't stretch in landscape or on the Fold's inner screen;
   - items reuse `CompactNavigationBarItem`'s behaviour (`selectable`, `Role.Tab`, `selectableGroup`), with a soft-tint pill behind the selected icon; each item keeps a 48dp touch target.
4. **App root** (`MainActivity.kt`): `BottomBar` picks one of the three from the setting. `LocalCompactBars` becomes `LocalBottomBarStyle`, read by `BottomBar` and `topBarHeight()`.
5. **Content behind the floating bar** (if open question 2 is yes):
   - with Floating, the bar is drawn over the content instead of in the Scaffold's `bottomBar` slot, so content scrolls behind and around it;
   - every scrolling screen adds the bar's height and margins to its bottom `contentPadding`, so its last row scrolls clear: Home grid, Download, Library list, Settings, Licences, folder and track lists, Playlist. Pass it down through a CompositionLocal rather than changing every screen's signature;
   - keep the keyboard fix from 2318b5e (content shrinks above the keyboard, not above a bar it covers).
   - This is the same change step 3 of [glass-controls.md](glass-controls.md) needs: build it once, here.
6. **Mini player:** with Floating, it sits just above the floating bar, with the same side margins and rounded corners, so the two read as one group.
7. **Top bars** (open question 1): `topBarHeight()` follows the new setting.

## Testing
- Unit: the setting migration (old true / false / missing → style), the enum's round trip through DataStore.
- On the Galaxy S10+ (3-button navigation) and a gesture-navigation emulator, each style:
  - switching styles from the dialog, and the choice surviving a restart;
  - the last row of every scrolling screen reachable, with and without the mini player;
  - landscape, with the camera cutout and side navigation buttons;
  - the keyboard open on the Download tab;
  - Licences, which has no bottom bar.
- Light and dark theme, dynamic colour on and off.

## Relation to other plans
- [glass-controls.md](glass-controls.md) puts glass on the bottom bar, **Floating style only**: turning the Glass effects switch on also switches the bar to Floating. Its content-behind-the-bar work is already done here.

## Decisions (2026-12-12)
Built with the plan's suggestions, which the user can still change:
1. **Top bars:** 64dp with Full size, 56dp with Compact and Floating (`topBarHeight()`).
2. **Content behind the floating bar:** yes. With Floating, the Scaffold leaves out the bottom inset and each scrolling screen adds `LocalBottomContentPadding` (the measured height of the floating mini player + bar, less the keyboard, plus 8dp).
3. **Floating bar labels:** icons with labels.
4. **Default for new installs:** Full size (2026-12-12; it was briefly Floating while glass was the default look). The app's default look is dark, Full size bar, glass off, English. Anyone who saved a choice with the old switch keeps it.
