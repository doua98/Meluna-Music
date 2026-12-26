package com.example

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color as ComposeColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.model.AppDestination
import com.example.data.model.Playlist
import com.example.data.model.Track
import com.example.ui.components.AmbientBackdrop
import com.example.ui.components.FloatingBottomDock
import com.example.ui.components.FullSongHandoffSheet
import com.example.ui.components.SonicLabSheet
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.NowPlayingOverlay
import com.example.ui.screens.SearchScreen
import com.example.ui.theme.ElevatedGlass
import com.example.ui.theme.GravityMusicTheme
import com.example.ui.theme.LocalAmbientPalette
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.PearlPrimary
import com.example.ui.theme.SlateSecondary
import com.example.viewmodel.MusicViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        setContent {
            GravityMusicApp()
        }
    }
}

@Composable
fun GravityMusicApp(
    viewModel: MusicViewModel = viewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val playbackState by viewModel.playbackState.collectAsStateWithLifecycle()
    val soundscapeState by viewModel.soundscapeState.collectAsStateWithLifecycle()
    val favoriteTracks by viewModel.favoriteTracks.collectAsStateWithLifecycle()
    val favoriteIds by viewModel.favoriteIds.collectAsStateWithLifecycle()
    val localTracks by viewModel.localTracks.collectAsStateWithLifecycle()
    val recentlyPlayed by viewModel.recentlyPlayed.collectAsStateWithLifecycle()
    val cachedTracks by viewModel.cachedTracks.collectAsStateWithLifecycle()
    val playlists by viewModel.playlists.collectAsStateWithLifecycle()
    val lyricMoments by viewModel.lyricMoments.collectAsStateWithLifecycle()
    val tasteProfile by viewModel.tasteProfile.collectAsStateWithLifecycle()

    val sonicLabActive = soundscapeState.isAnyActive ||
        playbackState.activeVibeId != "original" ||
        playbackState.activeEqPresetId != "flat"

    val snackbarHostState = remember { SnackbarHostState() }
    var trackForPlaylistPicker by remember { mutableStateOf<Track?>(null) }
    var trackForFullSongHandoff by remember { mutableStateOf<Track?>(null) }

    val audioPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments(),
    ) { uris ->
        if (uris.isNotEmpty()) {
            viewModel.importLocalAudio(uris)
        }
    }
    val launchAudioPicker = {
        audioPickerLauncher.launch(arrayOf("audio/*"))
    }

    LaunchedEffect(uiState.statusMessage) {
        uiState.statusMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatusMessage()
        }
    }

    LaunchedEffect(playbackState.errorMessage) {
        playbackState.errorMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearPlayerError()
        }
    }

    GravityMusicTheme(ambientPalette = uiState.ambientPalette) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isExpandedScreen = maxWidth >= 700.dp

            AmbientBackdrop(
                intensity = if (playbackState.currentTrack != null) 1.05f else 0.78f,
                animateMotion = playbackState.isPlaying,
            )

            Row(modifier = Modifier.fillMaxSize()) {
                if (isExpandedScreen) {
                    NavigationRail(
                        containerColor = ObsidianVoid.copy(alpha = 0.55f),
                        modifier = Modifier
                            .fillMaxHeight()
                            .windowInsetsPadding(WindowInsets.safeDrawing),
                    ) {
                        Spacer(modifier = Modifier.height(16.dp))
                        val palette = LocalAmbientPalette.current
                        val navColors = NavigationRailItemDefaults.colors(
                            selectedIconColor = PearlPrimary,
                            unselectedIconColor = SlateSecondary,
                            selectedTextColor = PearlPrimary,
                            unselectedTextColor = SlateSecondary,
                            indicatorColor = palette.primary.copy(alpha = 0.24f),
                        )
                        NavigationRailItem(
                            selected = uiState.destination == AppDestination.HOME,
                            onClick = { viewModel.selectDestination(AppDestination.HOME) },
                            icon = {
                                Icon(
                                    if (uiState.destination == AppDestination.HOME) Icons.Rounded.Home else Icons.Outlined.Home,
                                    contentDescription = stringResource(R.string.nav_home),
                                )
                            },
                            label = { Text(stringResource(R.string.nav_home)) },
                            colors = navColors,
                        )
                        NavigationRailItem(
                            selected = uiState.destination == AppDestination.SEARCH,
                            onClick = { viewModel.selectDestination(AppDestination.SEARCH) },
                            icon = {
                                Icon(
                                    if (uiState.destination == AppDestination.SEARCH) Icons.Rounded.Search else Icons.Outlined.Search,
                                    contentDescription = stringResource(R.string.nav_search),
                                )
                            },
                            label = { Text(stringResource(R.string.nav_search)) },
                            colors = navColors,
                        )
                        NavigationRailItem(
                            selected = uiState.destination == AppDestination.LIBRARY,
                            onClick = { viewModel.selectDestination(AppDestination.LIBRARY) },
                            icon = {
                                Icon(
                                    if (uiState.destination == AppDestination.LIBRARY) Icons.Rounded.LibraryMusic else Icons.Outlined.LibraryMusic,
                                    contentDescription = stringResource(R.string.nav_library),
                                )
                            },
                            label = { Text(stringResource(R.string.nav_library)) },
                            colors = navColors,
                        )
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    val bottomPad = when {
                        isExpandedScreen && playbackState.currentTrack != null -> 112.dp
                        isExpandedScreen -> 28.dp
                        playbackState.currentTrack != null -> 186.dp
                        else -> 110.dp
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .windowInsetsPadding(WindowInsets.safeDrawing)
                            .widthIn(max = 860.dp)
                            .align(Alignment.TopCenter),
                    ) {
                        AnimatedContent(
                            targetState = uiState.destination,
                            transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(160)) },
                            label = "destinationSwitch",
                        ) { dest ->
                            when (dest) {
                                AppDestination.HOME -> HomeScreen(
                                    selectedMood = uiState.selectedMood,
                                    discoveryTracks = uiState.discoveryTracks,
                                    cachedTracks = cachedTracks,
                                    recentlyPlayed = recentlyPlayed,
                                    tasteProfile = tasteProfile,
                                    currentTrackId = playbackState.currentTrack?.id,
                                    isPlaying = playbackState.isPlaying,
                                    favoriteIds = favoriteIds,
                                    isLoading = uiState.isDiscoveryLoading,
                                    errorMessage = uiState.discoveryError,
                                    contentBottomPadding = bottomPad,
                                    onSelectMood = viewModel::selectMood,
                                    onRetry = viewModel::retryDiscovery,
                                    onPlayTrack = { track, queue ->
                                        viewModel.playTrack(track, queue)
                                    },
                                    onToggleFavorite = viewModel::toggleFavorite,
                                    onPlayNext = viewModel::playNextInQueue,
                                    onAddToPlaylistClick = { trackForPlaylistPicker = it },
                                    onImportAudioClick = launchAudioPicker,
                                    onOpenSonicLab = { viewModel.setSonicLabVisible(true) },
                                    sonicLabActive = sonicLabActive,
                                )

                                AppDestination.SEARCH -> SearchScreen(
                                    query = uiState.searchQuery,
                                    selectedFilter = uiState.searchFilter,
                                    hidePreviews = uiState.hidePreviews,
                                    results = uiState.searchResults,
                                    isSearching = uiState.isSearching,
                                    hasSearched = uiState.hasSearched,
                                    errorMessage = uiState.searchError,
                                    currentTrackId = playbackState.currentTrack?.id,
                                    isPlaying = playbackState.isPlaying,
                                    favoriteIds = favoriteIds,
                                    contentBottomPadding = bottomPad,
                                    onQueryChange = viewModel::onSearchQueryChange,
                                    onSelectFilter = viewModel::selectSearchFilter,
                                    onToggleHidePreviews = viewModel::toggleHidePreviews,
                                    onSubmitSearch = viewModel::submitSearch,
                                    onPlayTrack = { track, queue ->
                                        viewModel.playTrack(track, queue)
                                    },
                                    onToggleFavorite = viewModel::toggleFavorite,
                                    onPlayNext = viewModel::playNextInQueue,
                                    onAddToPlaylistClick = { trackForPlaylistPicker = it },
                                    onOpenFullSongClick = { trackForFullSongHandoff = it },
                                    onImportAudioClick = launchAudioPicker,
                                )

                                AppDestination.LIBRARY -> LibraryScreen(
                                    favoriteTracks = favoriteTracks,
                                    localTracks = localTracks,
                                    playlists = playlists,
                                    lyricMoments = lyricMoments,
                                    selectedPlaylistId = uiState.selectedPlaylistId,
                                    currentTrackId = playbackState.currentTrack?.id,
                                    isPlaying = playbackState.isPlaying,
                                    favoriteIds = favoriteIds,
                                    contentBottomPadding = bottomPad,
                                    onOpenPlaylist = viewModel::openPlaylist,
                                    onCreatePlaylist = viewModel::createPlaylist,
                                    onDeletePlaylist = viewModel::deletePlaylist,
                                    onRemoveFromPlaylist = viewModel::removeTrackFromPlaylist,
                                    onPlayTrack = { track, queue ->
                                        viewModel.playTrack(track, queue)
                                    },
                                    onPlayMoment = viewModel::playMoment,
                                    onDeleteMoment = viewModel::deleteLyricMoment,
                                    onShuffleQueue = viewModel::playQueueShuffled,
                                    onToggleFavorite = viewModel::toggleFavorite,
                                    onPlayNext = viewModel::playNextInQueue,
                                    onAddToPlaylistClick = { trackForPlaylistPicker = it },
                                    onImportAudioClick = launchAudioPicker,
                                    onRemoveLocalTrack = viewModel::removeLocalTrack,
                                )
                            }
                        }
                    }

                    FloatingBottomDock(
                        playbackState = playbackState,
                        currentDestination = uiState.destination,
                        onSelectDestination = viewModel::selectDestination,
                        onExpandPlayer = { viewModel.setPlayerExpanded(true) },
                        onTogglePlayPause = viewModel::togglePlayPause,
                        onSkipNext = viewModel::skipToNext,
                        showBottomNav = !isExpandedScreen,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .widthIn(max = 600.dp),
                    )

                    SnackbarHost(
                        hostState = snackbarHostState,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = if (playbackState.currentTrack != null) 168.dp else 94.dp)
                            .padding(horizontal = 20.dp),
                    )
                }
            }

            // Full-screen Now Playing immersive overlay
            AnimatedVisibility(
                visible = uiState.isPlayerExpanded && playbackState.currentTrack != null,
                enter = slideInVertically(initialOffsetY = { it / 2 }) + fadeIn(tween(260)),
                exit = slideOutVertically(targetOffsetY = { it / 2 }) + fadeOut(tween(200)),
            ) {
                val activeTrack = playbackState.currentTrack
                NowPlayingOverlay(
                    playbackState = playbackState,
                    visualMode = uiState.playerVisualMode,
                    orbitStyle = uiState.orbitStyle,
                    sonicLabActive = sonicLabActive,
                    lyrics = uiState.currentLyrics,
                    isLyricsLoading = uiState.isLyricsLoading,
                    isFavorite = activeTrack != null && activeTrack.id in favoriteIds,
                    onClose = { viewModel.setPlayerExpanded(false) },
                    onChangeVisualMode = viewModel::setPlayerVisualMode,
                    onToggleOrbitStyle = viewModel::toggleOrbitStyle,
                    onOpenSonicLab = { viewModel.setSonicLabVisible(true) },
                    onTogglePlayPause = viewModel::togglePlayPause,
                    onSkipNext = viewModel::skipToNext,
                    onSkipPrevious = viewModel::skipToPrevious,
                    onSeekTo = viewModel::seekTo,
                    onToggleShuffle = viewModel::toggleShuffle,
                    onCycleRepeat = viewModel::cycleRepeatMode,
                    onToggleFavorite = { activeTrack?.let(viewModel::toggleFavorite) },
                    onAddToPlaylistClick = { trackForPlaylistPicker = it },
                    onOpenFullSongClick = { trackForFullSongHandoff = it },
                    onSaveLyricMoment = viewModel::saveLyricMoment,
                    onSetLoopA = viewModel::setLoopPointA,
                    onSetLoopB = viewModel::setLoopPointB,
                    onClearLoop = viewModel::clearLoop,
                    onSelectQueueIndex = viewModel::skipToQueueIndex,
                    onRemoveFromQueue = viewModel::removeFromQueue,
                    onSetSleepTimer = viewModel::setSleepTimer,
                )
            }

            // Creative Sonic Lab Modal Sheet (Soundscape Mixer + Vibe/Tempo/Pitch + 5-Band EQ)
            if (uiState.showSonicLab) {
                SonicLabSheet(
                    playbackState = playbackState,
                    soundscapeState = soundscapeState,
                    onDismiss = { viewModel.setSonicLabVisible(false) },
                    onRainChange = viewModel::setRainLevel,
                    onVinylChange = viewModel::setVinylLevel,
                    onDroneChange = viewModel::setDroneLevel,
                    onBreezeChange = viewModel::setBreezeLevel,
                    onApplySoundscapePreset = viewModel::applySoundscapePreset,
                    onApplyVibePreset = viewModel::applyVibePreset,
                    onSpeedPitchChange = viewModel::setSpeedAndPitch,
                    onApplyEqPreset = viewModel::applyEqPreset,
                    onEqBandChange = viewModel::setEqBand,
                    onBassBoostChange = viewModel::setBassBoost,
                )
            }

            trackForFullSongHandoff?.let { track ->
                FullSongHandoffSheet(
                    track = track,
                    onDismiss = { trackForFullSongHandoff = null },
                    onFindOpenFullVersions = viewModel::findOpenFullVersions,
                )
            }

            trackForPlaylistPicker?.let { track ->
                AddToPlaylistDialog(
                    track = track,
                    playlists = playlists,
                    onDismiss = { trackForPlaylistPicker = null },
                    onSelectPlaylist = { playlist ->
                        viewModel.addTrackToPlaylist(playlist, track)
                        trackForPlaylistPicker = null
                    },
                    onQuickCreateAndAdd = { name ->
                        viewModel.createPlaylistAndAddTrack(name, track)
                        trackForPlaylistPicker = null
                    },
                )
            }
        }
    }
}

@Composable
private fun AddToPlaylistDialog(
    track: Track,
    playlists: List<Playlist>,
    onDismiss: () -> Unit,
    onSelectPlaylist: (Playlist) -> Unit,
    onQuickCreateAndAdd: (String) -> Unit,
) {
    val palette = LocalAmbientPalette.current
    var newName by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ElevatedGlass,
        title = {
            Text(
                text = stringResource(R.string.player_add_to_playlist),
                color = PearlPrimary,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = track.title,
                    style = MaterialTheme.typography.bodyMedium,
                    color = SlateSecondary,
                    maxLines = 1,
                )
                if (playlists.isEmpty()) {
                    Text(
                        text = "No playlists yet. Create one below.",
                        style = MaterialTheme.typography.bodySmall,
                        color = SlateSecondary,
                    )
                    OutlinedTextField(
                        value = newName,
                        onValueChange = { newName = it },
                        label = { Text(stringResource(R.string.library_playlist_name_hint)) },
                        singleLine = true,
                    )
                } else {
                    playlists.forEach { playlist ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = ComposeColor.White.copy(alpha = 0.06f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onSelectPlaylist(playlist) },
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.QueueMusic,
                                    contentDescription = null,
                                    tint = palette.primary,
                                    modifier = Modifier.size(20.dp),
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = playlist.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = PearlPrimary,
                                    )
                                    Text(
                                        text = stringResource(R.string.library_tracks_count, playlist.tracks.size),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = SlateSecondary,
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = null,
                                    tint = SlateSecondary,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (playlists.isEmpty()) {
                Button(
                    onClick = { onQuickCreateAndAdd(newName) },
                    enabled = newName.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.primary,
                        contentColor = ObsidianVoid,
                    ),
                ) {
                    Text(stringResource(R.string.library_create), fontWeight = FontWeight.Bold)
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.library_cancel), color = SlateSecondary)
            }
        },
    )
}
