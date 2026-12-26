package com.example.data.model

import androidx.compose.runtime.Immutable

@Immutable
data class Track(
    val id: String,
    val title: String,
    val artist: String,
    val album: String,
    val artworkUrl: String?,
    val audioUri: String,
    val durationMs: Long,
    val genre: String = "Music",
    val isLocal: Boolean = false,
    val playCount: Long = 0L,
    val mood: String? = null,
    val isPreviewOnly: Boolean = false,
    val isSoundtrack: Boolean = false,
    val matchedLyricSnippet: String? = null,
)

@Immutable
data class LyricLine(
    val timeMs: Long,
    val text: String,
)

@Immutable
data class LyricsData(
    val trackId: String,
    val lines: List<LyricLine>,
    val isSynced: Boolean,
    val plainText: String? = null,
)

@Immutable
data class LyricMoment(
    val id: Long,
    val trackId: String,
    val trackTitle: String,
    val artist: String,
    val album: String,
    val artworkUrl: String?,
    val audioUri: String,
    val durationMs: Long,
    val isLocal: Boolean,
    val genre: String,
    val lyricText: String,
    val timestampMs: Long,
    val savedAt: Long,
) {
    fun toTrack(): Track = Track(
        id = trackId,
        title = trackTitle,
        artist = artist,
        album = album,
        artworkUrl = artworkUrl,
        audioUri = audioUri,
        durationMs = durationMs,
        genre = genre,
        isLocal = isLocal,
    )
}

@Immutable
data class Playlist(
    val id: Long,
    val name: String,
    val description: String,
    val createdAt: Long,
    val tracks: List<Track> = emptyList(),
)

@Immutable
data class MoodMix(
    val id: String,
    val label: String,
    val subtitle: String,
    val query: String,
    val audiusGenre: String?,
    val accentHex: Long,
    val secondaryHex: Long,
)

@Immutable
data class TasteProfile(
    val totalPlays: Int = 0,
    val listeningMinutes: Int = 0,
    val topGenres: List<Pair<String, Int>> = emptyList(),
    val topArtist: String? = null,
    val uniqueArtists: Int = 0,
)

@Immutable
data class VibePreset(
    val id: String,
    val label: String,
    val subtitle: String,
    val speed: Float,
    val pitch: Float,
)

@Immutable
data class EqPreset(
    val id: String,
    val label: String,
    val gains: List<Float>, // 5 normalized bands from -1f..1f
    val bassBoost: Float,   // 0f..1f
)

enum class RepeatMode {
    OFF,
    ALL,
    ONE,
}

enum class PlayerVisualMode {
    ARTWORK,
    LYRICS,
    ORBIT,
}

enum class OrbitStyle {
    RINGS,
    SPECTRUM,
}

enum class SearchFilter(val label: String) {
    ALL("All"),
    LYRICS("Lyrics"),
    SOUNDTRACKS("Soundtracks"),
    FULL_TRACKS("Full Tracks"),
}

enum class AppDestination {
    HOME,
    SEARCH,
    LIBRARY,
}

object SonicPresets {
    val vibes: List<VibePreset> = listOf(
        VibePreset("original", "Original", "Studio master", 1.0f, 1.0f),
        VibePreset("slowed", "Slowed + Deep", "Dreamy late-night haze", 0.84f, 0.86f),
        VibePreset("tape_chill", "Tape Chill", "Warm analog drift", 0.92f, 0.95f),
        VibePreset("airy_lift", "Airy Lift", "Bright crisp tempo", 1.08f, 1.06f),
        VibePreset("nightcore", "Nightcore", "High-energy shimmer", 1.22f, 1.16f),
    )

    val eqPresets: List<EqPreset> = listOf(
        EqPreset("flat", "Flat", listOf(0f, 0f, 0f, 0f, 0f), 0f),
        EqPreset("deep_bass", "Deep Bass", listOf(0.75f, 0.45f, 0f, 0.1f, 0.15f), 0.7f),
        EqPreset("late_night", "Late Night", listOf(0.35f, 0.15f, -0.2f, 0.15f, -0.1f), 0.35f),
        EqPreset("vocal_glow", "Vocal Glow", listOf(-0.15f, 0.05f, 0.5f, 0.45f, 0.2f), 0.15f),
        EqPreset("dream_hall", "Dream Hall", listOf(0.3f, -0.1f, 0.25f, 0.55f, 0.45f), 0.4f),
        EqPreset("bright", "Bright", listOf(0f, 0.05f, 0.2f, 0.55f, 0.75f), 0.1f),
    )

    val eqLabels: List<String> = listOf("60Hz", "230Hz", "910Hz", "3.6k", "14k")
}

object CuratedMoods {
    val all: List<MoodMix> = listOf(
        MoodMix(
            id = "trending",
            label = "Trending",
            subtitle = "Full-length songs rising right now",
            query = "electronic chill",
            audiusGenre = null,
            accentHex = 0xFFA78BFA,
            secondaryHex = 0xFF38BDF8,
        ),
        MoodMix(
            id = "ambient",
            label = "Ambient",
            subtitle = "Atmospheric horizons & nocturnal drift",
            query = "ambient dream",
            audiusGenre = "Ambient",
            accentHex = 0xFF5EEAD4,
            secondaryHex = 0xFF818CF8,
        ),
        MoodMix(
            id = "lofi",
            label = "Lo-Fi",
            subtitle = "Warm tape beats for calm focus",
            query = "lofi beats",
            audiusGenre = "Lo-Fi",
            accentHex = 0xFF93C5FD,
            secondaryHex = 0xFFA7F3D0,
        ),
        MoodMix(
            id = "electronic",
            label = "Electronic",
            subtitle = "Full-spectrum synths & deep pulse",
            query = "melodic house",
            audiusGenre = "Electronic",
            accentHex = 0xFFF472B6,
            secondaryHex = 0xFF38BDF8,
        ),
        MoodMix(
            id = "hiphop",
            label = "Hip-Hop",
            subtitle = "Late-night grooves & heavy low-end",
            query = "chill hip hop",
            audiusGenre = "Hip-Hop/Rap",
            accentHex = 0xFFFBBF24,
            secondaryHex = 0xFFFB7185,
        ),
        MoodMix(
            id = "jazz",
            label = "Jazz",
            subtitle = "Velvet keys & brushed drums",
            query = "nu jazz instrumental",
            audiusGenre = "Jazz",
            accentHex = 0xFF60A5FA,
            secondaryHex = 0xFFC084FC,
        ),
    )

    val quickSearches: List<String> = listOf(
        "Interstellar Hans Zimmer",
        "Skyfall Adele",
        "Hello from the other side",
        "Dune soundtrack",
        "Bohemian Rhapsody",
        "Studio Ghibli piano",
        "Cornfield Chase",
        "Lofi beats",
    )
}
