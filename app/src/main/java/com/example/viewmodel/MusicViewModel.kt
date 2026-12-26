package com.example.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.GravityDatabase
import com.example.data.model.AppDestination
import com.example.data.model.CuratedMoods
import com.example.data.model.EqPreset
import com.example.data.model.LyricMoment
import com.example.data.model.LyricsData
import com.example.data.model.MoodMix
import com.example.data.model.OrbitStyle
import com.example.data.model.PlayerVisualMode
import com.example.data.model.Playlist
import com.example.data.model.SearchFilter
import com.example.data.model.TasteProfile
import com.example.data.model.Track
import com.example.data.model.VibePreset
import com.example.data.remote.NetworkClient
import com.example.data.repository.MusicRepository
import com.example.player.GravityAudioPlayer
import com.example.player.PlaybackState
import com.example.player.SoundscapeEngine
import com.example.player.SoundscapeState
import com.example.ui.theme.AmbientPalette
import com.example.ui.util.AlbumColorExtractor
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class MainUiState(
    val destination: AppDestination = AppDestination.HOME,
    val selectedMood: MoodMix = CuratedMoods.all.first(),
    val discoveryTracks: List<Track> = emptyList(),
    val isDiscoveryLoading: Boolean = true,
    val discoveryError: String? = null,
    val searchQuery: String = "",
    val searchFilter: SearchFilter = SearchFilter.ALL,
    val hidePreviews: Boolean = false,
    val searchResults: List<Track> = emptyList(),
    val isSearching: Boolean = false,
    val searchError: String? = null,
    val hasSearched: Boolean = false,
    val isPlayerExpanded: Boolean = false,
    val showSonicLab: Boolean = false,
    val playerVisualMode: PlayerVisualMode = PlayerVisualMode.ARTWORK,
    val orbitStyle: OrbitStyle = OrbitStyle.RINGS,
    val currentLyrics: LyricsData? = null,
    val isLyricsLoading: Boolean = false,
    val ambientPalette: AmbientPalette = AmbientPalette(),
    val statusMessage: String? = null,
    val selectedPlaylistId: Long? = null,
)

class MusicViewModel(application: Application) : AndroidViewModel(application) {
    private val appContext = application.applicationContext
    private val database = GravityDatabase.getInstance(appContext)
    private val repository = MusicRepository(
        context = appContext,
        dao = database.gravityDao(),
        audiusApi = NetworkClient.audiusApi,
        itunesApi = NetworkClient.itunesApi,
        lrclibApi = NetworkClient.lrclibApi,
        archiveClient = NetworkClient.internetArchiveClient,
    )

    private val audioPlayer = GravityAudioPlayer(
        context = appContext,
        onTrackStarted = { track ->
            viewModelScope.launch {
                repository.recordPlay(track)
            }
            loadLyricsAndPalette(track)
        },
    )

    private val soundscapeEngine = SoundscapeEngine()

    val playbackState: StateFlow<PlaybackState> = audioPlayer.state
    val soundscapeState: StateFlow<SoundscapeState> = soundscapeEngine.state

    val favoriteTracks: StateFlow<List<Track>> = repository.favoriteTracks
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val favoriteIds: StateFlow<Set<String>> = repository.favoriteIds
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptySet())

    val localTracks: StateFlow<List<Track>> = repository.localTracks
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val recentlyPlayed: StateFlow<List<Track>> = repository.recentlyPlayed
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val cachedTracks: StateFlow<List<Track>> = repository.cachedDiscoveryTracks
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val playlists: StateFlow<List<Playlist>> = repository.playlists
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val lyricMoments: StateFlow<List<LyricMoment>> = repository.lyricMoments
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val tasteProfile: StateFlow<TasteProfile> = repository.tasteProfile
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TasteProfile())

    private val _uiState = MutableStateFlow(MainUiState())
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    private var searchJob: Job? = null
    private var lastLoadedTrackId: String? = null

    init {
        loadMoodMix(CuratedMoods.all.first())
    }

    fun selectDestination(destination: AppDestination) {
        _uiState.update { it.copy(destination = destination) }
    }

    fun selectMood(mood: MoodMix) {
        _uiState.update { it.copy(selectedMood = mood) }
        loadMoodMix(mood)
    }

    fun retryDiscovery() {
        loadMoodMix(_uiState.value.selectedMood)
    }

    private fun loadMoodMix(mood: MoodMix) {
        viewModelScope.launch {
            _uiState.update { it.copy(isDiscoveryLoading = true, discoveryError = null) }
            val result = repository.loadMoodTracks(mood)
            result.onSuccess { tracks ->
                _uiState.update {
                    it.copy(
                        discoveryTracks = tracks,
                        isDiscoveryLoading = false,
                        discoveryError = null,
                    )
                }
            }.onFailure {
                _uiState.update {
                    it.copy(
                        isDiscoveryLoading = false,
                        discoveryError = "Offline mode — showing saved tracks.",
                    )
                }
            }
        }
    }

    fun toggleHidePreviews() {
        val next = !_uiState.value.hidePreviews
        _uiState.update { it.copy(hidePreviews = next) }
        val q = _uiState.value.searchQuery
        if (q.isNotBlank()) {
            searchJob?.cancel()
            searchJob = viewModelScope.launch {
                executeSearch(q, _uiState.value.searchFilter, next)
            }
        }
        emitStatus(if (next) "Showing full-length tracks only" else "Showing all catalogs + previews")
    }

    fun findOpenFullVersions(title: String) {
        _uiState.update {
            it.copy(
                destination = AppDestination.SEARCH,
                isPlayerExpanded = false,
                searchQuery = title,
                searchFilter = SearchFilter.FULL_TRACKS,
                hidePreviews = true,
            )
        }
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            executeSearch(title, SearchFilter.FULL_TRACKS, hidePreviews = true)
        }
    }

    fun selectSearchFilter(filter: SearchFilter) {
        _uiState.update { it.copy(searchFilter = filter) }
        val q = _uiState.value.searchQuery
        if (q.isNotBlank()) {
            searchJob?.cancel()
            searchJob = viewModelScope.launch {
                executeSearch(q, filter, _uiState.value.hidePreviews)
            }
        }
    }

    fun onSearchQueryChange(query: String) {
        _uiState.update { it.copy(searchQuery = query, searchError = null) }
        searchJob?.cancel()
        if (query.trim().isEmpty()) {
            _uiState.update {
                it.copy(searchResults = emptyList(), isSearching = false, hasSearched = false)
            }
            return
        }
        searchJob = viewModelScope.launch {
            delay(380L)
            executeSearch(query, _uiState.value.searchFilter, _uiState.value.hidePreviews)
        }
    }

    fun submitSearch(query: String) {
        _uiState.update { it.copy(searchQuery = query, searchError = null) }
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            executeSearch(query, _uiState.value.searchFilter, _uiState.value.hidePreviews)
        }
    }

    private suspend fun executeSearch(query: String, filter: SearchFilter, hidePreviews: Boolean) {
        val clean = query.trim()
        if (clean.isEmpty()) return
        _uiState.update { it.copy(isSearching = true, searchError = null, hasSearched = true) }
        repository.searchUnified(clean, filter, hidePreviews)
            .onSuccess { tracks ->
                _uiState.update {
                    it.copy(searchResults = tracks, isSearching = false, searchError = null)
                }
            }
            .onFailure {
                _uiState.update {
                    it.copy(
                        isSearching = false,
                        searchError = "Could not reach music catalogs. Check connection.",
                    )
                }
            }
    }

    fun playTrack(track: Track, queue: List<Track>, shuffle: Boolean = false, startAtMs: Long? = null) {
        val actualQueue = if (queue.isNotEmpty()) queue else listOf(track)
        val index = actualQueue.indexOfFirst { it.id == track.id }.coerceAtLeast(0)
        audioPlayer.playQueue(actualQueue, startIndex = index, shuffle = shuffle, initialSeekMs = startAtMs)
        loadLyricsAndPalette(track)
    }

    fun playMoment(moment: LyricMoment) {
        val track = moment.toTrack()
        playTrack(track, listOf(track), startAtMs = moment.timestampMs)
        _uiState.update {
            it.copy(isPlayerExpanded = true, playerVisualMode = PlayerVisualMode.LYRICS)
        }
    }

    fun playQueueShuffled(tracks: List<Track>) {
        if (tracks.isEmpty()) return
        audioPlayer.playQueue(tracks, startIndex = 0, shuffle = true)
        audioPlayer.state.value.currentTrack?.let { loadLyricsAndPalette(it) }
    }

    fun playNextInQueue(track: Track) {
        audioPlayer.playNextInQueue(track)
        emitStatus("Queued \"${track.title}\" next")
    }

    fun removeFromQueue(index: Int) = audioPlayer.removeFromQueue(index)
    fun skipToQueueIndex(index: Int) = audioPlayer.skipToQueueIndex(index)
    fun togglePlayPause() = audioPlayer.togglePlayPause()
    fun skipToNext() = audioPlayer.skipToNext()
    fun skipToPrevious() = audioPlayer.skipToPrevious()
    fun seekTo(positionMs: Long) = audioPlayer.seekTo(positionMs)
    fun toggleShuffle() = audioPlayer.toggleShuffle()
    fun cycleRepeatMode() = audioPlayer.cycleRepeatMode()

    // --- Sonic Lab: Soundscapes ---
    fun setSonicLabVisible(visible: Boolean) {
        _uiState.update { it.copy(showSonicLab = visible) }
    }

    fun setRainLevel(level: Float) = soundscapeEngine.setRain(level)
    fun setVinylLevel(level: Float) = soundscapeEngine.setVinyl(level)
    fun setDroneLevel(level: Float) = soundscapeEngine.setDrone(level)
    fun setBreezeLevel(level: Float) = soundscapeEngine.setBreeze(level)
    fun applySoundscapePreset(rain: Float, vinyl: Float, drone: Float, breeze: Float, label: String) {
        soundscapeEngine.applyPreset(rain, vinyl, drone, breeze)
        emitStatus("Soundscape: $label")
    }

    // --- Sonic Lab: Speed / Pitch / EQ / Loop ---
    fun applyVibePreset(preset: VibePreset) {
        audioPlayer.setSpeedAndPitch(preset.speed, preset.pitch, preset.id)
        emitStatus("Vibe: ${preset.label}")
    }

    fun setSpeedAndPitch(speed: Float, pitch: Float) {
        audioPlayer.setSpeedAndPitch(speed, pitch, "custom")
    }

    fun applyEqPreset(preset: EqPreset) = audioPlayer.applyEqPreset(preset)
    fun setEqBand(index: Int, value: Float) = audioPlayer.setEqBand(index, value)
    fun setBassBoost(amount: Float) = audioPlayer.setBassBoost(amount)

    fun setLoopPointA() {
        audioPlayer.setLoopPointA()
        emitStatus("Loop point A set")
    }

    fun setLoopPointB() {
        audioPlayer.setLoopPointB()
        emitStatus("A–B loop active")
    }

    fun clearLoop() {
        audioPlayer.clearLoop()
        emitStatus("Loop cleared")
    }

    // --- Lyric Moments ---
    fun saveLyricMoment(track: Track, lyricText: String, timestampMs: Long) {
        viewModelScope.launch {
            repository.saveLyricMoment(track, lyricText, timestampMs)
            emitStatus("Saved to Lyric Moments")
        }
    }

    fun deleteLyricMoment(momentId: Long) {
        viewModelScope.launch {
            repository.deleteLyricMoment(momentId)
            emitStatus("Removed Lyric Moment")
        }
    }

    fun setSleepTimer(minutes: Int?) {
        audioPlayer.setSleepTimer(minutes)
        if (minutes != null) {
            emitStatus("Sleep timer set for $minutes min")
        } else {
            emitStatus("Sleep timer turned off")
        }
    }

    fun setPlayerExpanded(expanded: Boolean) {
        _uiState.update { it.copy(isPlayerExpanded = expanded) }
    }

    fun setPlayerVisualMode(mode: PlayerVisualMode) {
        _uiState.update { it.copy(playerVisualMode = mode) }
    }

    fun toggleOrbitStyle() {
        _uiState.update { current ->
            val next = if (current.orbitStyle == OrbitStyle.RINGS) OrbitStyle.SPECTRUM else OrbitStyle.RINGS
            current.copy(orbitStyle = next)
        }
    }

    fun toggleFavorite(track: Track) {
        viewModelScope.launch {
            repository.toggleFavorite(track)
        }
    }

    fun createPlaylist(name: String, description: String) {
        val cleanName = name.trim()
        if (cleanName.isEmpty()) return
        viewModelScope.launch {
            repository.createPlaylist(cleanName, description)
            emitStatus("Created playlist \"$cleanName\"")
        }
    }

    fun createPlaylistAndAddTrack(name: String, track: Track) {
        val cleanName = name.trim()
        if (cleanName.isEmpty()) return
        viewModelScope.launch {
            val playlistId = repository.createPlaylist(cleanName, "")
            repository.addTrackToPlaylist(playlistId, track)
            emitStatus("Added to \"$cleanName\"")
        }
    }

    fun deletePlaylist(playlistId: Long) {
        viewModelScope.launch {
            repository.deletePlaylist(playlistId)
            if (_uiState.value.selectedPlaylistId == playlistId) {
                _uiState.update { it.copy(selectedPlaylistId = null) }
            }
            emitStatus("Playlist deleted")
        }
    }

    fun addTrackToPlaylist(playlist: Playlist, track: Track) {
        viewModelScope.launch {
            repository.addTrackToPlaylist(playlist.id, track)
            emitStatus("Added to ${playlist.name}")
        }
    }

    fun removeTrackFromPlaylist(playlistId: Long, trackId: String) {
        viewModelScope.launch {
            repository.removeTrackFromPlaylist(playlistId, trackId)
        }
    }

    fun openPlaylist(playlistId: Long?) {
        _uiState.update { it.copy(selectedPlaylistId = playlistId) }
    }

    fun importLocalAudio(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            val count = repository.importLocalAudioUris(uris)
            if (count > 0) {
                emitStatus("Imported $count full audio file(s)")
            } else {
                emitStatus("No readable audio files selected")
            }
        }
    }

    fun removeLocalTrack(trackId: String) {
        viewModelScope.launch {
            repository.removeLocalTrack(trackId)
        }
    }

    fun clearStatusMessage() {
        _uiState.update { it.copy(statusMessage = null) }
    }

    fun clearPlayerError() {
        audioPlayer.clearError()
    }

    private fun emitStatus(message: String) {
        _uiState.update { it.copy(statusMessage = message) }
    }

    private fun loadLyricsAndPalette(track: Track) {
        if (lastLoadedTrackId == track.id && _uiState.value.currentLyrics?.trackId == track.id) {
            return
        }
        lastLoadedTrackId = track.id

        viewModelScope.launch {
            val palette = AlbumColorExtractor.extractForTrack(appContext, track)
            _uiState.update { it.copy(ambientPalette = palette) }
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLyricsLoading = true, currentLyrics = null) }
            val lyrics = repository.fetchLyrics(track)
            if (lastLoadedTrackId == track.id) {
                _uiState.update { it.copy(currentLyrics = lyrics, isLyricsLoading = false) }
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        soundscapeEngine.release()
        audioPlayer.release()
    }
}
