# Mekora Player

An Android app that downloads audio (MP3) and video (MP4) from YouTube, YouTube Music, Facebook, TikTok, X, Instagram and Pinterest, entirely on your phone, and plays them in its own player alongside the music already on your phone. It embeds [yt-dlp](https://github.com/yt-dlp/yt-dlp), Python and FFmpeg through [youtubedl-android](https://github.com/yausername/youtubedl-android); there is no server.

Share a link from any app, pick MP3 or video, and the file lands in your Music or Movies folder, ready to play, queue or add to a playlist.

> For personal use. Only download what you have the right to, and respect copyright and each platform's terms.

## Features

### Download

- **Sites**: YouTube, YouTube Music, Facebook, TikTok, X, Instagram and Pinterest (links below). Other sites are tried too, flagged as "may fail".
- **MP3** at 128, 192 or 320 kbps, with cover art and title/artist tags (each can be turned off), or **MP4** at Best, 1080p, 720p, 480p or 360p.
- **See before you download**: the video's details and an estimated file size.
- **Share to download**: pick Mekora Player in any app's share sheet, or use the **Download MP3** / **Download Video** share shortcuts. Optional "Always download as MP3/video" skips the format sheet.
- **Copied links**: tap the link field and a supported link you copied is suggested under it, one tap to fetch. Can be turned off.
- **Site logos**: tap one to open that site's app, or its Play Store page when it isn't installed.
- **Background downloads**: pause, resume, cancel and retry; 1–3 at once; optional Wi-Fi only; optional "faster downloads" with several connections per file.
- **Notifications**: progress (with Cancel), finished (with Open and Share), failed (with Retry). Tapping one opens the player or the matching Library tab.
- **Login cookies**: import a `cookies.txt` for private or login-only posts. Cookies stay on the phone.
- **Keeps working when sites change**: yt-dlp updates itself in the app (daily check, plus an automatic update and retry when a site breaks), or update it by hand.

### Save

- **Save to** the Music and Movies folders, or the Download folder, inside `MekoraPlayer`.
- **File names** from the title (shortened to 50 characters) or the site's video ID.
- Files are in your normal storage, so other music and gallery apps see them too.

### Library

- **Active / Completed / Failed** tabs, search by title or uploader, filter by All / MP3 / MP4, thumbnails with date, size and file type.
- **Rename** in place (same folder, no extra permission), **delete**, **share** files or their **original link**, **open with** another app.
- **Hold to select several** to share, add to the queue or delete at once.

### Audio clips

- Pick a range of a finished download and preview it, with the clip's start, end and play time.
- **Send** it as an `.m4a` (not kept), or **Save** it to `Music/MekoraPlayer/Clips`.

### Player

- **Mini player** above the tabs and a **full-screen player** with cover art and a seek bar.
- **Background playback** with notification and lock-screen controls.
- **MP4s play as audio**, with a Video / Audio switch in the full-screen player.
- **Up next**: Play next and Add to queue from any track's menu; drag to reorder, remove, next and previous.
- **Play mode** chip: Play, Repeat all, Repeat one, Shuffle.
- **Sleep timer**: 15, 30, 45 or 60 minutes, or at the end of the current track.
- **Favorite** and **Add to playlist** chips.

### Home

- **Recent downloads**: hold one for Play next or Add to queue. **See all** lists every download as a track list.
- **Playlists**: Favorites, your own playlists and a "+ New playlist" card.
- **Your phone's music folders** (MP3, M4A, AAC, FLAC, OGG, WAV) with their cover art, and saved Clips first. The app plays them but never changes them.

### Playlists

- Create, rename and delete (Favorites can't be renamed or deleted).
- Play all or from any song, remove songs, drag to reorder, Play next and Add to queue.
- Downloads and phone files can share a playlist; songs that can't be found show as "Not on this phone".

### Look and privacy

- Light, dark or system theme, colours from the app icon or your wallpaper, compact bars.
- **Private**: no account, no ads, no tracking. The app only talks to the sites you download from and to GitHub to update yt-dlp.
- Open source (GPL-3.0), with a licences screen and a link to the source code in the app.

### Supported links

| Site | Links it recognises |
|---|---|
| YouTube | `youtube.com/watch`, `youtu.be`, `/shorts/`, `/live/`, `m.youtube.com` |
| YouTube Music | `music.youtube.com` (defaults to MP3) |
| Facebook | `/videos/`, `/reel/`, `/watch`, `/share/v/`, `fb.watch` |
| TikTok | `/@user/video/`, `vm.tiktok.com`, `vt.tiktok.com`, `/t/` |
| X | `x.com/…/status/`, `twitter.com/…/status/` |
| Instagram | `/reel/`, `/reels/`, `/p/`, `/tv/` (video posts and reels) |
| Pinterest | `/pin/` on pinterest.com and its country sites, `pin.it` (video pins) |

Other sites are passed to yt-dlp too, flagged as "may fail". TikTok photo posts download as their sound only (MP3). Instagram photo posts and Pinterest image pins aren't supported. Instagram sometimes refuses downloads without a login, which the app can't provide.

## Install

Requires **Android 10 or newer** on a 64-bit ARM phone (arm64-v8a), which covers practically every phone from the last several years.

Download the APK from [Releases](https://github.com/vantheythorng/Multi-Downloader/releases). The app is not on Google Play, whose policy doesn't allow YouTube downloaders.

## Build

Requirements: Android Studio with JDK 21, Android SDK platform 37. Gradle 9.4.1 and AGP 9.2.1 come with the wrapper.

```sh
./gradlew :app:assembleDebug        # app/build/outputs/apk/debug/Mekora-Player_dev_<versionName>_<versionCode>.apk
./gradlew :app:testDebugUnitTest    # unit tests
./gradlew :app:lintDebug
```

Builds target arm64-v8a only, so the APK carries a single copy of the native Python and FFmpeg. APKs are named `Mekora-Player_<dev|pro>_<versionName>_<versionCode>.apk` (debug = `dev`, release = `pro`); the version comes from `gradle/libs.versions.toml`.

### Release signing

Release builds are shrunk with R8 and signed from `secret/keystore.properties`, which is git-ignored:

```properties
storeFile=./secret/your-keystore.jks
storePassword=…
keyAlias=…
keyPassword=…
```

`storeFile` is relative to the project root. Without this file, `./gradlew :app:assembleRelease` still builds, but the APKs are unsigned. Keep the keystore backed up: every update must be signed with the same key.

### Instrumented tests

`connectedAndroidTest` uninstalls the app afterwards, which wipes its data on your phone. To keep it, install the test APK and run it directly:

```sh
./gradlew :app:assembleDebug :app:assembleDebugAndroidTest
adb install -r app/build/outputs/apk/debug/Mekora-Player_dev_*.apk
adb install -r app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
adb shell am instrument -w com.kwan.multidownloader.test/androidx.test.runner.AndroidJUnitRunner
adb uninstall com.kwan.multidownloader.test
```

## How it works

A shared or pasted link becomes a Room row plus a WorkManager job. The worker is the only part that runs yt-dlp; the finished file is copied into MediaStore so other apps can open and share it. Playback goes through a Media3 `MediaSessionService`, which the app drives through one `MediaController`; downloads and phone files are both `PlayableMedia` to it.

```
app/src/main/java/com/kwan/multidownloader/
├── ui/       Compose screens: Home (recent, playlists, phone folders), Download, Library, player, Settings
├── playback/ PlaybackService (Media3 session, background playback), PlayerConnection, PlayableMedia
├── share/    Share receiver, share intents, sharing shortcuts, opening the sites' apps
├── domain/   Link parsing (UrlParser), models, size estimates
├── engine/   DownloadEngine + YtDlpEngine, yt-dlp options, error mapping, yt-dlp updates
├── data/     Room database (downloads, playlists), DataStore settings, cookies, MediaStore saving,
│             audio clips, the phone's music (device/)
├── work/     DownloadWorker, scheduling, notifications
└── di/       Koin modules
```

Built with Jetpack Compose and Material 3, Koin, Room, DataStore, WorkManager, Media3 (ExoPlayer and session for the player, Transformer for clips), Coil, Reorderable and kotlinx.serialization.

### 16 KB page-size devices

youtubedl-android 0.18.1 bundles libwebp aligned to 4 KB pages, so on 16 KB-page devices FFmpeg can't start ([upstream issue #365](https://github.com/yausername/youtubedl-android/issues/365)). The app ships libwebp 1.6.0 rebuilt with 16 KB alignment (`app/src/main/jniLibs/`, built by `tools/webp16k/build.sh`) and swaps it in on those devices only (`engine/Ffmpeg16kFix.kt`). It stops patching once upstream's own libraries are aligned.

## Licence

Mekora Player is free software, licensed under the **GNU General Public License v3.0**. See [LICENSE](LICENSE).

Copyright © 2026 K'wan

It builds on these open-source projects, also listed in the app under **Settings → About → Open-source licences**:

| Project | Licence |
|---|---|
| yt-dlp | Unlicense |
| youtubedl-android | GPL-3.0 |
| FFmpeg | LGPL-2.1 / GPL-2.0 |
| libwebp | BSD-3-Clause |
| Python | PSF License |
| aria2 | GPL-2.0 |
| QuickJS | MIT |
| AndroidX, Kotlin, Koin, Coil, OkHttp, Jackson, Apache Commons, Reorderable | Apache-2.0 |
| Simple Icons (platform logos) | CC0-1.0 |

The platform logos are trademarks of their owners and are shown only to label which site a link is from; Mekora Player isn't affiliated with or endorsed by any of them.

youtubedl-android is GPL-3.0, which is why the app is GPL-3.0 too: anyone distributing it must also make its source available under the same licence.

## Author

K'wan · [github.com/vantheythorng/Multi-Downloader](https://github.com/vantheythorng/Multi-Downloader)
