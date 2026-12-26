package com.example.data.repository

import android.content.Context
import android.content.Intent
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import com.example.data.local.CachedLyricsEntity
import com.example.data.local.GravityDao
import com.example.data.local.LyricMomentEntity
import com.example.data.local.PlayHistoryEntity
import com.example.data.local.PlaylistEntity
import com.example.data.local.PlaylistTrackEntity
import com.example.data.local.TrackEntity
import com.example.data.model.LyricLine
import com.example.data.model.LyricMoment
import com.example.data.model.LyricsData
import com.example.data.model.MoodMix
import com.example.data.model.Playlist
import com.example.data.model.SearchFilter
import com.example.data.model.TasteProfile
import com.example.data.model.Track
import com.example.data.remote.AudiusApi
import com.example.data.remote.AudiusTrackDto
import com.example.data.remote.InternetArchiveClient
import com.example.data.remote.ItunesApi
import com.example.data.remote.ItunesTrackDto
import com.example.data.remote.LrcParser
import com.example.data.remote.LrclibApi
import com.example.data.remote.LrclibResponseDto
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.util.UUID

class MusicRepository(
    private val context: Context,
    private val dao: GravityDao,
    private val audiusApi: AudiusApi,
    private val itunesApi: ItunesApi,
    private val lrclibApi: LrclibApi,
    private val archiveClient: InternetArchiveClient,
) {
    val favoriteTracks: Flow<List<Track>> = dao.observeFavoriteTracks()
        .map { list -> list.map { it.toDomain() } }

    val favoriteIds: Flow<Set<String>> = dao.observeFavoriteIds()
        .map { it.toSet() }

    val localTracks: Flow<List<Track>> = dao.observeLocalTracks()
        .map { list -> list.map { it.toDomain() } }

    val recentlyPlayed: Flow<List<Track>> = dao.observeRecentlyPlayedTracks()
        .map { list -> list.map { it.toDomain() } }

    val cachedDiscoveryTracks: Flow<List<Track>> = dao.observeCachedRemoteTracks()
        .map { list -> list.map { it.toDomain() } }

    val lyricMoments: Flow<List<LyricMoment>> = dao.observeLyricMoments()
        .map { list -> list.map { it.toDomain() } }

    val playlists: Flow<List<Playlist>> = combine(
        dao.observePlaylists(),
        dao.observeAllPlaylistRefs(),
        dao.observeAllTracks(),
    ) { playlistEntities, refs, allTracks ->
        val trackMap = allTracks.associate { it.id to it.toDomain() }
        val refsByPlaylist = refs.groupBy { it.playlistId }
        playlistEntities.map { entity ->
            val tracks = refsByPlaylist[entity.id].orEmpty()
                .mapNotNull { trackMap[it.trackId] }
            Playlist(
                id = entity.id,
                name = entity.name,
                description = entity.description,
                createdAt = entity.createdAt,
                tracks = tracks,
            )
        }
    }

    val tasteProfile: Flow<TasteProfile> = dao.observePlayHistory().map { history ->
        if (history.isEmpty()) {
            TasteProfile()
        } else {
            val totalMs = history.sumOf { it.durationMs.coerceAtLeast(30_000L) }
            val topGenres = history
                .groupingBy { it.genre.ifBlank { "Music" } }
                .eachCount()
                .entries
                .sortedByDescending { it.value }
                .take(4)
                .map { it.key to it.value }
            val artistCounts = history
                .groupingBy { it.artist }
                .eachCount()
            val topArtist = artistCounts.maxByOrNull { it.value }?.key
            TasteProfile(
                totalPlays = history.size,
                listeningMinutes = (totalMs / 60_000L).toInt().coerceAtLeast(1),
                topGenres = topGenres,
                topArtist = topArtist,
                uniqueArtists = artistCounts.size,
            )
        }
    }

    /**
     * Fetches real FULL-LENGTH songs from Audius trending catalog by mood/genre.
     */
    suspend fun loadMoodTracks(mood: MoodMix): Result<List<Track>> = withContext(Dispatchers.IO) {
        try {
            val trending = audiusApi.getTrendingTracks(
                genre = mood.audiusGenre,
                time = "week",
                limit = 25,
            )
            var tracks = trending.data.mapNotNull { it.toDomainTrack() }
            if (tracks.size < 4) {
                val searchFallback = audiusApi.searchTracks(query = mood.query, limit = 25)
                tracks = (tracks + searchFallback.data.mapNotNull { it.toDomainTrack() })
                    .distinctBy { it.id }
            }
            cacheRemoteTracks(tracks)
            Result.success(tracks)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Unified parallel search combining:
     * 1) LRCLIB (finds exact songs from lyric snippets, movie names, artists, albums)
     * 2) Audius (full-length royalty-open streams)
     * 3) iTunes Catalog (virtually every movie soundtrack, score & mainstream artist worldwide)
     *
     * Prefers full-length Audius streams when a match exists on both platforms, and
     * clearly labels iTunes preview-only tracks plus highlights matched lyric lines.
     */
    suspend fun searchUnified(
        query: String,
        filter: SearchFilter = SearchFilter.ALL,
        hidePreviews: Boolean = false,
    ): Result<List<Track>> = withContext(Dispatchers.IO) {
        val clean = query.trim()
        if (clean.isEmpty()) return@withContext Result.success(emptyList())

        val queryTokens = clean.lowercase()
            .split(Regex("""\s+"""))
            .filter { it.length >= 2 }

        val effectiveItunesQuery = when (filter) {
            SearchFilter.SOUNDTRACKS -> {
                if (clean.contains("soundtrack", true) || clean.contains("ost", true) || clean.contains("score", true)) {
                    clean
                } else {
                    "$clean soundtrack"
                }
            }
            else -> clean
        }

        try {
            coroutineScope {
                val audiusDeferred = async {
                    if (filter == SearchFilter.SOUNDTRACKS) {
                        runCatching { audiusApi.searchTracks(query = "$clean soundtrack", limit = 15) }
                            .getOrNull()?.data.orEmpty()
                            .ifEmpty {
                                runCatching { audiusApi.searchTracks(query = clean, limit = 15) }
                                    .getOrNull()?.data.orEmpty()
                            }
                    } else {
                        runCatching { audiusApi.searchTracks(query = clean, limit = 20) }
                            .getOrNull()?.data.orEmpty()
                    }
                }

                val itunesDeferred = async {
                    if (filter == SearchFilter.FULL_TRACKS || hidePreviews) {
                        emptyList()
                    } else {
                        runCatching { itunesApi.searchTracks(term = effectiveItunesQuery, limit = 24) }
                            .getOrNull()?.results.orEmpty()
                    }
                }

                val archiveDeferred = async {
                    val archiveQuery = if (filter == SearchFilter.SOUNDTRACKS) "$clean soundtrack OR score" else clean
                    runCatching { archiveClient.searchFullTracks(archiveQuery, limit = 5) }
                        .getOrDefault(emptyList())
                }

                val lyricsDeferred = async {
                    if (filter == SearchFilter.FULL_TRACKS && hidePreviews) {
                        emptyList()
                    } else {
                        runCatching { lrclibApi.searchByQuery(query = clean) }
                            .getOrNull().orEmpty()
                    }
                }

                val audiusRaw = audiusDeferred.await()
                val itunesRaw = itunesDeferred.await()
                val archiveTracks = archiveDeferred.await()
                val lyricsRaw = lyricsDeferred.await()

                val audiusTracks = audiusRaw.mapNotNull { it.toDomainTrack() }
                val itunesTracks = itunesRaw.mapNotNull { it.toDomainTrack() }

                // Extract unique lyric matches with best snippet
                val lyricHits = lyricsRaw
                    .filter { !it.trackName.isNullOrBlank() && !it.artistName.isNullOrBlank() }
                    .distinctBy { normalizeKey(it.trackName.orEmpty(), it.artistName.orEmpty()) }
                    .take(10)

                // Cache LRCLIB lyrics immediately so tapping Lyrics is instant
                val snippetByKey = mutableMapOf<String, String>()
                lyricHits.forEach { hit ->
                    val snippet = findBestLyricSnippet(hit, queryTokens)
                    val key = normalizeKey(hit.trackName.orEmpty(), hit.artistName.orEmpty())
                    if (snippet != null) {
                        snippetByKey[key] = snippet
                    }
                }

                // Resolve top lyric hits against Audius (for full tracks) and iTunes (for major-label/OST)
                val resolvedFromLyrics: List<Track> = lyricHits
                    .take(if (filter == SearchFilter.LYRICS) 6 else 4)
                    .map { hit ->
                        async {
                            val title = hit.trackName.orEmpty()
                            val artist = hit.artistName.orEmpty()
                            val key = normalizeKey(title, artist)
                            val snippet = snippetByKey[key]
                            val matchQuery = "$title $artist"

                            // Skip extra calls if already in direct results
                            val directAudius = audiusTracks.firstOrNull { isSameSong(it.title, it.artist, title, artist) }
                            if (directAudius != null) {
                                saveCachedLyricsFromDto(directAudius.id, hit)
                                return@async directAudius.copy(matchedLyricSnippet = snippet)
                            }
                            val directItunes = itunesTracks.firstOrNull { isSameSong(it.title, it.artist, title, artist) }
                            if (directItunes != null) {
                                saveCachedLyricsFromDto(directItunes.id, hit)
                                return@async directItunes.copy(matchedLyricSnippet = snippet)
                            }

                            // Otherwise look up playable stream on Audius first, then iTunes
                            val audiusMatch = runCatching {
                                audiusApi.searchTracks(query = matchQuery, limit = 3).data
                                    .mapNotNull { it.toDomainTrack() }
                                    .firstOrNull { isSameSong(it.title, it.artist, title, artist) }
                            }.getOrNull()

                            if (audiusMatch != null) {
                                saveCachedLyricsFromDto(audiusMatch.id, hit)
                                return@async audiusMatch.copy(matchedLyricSnippet = snippet)
                            }

                            val itunesMatch = runCatching {
                                itunesApi.searchTracks(term = matchQuery, limit = 5).results
                                    .mapNotNull { it.toDomainTrack() }
                                    .firstOrNull { isSameSong(it.title, it.artist, title, artist) }
                                    ?: itunesApi.searchTracks(term = matchQuery, limit = 3).results
                                        .mapNotNull { it.toDomainTrack() }
                                        .firstOrNull()
                            }.getOrNull()

                            if (itunesMatch != null) {
                                saveCachedLyricsFromDto(itunesMatch.id, hit)
                                return@async itunesMatch.copy(matchedLyricSnippet = snippet)
                            }
                            null
                        }
                    }
                    .awaitAll()
                    .filterNotNull()

                // Merge & deduplicate — prefer Full Track (Audius) over Preview (iTunes)
                // while keeping matched lyric snippets & soundtrack flags!
                val combined = mutableMapOf<String, Track>()
                fun register(track: Track) {
                    val key = normalizeKey(track.title, track.artist)
                    val existing = combined[key]
                    if (existing == null) {
                        combined[key] = track
                    } else {
                        val preferNewFull = existing.isPreviewOnly && !track.isPreviewOnly
                        val winner = if (preferNewFull) track else existing
                        val loser = if (preferNewFull) existing else track
                        combined[key] = winner.copy(
                            matchedLyricSnippet = winner.matchedLyricSnippet ?: loser.matchedLyricSnippet,
                            artworkUrl = winner.artworkUrl ?: loser.artworkUrl,
                            isSoundtrack = winner.isSoundtrack || loser.isSoundtrack,
                        )
                    }
                }

                // Register lyric-resolved hits first so their snippets stay prominent
                resolvedFromLyrics.forEach(::register)
                audiusTracks.forEach { track ->
                    val key = normalizeKey(track.title, track.artist)
                    register(track.copy(matchedLyricSnippet = snippetByKey[key]))
                }
                archiveTracks.forEach(::register)
                itunesTracks.forEach { track ->
                    val key = normalizeKey(track.title, track.artist)
                    register(track.copy(matchedLyricSnippet = snippetByKey[key]))
                }

                val filtered = combined.values.filter { track ->
                    if (hidePreviews && track.isPreviewOnly) return@filter false
                    when (filter) {
                        SearchFilter.ALL -> true
                        SearchFilter.LYRICS -> track.matchedLyricSnippet != null ||
                            queryTokens.any { token ->
                                track.title.contains(token, true) || track.artist.contains(token, true)
                            }
                        SearchFilter.SOUNDTRACKS -> track.isSoundtrack ||
                            track.genre.contains("soundtrack", true) ||
                            track.album.contains("soundtrack", true) ||
                            track.album.contains("motion picture", true) ||
                            track.album.contains("original", true) ||
                            track.album.contains("score", true) ||
                            track.title.contains("theme", true)
                        SearchFilter.FULL_TRACKS -> !track.isPreviewOnly
                    }
                }

                val ranked = filtered.sortedByDescending { scoreTrack(it, queryTokens, filter) }
                cacheRemoteTracks(ranked)
                Result.success(ranked)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun scoreTrack(
        track: Track,
        tokens: List<String>,
        filter: SearchFilter,
    ): Int {
        var score = 0
        val titleL = track.title.lowercase()
        val artistL = track.artist.lowercase()
        val albumL = track.album.lowercase()
        val joined = tokens.joinToString(" ")

        if (titleL == joined) score += 120
        else if (titleL.contains(joined)) score += 65
        if (artistL.contains(joined)) score += 45
        if (albumL.contains(joined)) score += 35

        tokens.forEach { t ->
            if (titleL.contains(t)) score += 18
            if (artistL.contains(t)) score += 14
            if (albumL.contains(t)) score += 12
        }

        if (track.matchedLyricSnippet != null) {
            score += if (filter == SearchFilter.LYRICS) 95 else 55
        }
        if (track.isSoundtrack && filter == SearchFilter.SOUNDTRACKS) {
            score += 60
        }
        if (!track.isPreviewOnly) {
            score += 24 // Boost full-length tracks when matching equally
        }
        return score
    }

    private fun findBestLyricSnippet(hit: LrclibResponseDto, tokens: List<String>): String? {
        if (tokens.isEmpty()) return null
        val sourceText = hit.syncedLyrics
            ?.let { raw -> LrcParser.parseSynced(raw).map { it.text } }
            ?: hit.plainLyrics?.lines()?.map { it.trim() }
            ?: return null

        var bestLine: String? = null
        var bestHits = 0
        sourceText.forEach { line ->
            if (line.length < 4) return@forEach
            val lower = line.lowercase()
            val hits = tokens.count { lower.contains(it) }
            if (hits > bestHits) {
                bestHits = hits
                bestLine = line
            }
        }
        return if (bestHits >= 1) bestLine else null
    }

    private suspend fun saveCachedLyricsFromDto(trackId: String, dto: LrclibResponseDto) {
        if (!dto.syncedLyrics.isNullOrBlank() || !dto.plainLyrics.isNullOrBlank()) {
            runCatching {
                dao.saveCachedLyrics(
                    CachedLyricsEntity(
                        trackId = trackId,
                        syncedLyrics = dto.syncedLyrics,
                        plainLyrics = dto.plainLyrics,
                    )
                )
            }
        }
    }

    private fun normalizeKey(title: String, artist: String): String {
        val cleanTitle = title.lowercase()
            .replace(Regex("""\([^)]*\)|\[[^\]]*]"""), "")
            .replace(Regex("""[^a-z0-9]"""), "")
        val cleanArtist = artist.lowercase()
            .split(",", "&", "feat", "ft.")
            .firstOrNull()
            .orEmpty()
            .replace(Regex("""[^a-z0-9]"""), "")
        return "${cleanTitle}_$cleanArtist"
    }

    private fun isSameSong(titleA: String, artistA: String, titleB: String, artistB: String): Boolean {
        val keyA = normalizeKey(titleA, artistA)
        val keyB = normalizeKey(titleB, artistB)
        if (keyA == keyB && keyA.length > 3) return true
        val tA = titleA.lowercase().replace(Regex("""[^a-z0-9]"""), "")
        val tB = titleB.lowercase().replace(Regex("""[^a-z0-9]"""), "")
        val aA = artistA.lowercase().replace(Regex("""[^a-z0-9]"""), "")
        val aB = artistB.lowercase().replace(Regex("""[^a-z0-9]"""), "")
        return (tA == tB && (aA.contains(aB) || aB.contains(aA))) && tA.length >= 3
    }

    private fun AudiusTrackDto.toDomainTrack(): Track? {
        val trackId = id?.takeIf { it.isNotBlank() } ?: return null
        val trackTitle = title?.takeIf { it.isNotBlank() } ?: return null
        if (isStreamGated == true || isAvailable == false) return null
        val durationSec = duration ?: 0
        if (durationSec < 15) return null
        val artUrl = artwork?.large ?: artwork?.medium ?: artwork?.small
        val genreStr = genre?.ifBlank { "Music" } ?: "Music"
        val isOst = genreStr.contains("soundtrack", true) ||
            trackTitle.contains("soundtrack", true) ||
            trackTitle.contains("theme", true) ||
            trackTitle.contains("ost", true)
        return Track(
            id = "audius_$trackId",
            title = trackTitle,
            artist = user?.name?.takeIf { it.isNotBlank() } ?: user?.handle ?: "Audius Artist",
            album = mood?.takeIf { it.isNotBlank() } ?: genreStr,
            artworkUrl = artUrl,
            audioUri = AudiusApi.streamUrlFor(trackId),
            durationMs = durationSec * 1_000L,
            genre = genreStr,
            isLocal = false,
            playCount = playCount ?: 0L,
            mood = mood,
            isPreviewOnly = false,
            isSoundtrack = isOst,
        )
    }

    private fun ItunesTrackDto.toDomainTrack(): Track? {
        val id = trackId?.toString() ?: return null
        val title = trackName?.takeIf { it.isNotBlank() } ?: return null
        val preview = previewUrl?.takeIf { it.isNotBlank() } ?: return null
        val artHighRes = artworkUrl100
            ?.replace("100x100bb", "600x600bb")
            ?.replace("100x100", "600x600")
        val albumStr = collectionName?.ifBlank { "Single" } ?: "Single"
        val genreStr = primaryGenreName?.ifBlank { "Music" } ?: "Music"
        val isOst = genreStr.contains("soundtrack", true) ||
            albumStr.contains("soundtrack", true) ||
            albumStr.contains("motion picture", true) ||
            albumStr.contains("original", true) ||
            albumStr.contains("score", true) ||
            albumStr.contains("ost", true)
        return Track(
            id = "itunes_$id",
            title = title,
            artist = artistName?.ifBlank { "Unknown Artist" } ?: "Unknown Artist",
            album = albumStr,
            artworkUrl = artHighRes,
            audioUri = preview,
            durationMs = trackTimeMillis ?: 30_000L,
            genre = genreStr,
            isLocal = false,
            isPreviewOnly = true,
            isSoundtrack = isOst,
        )
    }

    private suspend fun cacheRemoteTracks(tracks: List<Track>) {
        tracks.take(15).forEach { track ->
            dao.insertTrackIfAbsent(TrackEntity.fromDomain(track, isFavorite = false))
        }
    }

    suspend fun fetchLyrics(track: Track): LyricsData = withContext(Dispatchers.IO) {
        val cached = dao.getCachedLyrics(track.id)
        if (cached != null) {
            val synced = cached.syncedLyrics?.let { LrcParser.parseSynced(it) }.orEmpty()
            if (synced.isNotEmpty()) {
                return@withContext LyricsData(
                    trackId = track.id,
                    lines = synced,
                    isSynced = true,
                    plainText = cached.plainLyrics,
                )
            }
            val plain = cached.plainLyrics?.let { LrcParser.parsePlain(it) }.orEmpty()
            if (plain.isNotEmpty()) {
                return@withContext LyricsData(
                    trackId = track.id,
                    lines = plain,
                    isSynced = false,
                    plainText = cached.plainLyrics,
                )
            }
        }

        try {
            val cleanTitle = track.title
                .replace(Regex("""\s*\([^)]*(feat\.|ft\.|Remix|Deluxe|Remaster)[^)]*\)""", RegexOption.IGNORE_CASE), "")
                .trim()
            val results = lrclibApi.searchLyrics(
                trackName = cleanTitle.ifBlank { track.title },
                artistName = track.artist.split(",", "&").firstOrNull()?.trim().orEmpty(),
            )
            val bestSynced = results.firstOrNull { !it.syncedLyrics.isNullOrBlank() }
            val bestPlain = results.firstOrNull { !it.plainLyrics.isNullOrBlank() }

            if (bestSynced != null) {
                saveCachedLyricsFromDto(track.id, bestSynced)
                val parsed = LrcParser.parseSynced(bestSynced.syncedLyrics.orEmpty())
                if (parsed.isNotEmpty()) {
                    return@withContext LyricsData(
                        trackId = track.id,
                        lines = parsed,
                        isSynced = true,
                        plainText = bestSynced.plainLyrics,
                    )
                }
            }

            if (bestPlain != null) {
                saveCachedLyricsFromDto(track.id, bestPlain)
                val parsed = LrcParser.parsePlain(bestPlain.plainLyrics.orEmpty())
                if (parsed.isNotEmpty()) {
                    return@withContext LyricsData(
                        trackId = track.id,
                        lines = parsed,
                        isSynced = false,
                        plainText = bestPlain.plainLyrics,
                    )
                }
            }

            if (results.any { it.instrumental == true }) {
                return@withContext LyricsData(
                    trackId = track.id,
                    lines = listOf(LyricLine(0L, "Instrumental track · Try blending Rain or Vinyl in Sonic Lab")),
                    isSynced = false,
                )
            }
        } catch (_: Exception) {
            // Network unavailable or LRCLIB timeout
        }

        LyricsData(trackId = track.id, lines = emptyList(), isSynced = false)
    }

    suspend fun saveLyricMoment(track: Track, lyricText: String, timestampMs: Long) =
        withContext(Dispatchers.IO) {
            dao.insertLyricMoment(
                LyricMomentEntity(
                    trackId = track.id,
                    trackTitle = track.title,
                    artist = track.artist,
                    album = track.album,
                    artworkUrl = track.artworkUrl,
                    audioUri = track.audioUri,
                    durationMs = track.durationMs,
                    isLocal = track.isLocal,
                    genre = track.genre,
                    lyricText = lyricText.trim(),
                    timestampMs = timestampMs.coerceAtLeast(0L),
                )
            )
        }

    suspend fun deleteLyricMoment(momentId: Long) = withContext(Dispatchers.IO) {
        dao.deleteLyricMoment(momentId)
    }

    suspend fun toggleFavorite(track: Track) = withContext(Dispatchers.IO) {
        val existing = dao.getTrackById(track.id)
        if (existing == null) {
            dao.upsertTrack(TrackEntity.fromDomain(track, isFavorite = true))
        } else {
            dao.setFavorite(track.id, !existing.isFavorite)
        }
    }

    suspend fun recordPlay(track: Track) = withContext(Dispatchers.IO) {
        dao.insertTrackIfAbsent(TrackEntity.fromDomain(track))
        dao.recordPlay(
            PlayHistoryEntity(
                trackId = track.id,
                title = track.title,
                artist = track.artist,
                genre = track.genre,
                durationMs = track.durationMs,
            )
        )
    }

    suspend fun createPlaylist(name: String, description: String): Long = withContext(Dispatchers.IO) {
        dao.insertPlaylist(
            PlaylistEntity(
                name = name.trim(),
                description = description.trim(),
            )
        )
    }

    suspend fun deletePlaylist(playlistId: Long) = withContext(Dispatchers.IO) {
        dao.clearPlaylistTracks(playlistId)
        dao.deletePlaylist(playlistId)
    }

    suspend fun addTrackToPlaylist(playlistId: Long, track: Track) = withContext(Dispatchers.IO) {
        dao.insertTrackIfAbsent(TrackEntity.fromDomain(track))
        dao.addTrackToPlaylist(PlaylistTrackEntity(playlistId = playlistId, trackId = track.id))
    }

    suspend fun removeTrackFromPlaylist(playlistId: Long, trackId: String) = withContext(Dispatchers.IO) {
        dao.removeTrackFromPlaylist(playlistId, trackId)
    }

    suspend fun importLocalAudioUris(uris: List<Uri>): Int = withContext(Dispatchers.IO) {
        var importedCount = 0
        val resolver = context.contentResolver
        uris.forEach { uri ->
            try {
                runCatching {
                    resolver.takePersistableUriPermission(
                        uri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION,
                    )
                }
                val retriever = MediaMetadataRetriever()
                try {
                    retriever.setDataSource(context, uri)
                    val fallbackName = queryDisplayName(uri) ?: "Audio Track"
                    val title = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)
                        ?.takeIf { it.isNotBlank() }
                        ?: fallbackName.substringBeforeLast(".")
                    val artist = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)
                        ?.takeIf { it.isNotBlank() }
                        ?: "Local Artist"
                    val album = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM)
                        ?.takeIf { it.isNotBlank() }
                        ?: "Device Library"
                    val genre = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_GENRE)
                        ?.takeIf { it.isNotBlank() }
                        ?: "Local"
                    val durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                        ?.toLongOrNull()
                        ?: 0L

                    val trackId = "local_${UUID.nameUUIDFromBytes(uri.toString().toByteArray())}"
                    val entity = TrackEntity(
                        id = trackId,
                        title = title,
                        artist = artist,
                        album = album,
                        artworkUrl = null,
                        audioUri = uri.toString(),
                        durationMs = durationMs,
                        genre = genre,
                        isLocal = true,
                        isFavorite = false,
                    )
                    dao.upsertTrack(entity)
                    importedCount++
                } finally {
                    runCatching { retriever.release() }
                }
            } catch (_: Exception) {
                // Skip unreadable URI cleanly
            }
        }
        importedCount
    }

    suspend fun removeLocalTrack(trackId: String) = withContext(Dispatchers.IO) {
        dao.deleteLocalTrack(trackId)
    }

    private fun queryDisplayName(uri: Uri): String? {
        return runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (idx >= 0) cursor.getString(idx) else null
                    } else null
                }
        }.getOrNull()
    }
}
