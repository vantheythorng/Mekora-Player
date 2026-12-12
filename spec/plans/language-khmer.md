# Plan F: App language, with Khmer

Status: Built, not committed (2026-12-12); not yet tested on a device. The Khmer text is a draft for a native speaker to check.

## Context
The app is English only (`res/values/strings.xml`: 276 strings and 2 plurals; no text is hard-coded in Kotlin). The user wants a **Language** setting with **Khmer** added, each choice shown with its **flag**.

Decided 2026-12-12: the app has **two languages, English and Khmer**, and **English is the default**. It doesn't follow the phone's language: a phone set to Khmer still opens the app in English until Khmer is chosen in the app.

## The setting
Settings → Appearance → **Language**, the first row of the section. It's a `ChoiceRow` (the radio-button dialog Theme uses), with a flag before each name and each language written in itself, so someone who can't read the current language can still find theirs:

| Choice | Shown as | Stored as |
| --- | --- | --- |
| English (default) | 🇬🇧 English (open question 1) | `en`, or nothing saved |
| Khmer | 🇰🇭 ខ្មែរ | `km` |

The row's summary shows the current choice with its flag. Choosing one applies straight away: the screen redraws in the new language, staying on Settings.

**Flags** are the emoji 🇰🇭 and 🇬🇧, drawn by the phone's emoji font: no image files, and they match the rest of the phone. Galaxy phones and Android's own emoji font both have them. If one is missing on some phone, it shows as two letters (KH), still readable.

## How the language is applied
One path on every Android version (10 to 16), in an `AppLanguage` helper (`ui/language/AppLanguage.kt`):
- **Saved** in `SharedPreferences`, not DataStore, because it must be read instantly when a screen starts. Nothing saved means English.
- **Applied** in `MainActivity.attachBaseContext`, which wraps the context in the chosen language (`createConfigurationContext`). Because the app always sets a language, the phone's never shows through. Changing it calls `recreate()`.
- **Outside the screen:** download notifications (`DownloadNotifications.kt`, created from WorkManager) and the player's notification use the application context, which is in the phone's language. They get their text from `AppLanguage.context(context)`, a context in the app's language. Notification **channel names** are set when created, so they're renamed on a language change.
- **Not used:** Android 13's per-app language (`LocaleManager`) and its entry in phone Settings → Apps → Language. That entry follows the phone by default and would be a second control competing with the app's own, so the app declares no locale config and stays out of that screen. AppCompat isn't needed either.

## Translation
- New `res/values-km/strings.xml` with every string and both plurals. Khmer has one plural form, so each plural has only `other`.
- Names stay in English: Mekora Player, YouTube, TikTok, MP3, MP4, yt-dlp, FFmpeg and the other project names on the Licences screen.
- Placeholders (`%1$s`, `%1$d`) and Android's formatting (`\'`, `\n`) must come through unchanged; a unit test checks every Khmer string has the same placeholders as its English one.
- Error text yt-dlp itself prints (shown under "Details") stays English: it isn't the app's.
- Dates and "3 minutes ago" come from Android (`DateUtils`); they follow the app's language as long as they're formatted with the wrapped context, which the step 1 helper makes the rule.
- **Who translates:** open question 2.

## Khmer text in the layout
Khmer stacks vowel signs and subscript consonants above and below the line, so it needs more height than English, and long words have no spaces to break at.
- Check every fixed-height place for clipped tops and bottoms: the 56dp top bars, the Floating bar's labels (`labelSmall`, one line), the Compact bar, tab titles in Library, chips in the player, the filter circle, buttons and the mini player.
- If they clip, give Khmer a little more line height in `ui/theme/Type.kt` (only when the language is Khmer) rather than making the bars taller for everyone.
- Phones draw Khmer with their own font (Noto Sans Khmer on most); no font is bundled.

## Steps
1. `AppLanguage` helper: read and save the choice, wrap a context; `attachBaseContext` in `MainActivity`.
2. Language row and dialog in `SettingsScreen.kt`; new string: "Language".
3. Notifications and channel names through the app's language.
4. `values-km/strings.xml`.
5. Line-height fixes found while testing.

## Testing
- Unit: every Khmer string and plural has the English one's placeholders; no English string is missing from Khmer (a lint `MissingTranslation` check does this too).
- Galaxy S10+ (Android 12) and an Android 13+ emulator:
  - switch English ↔ Khmer from Settings; the screen redraws and stays on Settings;
  - the choice survives closing the app and restarting the phone;
  - a fresh install opens in English;
  - download notifications and the player notification are in the chosen language;
  - every screen in Khmer, portrait and landscape: nothing clipped or overflowing; the Floating, Compact and Full size bars.
- Phone set to Khmer, nothing chosen in the app: the app is in English. Then choose Khmer: the app is in Khmer; set the phone back to English: the app stays in Khmer.

## Decisions (2026-12-12)
Built without waiting on the open questions, using the suggestions; easy to change:
1. **English's flag:** 🇬🇧.
2. **Translation:** drafted (`values-km/strings.xml`, every string and plural) for a native speaker to check.
3. **Where the row goes:** first row of Appearance.

## As built
- `ui/language/AppLanguage.kt`: the two languages with flag and own name, saved in `SharedPreferences` (`app_language`), `wrap` for `attachBaseContext`, `applyTo` for the application's resources.
- `attachBaseContext` in `MainActivity`, `ShareReceiverActivity` and `PlaybackService`; `MultiDownloaderApp` applies it in `onCreate` and again in `onConfigurationChanged`, and `applyLanguage()` renames notification channels and republishes the share shortcuts after a change.
- `app_name`, `share_label_download` and `home_url_placeholder` are marked `translatable="false"`.
- `TranslationTest`: every string translated, placeholders match, English is the default.

## Open questions
1. **English's flag:** 🇬🇧 (United Kingdom), 🇺🇸 (United States), or no flag for English?
2. **Translation:** will you provide the Khmer text (I add the file with English placeholders to fill in), or should I draft it for a native speaker to check?
3. **Where the row goes:** Appearance (suggested), or its own section at the top of Settings?
