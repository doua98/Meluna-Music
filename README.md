# Meluna Music 🎵

A calm, dark glassmorphic music player available as **both a native Android app (Kotlin / Jetpack Compose)** and a **Web app (React / Tailwind CSS / Web Audio API)**.

Built from scratch with dynamic album-art aurora backdrops, live synced lyrics, a real-time Sonic Lab soundscape mixer, and privacy-first local storage.

---

## 🌐 Live Demo

- **Web App:** [Meluna Music – Live Website](https://doua98.github.io/Meluna-Music/)
- **GitHub Repository:** [doua98/Meluna-Music](https://github.com/doua98/Meluna-Music)
- **Interactive Preview:** [Open Music Player Preview](https://ais-pre-yz6tfv2225mglvg65ppyc5-296211934509.europe-west1.run.app)

The web application is automatically deployed to GitHub Pages through GitHub Actions whenever changes are pushed to the `main` branch.

---

## ✨ Features (Android & Web)

| Feature | Android (`app/`) | Web (`web/`) |
| --- | :---: | :---: |
| Dark glassmorphic UI + dynamic album-art aurora backdrop | Yes | Yes |
| Unified parallel search: Audius + Internet Archive + iTunes + LRCLIB | Yes | Yes |
| Lyric-phrase search with matched lyric snippets | Yes | Yes |
| Live auto-scrolling synced lyrics with tap-to-seek | Yes | Yes |
| **Sonic Lab** procedural ambient mixer (Rain, Vinyl, Cosmic Drone, Night Breeze) | Yes (`AudioTrack`) | Yes (Web Audio API) |
| Speed & pitch vibe presets (Slowed + Deep, Tape Chill, Airy Lift, Nightcore) | Yes (`PlaybackParams`) | Yes (`playbackRate` + `preservesPitch`) |
| 5-band Equalizer + Bass Boost | Yes (Hardware EQ) | Yes (`BiquadFilterNode`) |
| Dual-mode Orbit Rings / Harmonic Spectrum visualizer | Yes (Compose Canvas) | Yes (Canvas + `AnalyserNode`) |
| A–B seamless looping & sleep timer | Yes | Yes |
| Lyric Moments bookmark postcards + share | Yes (Room v2) | Yes (`localStorage`) |
| Local playlists, favorites, history & taste stats | Yes (Room v2) | Yes (`localStorage`) |
| Import local audio files (MP3/M4A/WAV/FLAC/OGG) | Yes | Yes |
| One-tap Open Full Song handoff for 30-second licensed previews | Yes | Yes |

---

## 🎧 Catalog & Licensing

Free public music APIs cannot legally provide unrestricted full-length streaming of copyrighted major-label or movie-soundtrack audio. Meluna Music uses a hybrid model:

1. **Full-length open audio:** Audius independent catalog, Internet Archive open MP3s, and your own local audio files.
2. **Major-label & movie soundtracks (OSTs):** iTunes provides searchable 30-second licensed previews, clearly marked with a `PREVIEW` badge and an Open Full Song handoff to YouTube Music, YouTube, Spotify, or Apple Music.
3. **Lyrics:** LRCLIB provides free synced and plain lyrics, including lyric-phrase search.

No accounts, cloud tracking, or API keys required.

---

## 📁 Repository Structure

```text
.
├── app/                         # Native Android app (Kotlin, Jetpack Compose, Room, Retrofit)
├── gradle/                      # Gradle version catalog & wrapper config
├── web/                         # Web app (React 18, Vite 6, Tailwind CSS, Web Audio API)
│   ├── src/components/           # UI components and visualizers
│   └── src/services/              # API, audio engine, colors and storage
├── .github/
│   └── workflows/
│       └── deploy-web.yml        # Automatic GitHub Pages deployment
├── README.md
└── .gitignore
```

---

## 🚀 Run Locally in VS Code

### 1. Web Application

**Requirements:** Node.js 18+

Open a terminal in the project root and execute:

```bash
cd web
npm install
npm run dev
```

Open the local URL printed by Vite (typically `http://localhost:5173`).

**Production build:**

```bash
npm run build
npm run preview
```

### 2. Android Application

**Requirements:** Android Studio, JDK 17+, and Android SDK.

Build the debug APK using:

```bash
./gradlew assembleDebug
```

Alternatively, open the project root folder in Android Studio and run the application on an emulator or physical Android device.

---

## 🛠️ Built With

### Web
- React 18
- TypeScript
- Vite 6
- Tailwind CSS
- Lucide Icons
- Web Audio API

### Android
- Kotlin
- Jetpack Compose
- Material 3
- Room
- Retrofit
- Moshi
- Coil
- Coroutines & Flow

### Open APIs
- Audius v1
- Internet Archive
- iTunes Search API
- LRCLIB

---

## 🔒 Privacy

Meluna Music is designed with privacy in mind:
- No account registration required.
- Local playlists, favorites, and history are stored locally.
- No cloud tracking.
- No API keys required.

---

## 👩‍💻 Project

**Meluna Music** is a cross-platform music player project combining modern Android development, React web development, audio processing, music APIs, and interactive UI design.

**Repository:** https://github.com/doua98/Meluna-Music

**Live Demo:** https://doua98.github.io/Meluna-Music/