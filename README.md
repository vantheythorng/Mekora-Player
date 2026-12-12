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

- Pick a range of a finished download, or of a song in your phone's music folders, and preview it, with the clip's start, end and play time.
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

- **Recently played**: the last 10 songs played, downloads and phone files, newest first.
- **Recent downloads**: **See all** lists every download as a track list.
- Hold a song in either row for Play next, Add to queue, Share, Clip audio and, for a download, Delete.
- **Playlists**: Favorites, your own playlists and a "+ New playlist" card.
- **Your phone's music folders** (MP3, M4A, AAC, FLAC, OGG, WAV) with their cover art, and saved Clips first. The app plays and clips them but never changes them.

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

Download the APK from [Releases](https://github.com/vantheythorng/Mekora-Player/releases). The app is not on Google Play, whose policy doesn't allow YouTube downloaders.

## Licence

Mekora Player is free software, licensed under the **GNU General Public License v3.0**. See [LICENSE](LICENSE).

Copyright © 2026 K'wan

It builds on these open-source projects, also listed in the app under **Settings → About → Open-source licences**:

| Project | Licence |
|---|---|
| yt-dlp | Unlicense |
| youtubedl-android | GPL-3.0 |
| FFmpeg | LGPL-2.1 / GPL-2.0 |
| Python | PSF License |
| aria2 | GPL-2.0 |
| QuickJS | MIT |
| Simple Icons (platform logos) | CC0-1.0 |
| Geist (typeface) | OFL-1.1 |

The platform logos are trademarks of their owners and are shown only to label which site a link is from; Mekora Player isn't affiliated with or endorsed by any of them.

youtubedl-android is GPL-3.0, which is why the app is GPL-3.0 too: anyone distributing it must also make its source available under the same licence.

## Author

K'wan · [github.com/vantheythorng/Mekora-Player](https://github.com/vantheythorng/Mekora-Player)
