# MultiDownloader — Android App Spec

Oct 28, 2026 · @Vanthey

> The original v1 spec. The app has moved on since (renamed Mekora Player, in-app player, playlists): [TASKS.md](TASKS.md) and [plans/](plans/) are current.

## Overview & goals

MultiDownloader is a Jetpack Compose Android app that downloads audio (MP3) and video (MP4) from YouTube, YouTube Music, Facebook, TikTok and X entirely on the phone, using the Python library yt-dlp embedded in the APK. There is no backend server: extraction, download and conversion all run locally.

**Goals**

- Paste or share a link from any supported app and get an MP3 or MP4 in 2 taps.
- Run 100% on-device: embedded Python runtime + yt-dlp + ffmpeg, no remote API.
- Share any finished file to other apps (WhatsApp, Telegram, Drive, music players).
- Keep downloads running in the background with progress notifications.
- Update the yt-dlp extractor in-app without shipping a new APK.

**Non-goals (v1)**

- Live-stream recording, DRM content, or content behind paywalls.
- Built-in media library or full player (a simple preview only).
- iOS, desktop, or a cloud sync service.
- Distribution on Google Play (see Risks).

## Supported platforms & URL patterns

All five platforms are handled by yt-dlp extractors; the app only needs to recognise the link, pick a platform icon, and pass the URL through. Short links are resolved by yt-dlp itself.

| Platform | URL patterns to accept | MP3 | Video | Notes |
| --- | --- | --- | --- | --- |
| YouTube | `youtube.com/watch?v=`, `youtu.be/`, `youtube.com/shorts/`, `youtube.com/live/`, `m.youtube.com/*`, `youtube.com/playlist?list=` | Yes | Yes | Playlists supported (v1.1). Most sensitive to extractor breakage. |
| YouTube Music | `music.youtube.com/watch?v=`, `music.youtube.com/playlist?list=` | Yes (default) | Optional | Default format = audio. Embed album art + artist/title tags. |
| Facebook | `facebook.com/*/videos/*`, `facebook.com/reel/*`, `facebook.com/watch/?v=`, `facebook.com/share/v/*`, `fb.watch/*`, `m.facebook.com/*` | Yes | Yes | Public posts only; private/group videos need a login, which the app doesn't do. |
| TikTok | `tiktok.com/@user/video/*`, `vm.tiktok.com/*`, `vt.tiktok.com/*`, `tiktok.com/t/*` | Yes | Yes | Prefer no-watermark format when available. Photo slideshows = out of scope v1. |
| X (Twitter) | `x.com/*/status/*`, `twitter.com/*/status/*`, `mobile.twitter.com/*` | Yes | Yes | Tweets with multiple videos return a playlist; sensitive/protected posts need a login, which the app doesn't do. |

**Link detection:** extract the first `http(s)://` URL from shared text (share sheets often add a title before the link), strip tracking params (`si=`, `igsh=`, `utm_*`), then match against the table. Unknown hosts still go to yt-dlp, flagged "unsupported, may fail".

## Functional requirements

The v1 must-haves are local download (FR-1 to FR-5), share-in (FR-6, FR-7) and share-out (FR-8, FR-9); everything else can follow.

| ID | Requirement | Priority | Acceptance criteria |
| --- | --- | --- | --- |
| FR-1 | Paste a URL on Home and fetch media info (title, thumbnail, duration, uploader, available formats) | P0 | Info shown in under 5 s on Wi-Fi for a single video; clear error for unsupported/private links |
| FR-2 | Download audio as MP3 | P0 | `.mp3` at 128 / 192 / 320 kbps (default 192), ID3 tags title + artist, embedded cover art |
| FR-3 | Download video as MP4 | P0 | Quality picker: Best, 1080p, 720p, 480p, 360p; video+audio merged into a single `.mp4` (H.264/AAC preferred for compatibility) |
| FR-4 | Background download queue | P0 | Downloads continue with app closed; progress %, speed and ETA in a notification; up to 2 concurrent (configurable 1 to 3) |
| FR-5 | Save to public storage | P0 | Audio to `Music/MultiDownloader`, video to `Movies/MultiDownloader` (or `Download/MultiDownloader`, user setting); visible in Gallery and music apps |
| FR-6 | Receive shared links from other apps | P0 | App appears in the share sheet of YouTube, YT Music, Facebook, TikTok, X; a bottom sheet opens over the source app with MP3 / Video choice |
| FR-7 | Quick-download from share | P1 | Setting "Always download as …" skips the sheet and enqueues immediately with a toast |
| FR-8 | Share a downloaded file to other apps | P0 | Share button on each history item and on the completion notification; correct MIME type (`audio/mpeg`, `video/mp4`) |
| FR-9 | Share multiple files at once | P1 | Multi-select in History, then one share intent with all files |
| FR-10 | Download history | P0 | List with thumbnail, title, platform, format, size, date, status; actions: open, share, delete file, retry |
| FR-11 | Cancel / pause / retry | P1 | Cancel removes partial files; retry resumes when the server supports ranges |
| FR-12 | In-app yt-dlp update | P0 | "Update extractor" in Settings plus optional weekly auto-check; shows current version |
| FR-13 | Playlist download | P2 | Select all or some entries of a YouTube / YT Music playlist |
| FR-14 | ~~Cookies for login-only content~~ | ~~P2~~ | Removed 2026-12-12: the app downloads public posts only; cookies a user imported before are deleted at start |
| FR-15 | Clipboard detection | P2 | On app open, offer to download a supported link found on the clipboard |

**Non-functional**

- Offline-capable UI; network only for the actual download.
- No analytics or third-party tracking; no data leaves the device except requests to the source platform.
- Cold start under 1.5 s; the Python runtime initialises lazily on first download, not at launch.
- Material 3 with dynamic colour, light and dark themes, English plus localisable strings.

## Architecture

A single-module MVVM app: Compose UI talks to ViewModels, jobs run in a WorkManager foreground worker, and the worker drives an embedded Python engine (yt-dlp + ffmpeg) through one `DownloadEngine` interface.

A shared link and a pasted link both end up as a Room row plus a WorkManager job; the worker is the only component that touches Python, and the finished file goes to MediaStore so it can be shared straight away.

### Package layout

```
app/src/main/java/.../multidownloader/
├── ui/            # Compose screens, theme, navigation
│   ├── home/  downloads/  settings/  components/
├── share/         # ShareReceiverActivity, share-out helpers
├── domain/        # MediaInfo, DownloadRequest, UrlParser, Platform
├── data/          # Room DB, DAO, DataStore, DownloadRepository
├── engine/        # DownloadEngine + YtDlpEngine (youtubedl-android)
├── work/          # DownloadWorker, notifications
└── di/            # Koin modules (appModule, dataModule, engineModule, workModule)
```

## Library choices

Recommendation: use **youtubedl-android** as the download engine. It bundles CPython, yt-dlp, ffmpeg and aria2c as native Android libraries, so the Python requirement is met without building our own Python packaging. It is the same engine used by the open-source app Seal. Chaquopy is the fallback if we later need our own Python code.

### Download engine (Python)

| Option | What it gives | Pros | Cons | Verdict |
| --- | --- | --- | --- | --- |
| [youtubedl-android](https://github.com/yausername/youtubedl-android) (`io.github.junkfood02.youtubedl-android:library`, `:ffmpeg`, `:aria2c`) | Embedded Python 3 + yt-dlp + ffmpeg + aria2c; Kotlin API `YoutubeDL.execute(request) { progress, eta, line -> }` | Proven on Android, ffmpeg included, in-app `updateYoutubeDL()` | Adds roughly 30 to 40 MB per ABI; yt-dlp is driven by CLI-style options | **Use (v1)** |
| [Chaquopy](https://chaquo.com/chaquopy/) + `yt-dlp` pip package | Full Python interpreter inside the app; call `yt_dlp.YoutubeDL` from Kotlin | Direct Python API (`progress_hooks`, `extract_info` as dicts), easy to add Python libs such as `mutagen` | No bundled ffmpeg (needs a separate binary); yt-dlp updates require an APK release or custom pip-at-runtime logic | Fallback |
| Pure Kotlin extractors (NewPipeExtractor etc.) | Kotlin-native extraction | Smaller APK | YouTube only or partial; no Facebook / TikTok / X; violates the Python constraint | Rejected |

### Python-side libraries

- **yt-dlp**: extraction and download for all five platforms; options control format, conversion and metadata.
- **ffmpeg** (bundled): MP3 conversion (`-x --audio-format mp3`), merging separate video and audio streams, embedding thumbnails.
- **aria2c** (optional): multi-connection downloads for faster large files.
- **mutagen** (Chaquopy path only): fine-grained ID3 tag editing if yt-dlp's `--embed-metadata` is not enough.

### Android-side libraries

| Concern | Library |
| --- | --- |
| UI | Jetpack Compose, Material 3, Navigation Compose |
| Architecture | ViewModel + Kotlin Coroutines / Flow, Koin for DI (`koin-android`, `koin-androidx-compose` for `koinViewModel()`, `koin-androidx-workmanager` for `DownloadWorker` injection) |
| Background work | WorkManager (`CoroutineWorker` + `setForeground`, type `dataSync`) |
| Persistence | Room (download tasks, history), DataStore Preferences (settings) |
| Images | Coil 3 (thumbnails) |
| Preview playback | Media3 ExoPlayer (optional, P2) |
| Serialisation | kotlinx.serialization (parse `yt-dlp --dump-json` output) |

Versions are pinned at project setup; check the latest releases of each library then.

## Android integration

Share-in uses an `ACTION_SEND` text filter on a translucent activity; share-out uses MediaStore content URIs, so no FileProvider is needed for public files.

### Share-in: receive links from other apps

A dedicated `ShareReceiverActivity` with a translucent theme shows a Compose `ModalBottomSheet` over the source app, so the user never leaves TikTok or YouTube.

```xml
<activity
    android:name=".share.ShareReceiverActivity"
    android:exported="true"
    android:theme="@style/Theme.MultiDownloader.Translucent"
    android:excludeFromRecents="true"
    android:taskAffinity=""
    android:launchMode="singleTask">
    <intent-filter android:label="@string/share_label_download">
        <action android:name="android.intent.action.SEND" />
        <category android:name="android.intent.category.DEFAULT" />
        <data android:mimeType="text/plain" />
    </intent-filter>
    <!-- Optional: "Open with" for browser links -->
    <intent-filter>
        <action android:name="android.intent.action.VIEW" />
        <category android:name="android.intent.category.DEFAULT" />
        <category android:name="android.intent.category.BROWSABLE" />
        <data android:scheme="https" />
        <data android:host="youtu.be" />
        <data android:host="www.youtube.com" />
        <data android:host="music.youtube.com" />
        <data android:host="www.tiktok.com" />
        <data android:host="vm.tiktok.com" />
        <data android:host="x.com" />
        <data android:host="twitter.com" />
        <data android:host="www.facebook.com" />
        <data android:host="fb.watch" />
    </intent-filter>
</activity>
```

- Read `Intent.EXTRA_TEXT` (and `EXTRA_SUBJECT` as a fallback), extract the first URL, then fetch info.
- On Android 12+ the VIEW filter only works if the user enables "Open supported links" for the app; the share sheet is the main path.
- Optional `ChooserTargetService` replacement: publish Sharing Shortcuts ("Download MP3", "Download Video") so one tap in the share sheet starts the right format.

### Share-out: send files to other apps

- Files are written via `MediaStore` (API 29+), giving a `content://` URI that is shareable as-is.
- `Intent(ACTION_SEND).setType(mime).putExtra(EXTRA_STREAM, uri).addFlags(FLAG_GRANT_READ_URI_PERMISSION)`, wrapped in `Intent.createChooser`.
- Multiple files: `ACTION_SEND_MULTIPLE` with `EXTRA_STREAM` as an `ArrayList<Uri>`; MIME `*/*` when mixing audio and video.
- Files in app-private storage (temp) are never shared; if an "app-private" save location is added later, expose it through `FileProvider`.

### Storage flow

1. yt-dlp downloads and converts into `cacheDir/downloads/<taskId>/` (fast, no permission needed).
2. On success, copy the final file into MediaStore (`Audio.Media` for MP3 in `Music/MultiDownloader`, `Video.Media` for MP4 in `Movies/MultiDownloader`) with `IS_PENDING = 1`, then set it to 0.
3. Delete the temp folder; store the MediaStore URI in Room.

### Permissions and manifest

| Permission | Why | SDK |
| --- | --- | --- |
| `INTERNET` | Downloading | all |
| `POST_NOTIFICATIONS` | Progress and completion notifications (runtime prompt) | 33+ |
| `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_DATA_SYNC` | Long-running WorkManager foreground work | 28+ / 34+ |
| `WRITE_EXTERNAL_STORAGE` with `maxSdkVersion="28"` | Saving to public folders on Android 8 to 9 only | 26 to 28 |

No `READ_MEDIA_*` permission is needed: the app only reads the files it created.

### Build configuration

- `minSdk 26`, `targetSdk` / `compileSdk` = latest stable (35+).
- ABI splits for `arm64-v8a`, `armeabi-v7a`, `x86_64` (emulator), so each APK carries one native Python + ffmpeg.
- `android:extractNativeLibs="true"` / `packaging { jniLibs.useLegacyPackaging = true }` as required by youtubedl-android.
- Initialise `YoutubeDL.getInstance().init(context)` and `FFmpeg.getInstance().init(context)` lazily on a background dispatcher.

## Screens & UX flows

The app has 3 bottom-nav tabs (Home, Downloads, Settings) plus the share bottom sheet, which is the most-used entry point.

| Screen | Composable | Key elements | States |
| --- | --- | --- | --- |
| Home | `HomeScreen` | URL text field with Paste button, supported-platform icons, "Fetch" button, clipboard suggestion chip | Empty, Loading info, Info loaded, Error |
| Media info / format sheet | `FormatBottomSheet` (shared by Home and share-in) | Thumbnail, title, uploader, duration; segmented toggle **Audio (MP3)** / **Video (MP4)**; quality dropdown; estimated size; "Download" button | Loading, Ready, Error with Retry |
| Downloads | `DownloadsScreen` | Tabs: Active / Completed / Failed; each row has thumbnail, title, platform icon, progress bar, speed, ETA; row actions Pause / Cancel / Retry / Share / Open / Delete; multi-select for bulk share or delete | Empty, List |
| Settings | `SettingsScreen` | Default format and quality, MP3 bitrate, save location, concurrent downloads, Wi-Fi only, quick-download from share, embed thumbnail/metadata, yt-dlp version + Update, theme, about and licences | n/a |
| Share receiver | `ShareReceiverActivity` + `FormatBottomSheet` | Same sheet as Home over a transparent background; closes after Download and shows a toast "Added to queue" | Loading, Ready, Unsupported link |

### Flow A: share from TikTok and download MP3

1. User taps Share in TikTok and picks **MultiDownloader**.
2. Bottom sheet opens over TikTok showing "Loading info…", then title + thumbnail.
3. User taps **Audio (MP3)** then **Download**; the sheet closes with a toast.
4. Notification shows progress; on completion it shows "Saved to Music" with actions **Share** and **Open**.
5. Tapping **Share** opens the Android chooser with the MP3 attached.

### Flow B: paste a link in the app

1. User opens the app; a chip offers the YouTube link on the clipboard.
2. Tap the chip, info loads, and the format sheet opens.
3. Choose **Video, 720p**, then Download; the Downloads tab shows progress.

### Flow C: quick download (P1)

With "Always download as MP3" enabled, sharing a link skips the sheet entirely: the job is enqueued and only a toast appears.

### Notifications

- Channel **Downloads (progress)**: low importance, ongoing, with a Cancel action; one grouped summary when several jobs run.
- Channel **Completed**: default importance, actions Open and Share; tap opens the Downloads tab.
- Channel **Errors**: with a Retry action and a short reason ("Private video", "Extractor outdated, update yt-dlp").

## Data model & Kotlin/Python bridge API

One Room table tracks every job from queued to done; a single `DownloadEngine` interface hides yt-dlp so the engine can be swapped (youtubedl-android or Chaquopy) without touching UI code.

### Room entity

```kotlin
@Entity(tableName = "downloads")
data class DownloadEntity(
    @PrimaryKey val id: String,          // UUID, also the WorkManager unique name
    val sourceUrl: String,
    val platform: Platform,              // YOUTUBE, YT_MUSIC, FACEBOOK, TIKTOK, X, OTHER
    val title: String?,
    val uploader: String?,
    val thumbnailUrl: String?,
    val durationSec: Int?,
    val type: MediaType,                 // AUDIO_MP3, VIDEO_MP4
    val quality: String,                 // "192k", "720p", "best"
    val status: Status,                  // QUEUED, FETCHING, DOWNLOADING, CONVERTING, DONE, FAILED, CANCELLED
    val progress: Float = 0f,            // 0..100
    val sizeBytes: Long? = null,
    val contentUri: String? = null,      // MediaStore URI when DONE
    val mimeType: String? = null,
    val error: String? = null,
    val createdAt: Long,
    val completedAt: Long? = null,
)
```

### Engine interface

```kotlin
interface DownloadEngine {
    suspend fun init()
    suspend fun fetchInfo(url: String): MediaInfo          // yt-dlp --dump-single-json
    fun download(req: DownloadRequest): Flow<EngineEvent>  // Progress(pct, etaSec, line) | Done(file) | Error(msg)
    fun cancel(taskId: String)
    suspend fun updateExtractor(): UpdateResult            // yt-dlp self-update
    suspend fun version(): String
}
```

### yt-dlp options per format

| Format | Options passed to yt-dlp |
| --- | --- |
| MP3 | `-x --audio-format mp3 --audio-quality 192K --embed-thumbnail --embed-metadata --convert-thumbnails jpg -o "%(title).80s [%(id)s].%(ext)s"` |
| MP4 best | `-f "bv*[ext=mp4][vcodec^=avc]+ba[ext=m4a]/bv*+ba/b" --merge-output-format mp4 --embed-metadata` |
| MP4 720p | `-f "bv*[height<=720][ext=mp4]+ba[ext=m4a]/b[height<=720]" --merge-output-format mp4` |
| Common | `--no-playlist` (unless playlist mode), `--restrict-filenames` off, `--no-mtime`, `--newline`, `--downloader aria2c` when enabled |

### Chaquopy variant (fallback)

If the engine is switched to Chaquopy, a small Python module provides the same contract:

```python
# src/main/python/engine.py
import json, yt_dlp

def fetch_info(url: str) -> str:
    with yt_dlp.YoutubeDL({"quiet": True, "skip_download": True}) as ydl:
        return json.dumps(ydl.sanitize_info(ydl.extract_info(url, download=False)))

def download(url: str, opts_json: str, out_dir: str, on_progress) -> str:
    opts = json.loads(opts_json)
    opts["outtmpl"] = f"{out_dir}/%(title).80s [%(id)s].%(ext)s"
    opts["progress_hooks"] = [lambda d: on_progress.invoke(json.dumps(d, default=str))]
    with yt_dlp.YoutubeDL(opts) as ydl:
        info = ydl.extract_info(url, download=True)
        return info["requested_downloads"][0]["filepath"]
```

Kotlin calls it with `Python.getInstance().getModule("engine").callAttr("download", …)` on `Dispatchers.IO`.

## Risks, legal, testing, milestones

The biggest risk is platform changes breaking yt-dlp, so in-app extractor updates (FR-12) are a launch requirement, not a nice-to-have.

### Risks

| Risk | Impact | Mitigation |
| --- | --- | --- |
| Platforms change their sites and yt-dlp extractors break (YouTube most often) | Downloads fail for days | In-app yt-dlp update (stable or nightly channel); error message suggests updating |
| YouTube anti-bot measures (PO tokens, JS challenges; recent yt-dlp releases may need an external JavaScript runtime for full YouTube support) | Some formats or videos unavailable | Spike in week 1 to confirm which yt-dlp version and runtime work on-device; fall back to formats that do not need it; cookies option |
| APK size (Python + ffmpeg roughly 30 to 40 MB per ABI) | Large install | ABI splits / App Bundle; drop aria2c if not needed |
| Android kills long downloads | Partial files | WorkManager foreground work + `--continue` resume; retry with backoff |
| Login-only content (FB private, X sensitive) | Fails without login | Out of scope: public posts only (cookie import removed 2026-12-12); the error says so |
| Python cold start (1 to 3 s on first use) | Slow first fetch | Lazy init on a background thread when the share sheet opens |

### Legal and distribution

- Google Play policy prohibits apps that download YouTube content against its Terms of Service; plan distribution via **GitHub Releases / F-Droid / direct APK**, not Play.
- Show a first-run notice: for personal use only; users are responsible for respecting copyright and each platform's terms.
- No circumvention of DRM; DRM-protected content is out of scope.
- yt-dlp is Unlicense; ffmpeg builds are LGPL/GPL; youtubedl-android is GPL-3.0. The app must ship licence notices and, if GPL components are used, publish source under a compatible licence.

### Testing

- **Unit**: URL detection and normalisation (table of real share texts per platform), option builder per format, Room DAO, ViewModel state.
- **Instrumented**: share-in intent launches the sheet; MediaStore insert and share-out intent produce a readable URI in a receiving test app.
- **Engine smoke tests** (manual or nightly on a device): one known public URL per platform, both MP3 and MP4; verify file plays, tags and cover art exist.
- **Devices**: Android 8 (API 26), 10 (scoped storage), 13 (notification permission), 14+ (foreground service types); arm64 and armeabi-v7a.

### Milestones

1. **M0 Spike (1 week)**: youtubedl-android in a blank Compose app; fetch info + MP3 + MP4 for one URL per platform on a real phone. Go/no-go on the engine.
2. **M1 Core download (2 weeks)**: Home screen, format sheet, WorkManager queue, notifications, MediaStore save, Room history.
3. **M2 Share integration (1 week)**: share-in activity + bottom sheet, share-out (single and multiple), quick download.
4. **M3 Settings and updates (1 week)**: settings screen, yt-dlp update, Wi-Fi only, concurrency.
5. **M4 Polish and release (1 week)**: error copy, empty states, dark theme, licences screen, ABI-split release APKs on GitHub.

P2 items (playlists, clipboard detection, preview player) follow after the first release.
