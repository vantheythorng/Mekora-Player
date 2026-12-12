# Plan I: Settings in pages

Status: Built (2026-12-12), with the planned answers to the decisions. Compiles and the unit tests pass; not yet tried on a device.

## Why
Settings was one long scroll of 26 rows in 8 sections: Downloads (10), Sharing (2), Downloader (2), Background downloads (1), Appearance (6, one opening Glass), Privacy and About. What you want is hard to find, and changing the theme means scrolling past every download option.

## What
Settings becomes a short list of 7 rows. Each row shows its current values and opens a page with that section's settings:

| Row | Under its title | Its page |
|---|---|---|
| Downloads | Audio (MP3) · Music and Movies folders | Default format, video quality, MP3 bitrate, save location, file name, simultaneous downloads, Wi-Fi only, embed thumbnail, embed metadata, aria2c; then **Background downloads**: Battery usage |
| Sharing | Ask every time (show the format sheet) | Quick download (with its hint), suggest copied links |
| Appearance | Dark · Glass: On | Theme, Glass ›, bottom bar, app icon, dynamic colour |
| Language | English | No page: opens the same picker as now |
| Downloader | Version: (yt-dlp's) | Version and Update now, check for updates daily |
| Privacy | | The "Your data stays with you" card |
| About | Version 1.0.3 | The notice, source code, Licences › |

- **Row look:** each row has an icon in a tinted circle, then its title and current values, then a ›. Rows sit in rounded groups: Downloads and Sharing; Appearance and Language; Downloader; Privacy and About. With glass on, the groups are glass, like the Home cards.
- **Moved settings:**
  - Battery usage moves into Downloads, because it is about downloads finishing in the background.
  - Language becomes its own top-level row, because it isn't about how the app looks.
- **Deeper pages:**
  - Glass stays its own page, now under Appearance.
  - Licences stays under About.
  - Both go one level deeper than today.
- **Unchanged:** every setting keeps its control, wording and saved value. Only where it lives changes.

## How
- **Navigation:**
  - The Settings tab becomes a nested graph, `navigation<SettingsGraph>(startDestination = SettingsRoute)`.
  - It holds `SettingsRoute` (the list), one `SettingsPageRoute(page: SettingsPage)` for the five pages, `GlassRoute` and `LicencesRoute`.
  - `SettingsPage` is an enum (DOWNLOADS, SHARING, APPEARANCE, DOWNLOADER, PRIVACY, ABOUT) carrying each page's title and icon.
- **Selected tab:** the bottom bar's selected tab comes from the graph. Any Settings page keeps the Settings tab selected, so the special case for Glass in `BottomBar.isSelected` goes.
- **Top bar:**
  - Pages get the shared top bar with the page's title and the back button, as Glass and Licences have now.
  - `MainActivity`'s `onGlass` and `onLicences` checks become one "is this a Settings page" check, with the title taken from the route.
- **Tapping the tab you're on** goes back to its first screen: the Settings list from a page, Glass or Licences, and Home from a folder, All downloads or a playlist (`TopLevelRoute.start`). Another tab still opens on its last screen.
- **Code:**
  - Split `SettingsScreen.kt` (523 lines) into:
    - `SettingsScreen.kt`: the list and its Language row.
    - `SettingsRows.kt`: `ChoiceRow` (its picker now `ChoiceDialog`), `SwitchRow`, `Hint`, `SectionHeader`, and the new `SettingsColumn`, `SettingsGroup`, `SettingsLinkRow` and `SettingsGroupDivider`.
    - `SettingsPages.kt`: the `SettingsPage` enum, `SettingsPageScreen`, and each section's composable moved as it is, minus its heading (the top bar has the title).
  - Each page gets its own `SettingsViewModel` from Koin. All of them read the same `SettingsRepository`, so nothing is copied.
  - The yt-dlp update toast moves to the Downloader page.
- **Summaries:** the list's current-value lines come from `Settings`, which is already loaded. Only the yt-dlp version comes from the extractor, as on today's page.
- **Strings:** none new. Page titles are the old section titles, and summaries join existing strings with " · ".

## Decisions to confirm
1. **Language:** a top-level row (planned), or inside Appearance?
2. **Battery usage:** inside Downloads (planned), or its own row?
3. **Downloader:** its own page (planned), or the bottom of Downloads? It holds only two rows.
4. **Privacy:** its own page (planned), or folded into About?
5. **Search** across all settings: not planned, since 24 settings in 6 pages are easy to scan.

## Checks
- Every setting still changes and saves from its new page. Each page scrolls under the top bar with its tint, as Glass does now.
- Back from a page returns to the list. Back from Glass or Licences returns to Appearance or About.
- With the Settings tab selected and a page open, switching tabs and coming back restores the page. Tapping the Settings tab again goes back to the list.
- Glass on and off, light and dark, all three bottom bars, English and Khmer (long titles in the summaries).
- Setup is unchanged. It has its own screens.
