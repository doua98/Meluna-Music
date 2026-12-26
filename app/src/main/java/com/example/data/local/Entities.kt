package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.data.model.LyricMoment
import com.example.data.model.Track

@Entity(tableName = "tracks")
data class TrackEntity(
    @PrimaryKey val id: String,
    val title: String,
    val artist: String,
    val album: String,
    val artworkUrl: String?,
    val audioUri: String,
    val durationMs: Long,
    val genre: String,
    val isLocal: Boolean,
    val isFavorite: Boolean = false,
    val addedAt: Long = System.currentTimeMillis(),
) {
    fun toDomain(): Track = Track(
        id = id,
        title = title,
        artist = artist,
        album = album,
        artworkUrl = artworkUrl,
        audioUri = audioUri,
        durationMs = durationMs,
        genre = genre,
        isLocal = isLocal,
    )

    companion object {
        fun fromDomain(track: Track, isFavorite: Boolean = false): TrackEntity = TrackEntity(
            id = track.id,
            title = track.title,
            artist = track.artist,
            album = track.album,
            artworkUrl = track.artworkUrl,
            audioUri = track.audioUri,
            durationMs = track.durationMs,
            genre = track.genre,
            isLocal = track.isLocal,
            isFavorite = isFavorite,
        )
    }
}

@Entity(tableName = "playlists")
data class PlaylistEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val description: String = "",
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "playlist_tracks",
    primaryKeys = ["playlistId", "trackId"],
)
data class PlaylistTrackEntity(
    val playlistId: Long,
    val trackId: String,
    val addedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "play_history")
data class PlayHistoryEntity(
    @PrimaryKey(autoGenerate = true) val entryId: Long = 0,
    val trackId: String,
    val title: String,
    val artist: String,
    val genre: String,
    val durationMs: Long,
    val playedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "cached_lyrics")
data class CachedLyricsEntity(
    @PrimaryKey val trackId: String,
    val syncedLyrics: String?,
    val plainLyrics: String?,
    val cachedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "lyric_moments")
data class LyricMomentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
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
    val savedAt: Long = System.currentTimeMillis(),
) {
    fun toDomain(): LyricMoment = LyricMoment(
        id = id,
        trackId = trackId,
        trackTitle = trackTitle,
        artist = artist,
        album = album,
        artworkUrl = artworkUrl,
        audioUri = audioUri,
        durationMs = durationMs,
        isLocal = isLocal,
        genre = genre,
        lyricText = lyricText,
        timestampMs = timestampMs,
        savedAt = savedAt,
    )
}
