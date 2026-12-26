# Gravity Music

A calm, dark glassmorphic music player available as **both a native Android app (Kotlin / Jetpack Compose)** and a **Web app (React / Tailwind CSS / Web Audio API)** — built completely from scratch with dynamic album-art aurora backdrops, live synced lyrics, a real-time Sonic Lab soundscape mixer, and privacy-first local storage.

---

## Live Demo

- **Web App (GitHub Pages):** `https://<your-username>.github.io/<your-repo>/`
  - Auto-deploys on every push to `main` via `.github/workflows/deploy-web.yml`.
  - After pushing to GitHub, open **Settings → Pages → Build and deployment → Source: GitHub Actions**.
- **Interactive Preview:** [Open Gravity Music Preview](https://ais-pre-yz6tfv2225mglvg65ppyc5-296211934509.europe-west1.run.app)

---

## Features (Android & Web)

| Feature | Android (`app/`) | Web (`web/`) |
| --- | :---: | :---: |
| Dark glassmorphic UI + dynamic album-art aurora backdrop | Yes | Yes |
| Unified parallel search: **Audius** + **Internet Archive** + **iTunes** + **LRCLIB** | Yes | Yes |
| Lyric-phrase search with matched lyric snippets | Yes | Yes |
| Live auto-scrolling synced lyrics with tap-to-seek | Yes | Yes |
| **Sonic Lab** procedural ambient mixer (Rain, Vinyl, Cosmic Drone, Night Breeze) | Yes (`AudioTrack`) | Yes (Web Audio API) |
| Speed & pitch vibe presets (*Slowed + Deep, Tape Chill, Airy Lift, Nightcore*) | Yes (`PlaybackParams`) | Yes (`playbackRate` + `preservesPitch`) |
| 5-band Equalizer + Bass Boost | Yes (Hardware EQ) | Yes (`BiquadFilterNode`) |
| Dual-mode **Orbit Rings / Harmonic Spectrum** visualizer | Yes (Compose Canvas) | Yes (Canvas + `AnalyserNode`) |
| **A–B seamless looping** & sleep timer | Yes | Yes |
| **Lyric Moments** bookmark postcards + share | Yes (Room v2) | Yes (`localStorage`) |
| Local playlists, favorites, history & taste stats | Yes (Room v2) | Yes (`localStorage`) |
| Import your own local audio files (MP3/M4A/WAV/FLAC/OGG) | Yes | Yes |
| One-tap **Open Full Song** handoff for 30s licensed previews | Yes | Yes |

---

## Catalog & Licensing Honesty

Free public music APIs cannot legally stream copyrighted major-label or movie-soundtrack audio in full. Gravity Music solves this transparently with a hybrid model:

1. **Full-length open audio:** **Audius** independent catalog, **Internet Archive** open MP3s, and your own **local audio files** play in full.
2. **Major-label & movie soundtracks (OSTs):** **iTunes** returns searchable 30-second licensed previews clearly marked with a `PREVIEW` badge and a one-tap **Open Full Song** handoff to YouTube Music, YouTube, Spotify, or Apple Music.
3. **Full lyrics:** **LRCLIB** provides free synced & plain lyrics plus lyric-phrase search.

No accounts, no cloud tracking, and no API keys required.

---

## Repository Structure

```text
.
├── app/                         # Native Android app (Kotlin, Jetpack Compose, Room, Retrofit)
├── gradle/                      # Gradle version catalog & wrapper config
├── web/                         # Web app (React 18, Vite 6, Tailwind CSS, Web Audio API)
│   ├── src/components/          # AmbientBackdrop, OrbitVisualizer, SonicLabModal, NowPlayingModal, etc.
│   └── src/services/            # musicApi.ts, audioEngine.ts, colorExtractor.ts, storage.ts
└── .github/workflows/
    └── deploy-web.yml           # Automatic GitHub Pages deployment for web/
```

---

## Run in VS Code

### Web Version (Fastest — runs in seconds)

Requires **Node.js 18+**.

```bash
cd web
npm install
npm run dev
```

Open the local URL printed by Vite (typically `http://localhost:5173`).

To create a production build:

```bash
cd web
npm run build
npm run preview
```

### Android Version

Requires **Android Studio** (or the Gradle CLI with JDK 17 & Android SDK):

```bash
./gradlew assembleDebug
```

Open the root folder in Android Studio to run on an emulator or physical device.

---

## Built With

- **Web:** React, TypeScript, Vite, Tailwind CSS, Lucide Icons, Web Audio API
- **Android:** Kotlin, Jetpack Compose, Material 3, Room, Retrofit, Moshi, Coil, Coroutines & Flow
- **Open APIs:** Audius v1, Internet Archive, iTunes Search API, LRCLIB

All code, visuals, and audio synthesis in this repository are written from scratch.
