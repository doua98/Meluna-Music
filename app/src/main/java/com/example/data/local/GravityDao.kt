package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface GravityDao {

    // Tracks
    @Query("SELECT * FROM tracks WHERE id = :id LIMIT 1")
    suspend fun getTrackById(id: String): TrackEntity?

    @Query("SELECT * FROM tracks WHERE isFavorite = 1 ORDER BY addedAt DESC")
    fun observeFavoriteTracks(): Flow<List<TrackEntity>>

    @Query("SELECT id FROM tracks WHERE isFavorite = 1")
    fun observeFavoriteIds(): Flow<List<String>>

    @Query("SELECT * FROM tracks WHERE isLocal = 1 ORDER BY addedAt DESC")
    fun observeLocalTracks(): Flow<List<TrackEntity>>

    @Query("SELECT * FROM tracks WHERE isLocal = 0 ORDER BY addedAt DESC LIMIT 30")
    fun observeCachedRemoteTracks(): Flow<List<TrackEntity>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertTrackIfAbsent(track: TrackEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTrack(track: TrackEntity)

    @Query("UPDATE tracks SET isFavorite = :favorite WHERE id = :trackId")
    suspend fun setFavorite(trackId: String, favorite: Boolean)

    @Query("DELETE FROM tracks WHERE id = :trackId AND isLocal = 1")
    suspend fun deleteLocalTrack(trackId: String)

    // Playlists
    @Query("SELECT * FROM playlists ORDER BY createdAt DESC")
    fun observePlaylists(): Flow<List<PlaylistEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlaylist(playlist: PlaylistEntity): Long

    @Query("DELETE FROM playlists WHERE id = :playlistId")
    suspend fun deletePlaylist(playlistId: Long)

    @Query("DELETE FROM playlist_tracks WHERE playlistId = :playlistId")
    suspend fun clearPlaylistTracks(playlistId: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun addTrackToPlaylist(ref: PlaylistTrackEntity)

    @Query("DELETE FROM playlist_tracks WHERE playlistId = :playlistId AND trackId = :trackId")
    suspend fun removeTrackFromPlaylist(playlistId: Long, trackId: String)

    @Query("SELECT * FROM playlist_tracks ORDER BY addedAt DESC")
    fun observeAllPlaylistRefs(): Flow<List<PlaylistTrackEntity>>

    @Query("SELECT * FROM tracks")
    fun observeAllTracks(): Flow<List<TrackEntity>>

    // Play history & On-device Taste Profile
    @Insert
    suspend fun recordPlay(entry: PlayHistoryEntity)

    @Query("SELECT * FROM play_history ORDER BY playedAt DESC LIMIT 200")
    fun observePlayHistory(): Flow<List<PlayHistoryEntity>>

    @Query(
        """
        SELECT t.* FROM tracks t
        INNER JOIN (
            SELECT trackId, MAX(playedAt) AS lastPlayed
            FROM play_history
            GROUP BY trackId
            ORDER BY lastPlayed DESC
            LIMIT 16
        ) recent ON t.id = recent.trackId
        ORDER BY recent.lastPlayed DESC
        """
    )
    fun observeRecentlyPlayedTracks(): Flow<List<TrackEntity>>

    // Cached Lyrics
    @Query("SELECT * FROM cached_lyrics WHERE trackId = :trackId LIMIT 1")
    suspend fun getCachedLyrics(trackId: String): CachedLyricsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveCachedLyrics(entity: CachedLyricsEntity)

    // Lyric Moments
    @Query("SELECT * FROM lyric_moments ORDER BY savedAt DESC")
    fun observeLyricMoments(): Flow<List<LyricMomentEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLyricMoment(moment: LyricMomentEntity): Long

    @Query("DELETE FROM lyric_moments WHERE id = :momentId")
    suspend fun deleteLyricMoment(momentId: Long)
}
