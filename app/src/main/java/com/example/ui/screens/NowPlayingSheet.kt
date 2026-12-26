package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.LibraryAdd
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.LyricsData
import com.example.data.model.OrbitStyle
import com.example.data.model.PlayerVisualMode
import com.example.data.model.RepeatMode
import com.example.data.model.Track
import com.example.player.PlaybackState
import com.example.ui.components.AlbumArtwork
import com.example.ui.components.AmbientBackdrop
import com.example.ui.components.GlassSurface
import com.example.ui.components.GravityOrbitVisualizer
import com.example.ui.components.PlayingEqualizerBars
import com.example.ui.components.formatDuration
import com.example.ui.theme.ElevatedGlass
import com.example.ui.theme.LocalAmbientPalette
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.PearlPrimary
import com.example.ui.theme.SlateMuted
import com.example.ui.theme.SlateSecondary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NowPlayingOverlay(
    playbackState: PlaybackState,
    visualMode: PlayerVisualMode,
    orbitStyle: OrbitStyle,
    sonicLabActive: Boolean,
    lyrics: LyricsData?,
    isLyricsLoading: Boolean,
    isFavorite: Boolean,
    onClose: () -> Unit,
    onChangeVisualMode: (PlayerVisualMode) -> Unit,
    onToggleOrbitStyle: () -> Unit,
    onOpenSonicLab: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSkipNext: () -> Unit,
    onSkipPrevious: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onToggleFavorite: () -> Unit,
    onAddToPlaylistClick: (Track) -> Unit,
    onOpenFullSongClick: (Track) -> Unit,
    onSaveLyricMoment: (Track, String, Long) -> Unit,
    onSetLoopA: () -> Unit,
    onSetLoopB: () -> Unit,
    onClearLoop: () -> Unit,
    onSelectQueueIndex: (Int) -> Unit,
    onRemoveFromQueue: (Int) -> Unit,
    onSetSleepTimer: (Int?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val track = playbackState.currentTrack ?: return
    val palette = LocalAmbientPalette.current
    val context = LocalContext.current
    var showQueueSheet by remember { mutableStateOf(false) }
    var showSleepSheet by remember { mutableStateOf(false) }
    var isDraggingSlider by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(0f) }

    BackHandler(onBack = onClose)

    val duration = playbackState.durationMs.coerceAtLeast(1L)
    val playbackFraction = (playbackState.positionMs.toFloat() / duration.toFloat()).coerceIn(0f, 1f)
    val sliderFraction = if (isDraggingSlider) dragFraction else playbackFraction

    Box(modifier = modifier.fillMaxSize()) {
        AmbientBackdrop(intensity = 1.45f, animateMotion = playbackState.isPlaying)

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to ObsidianVoid.copy(alpha = 0.25f),
                        0.5f to Color.Transparent,
                        1f to ObsidianVoid.copy(alpha = 0.72f),
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .widthIn(max = 560.dp)
                .align(Alignment.Center)
                .padding(horizontal = 20.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            // Top bar with Sonic Lab, Sleep Timer, and Queue
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                IconButton(
                    onClick = onClose,
                    modifier = Modifier.testTag("player_close_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = stringResource(R.string.player_back),
                        tint = PearlPrimary,
                        modifier = Modifier.size(30.dp),
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = stringResource(R.string.player_now_playing),
                        style = MaterialTheme.typography.labelSmall,
                        color = SlateSecondary,
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = Color.White.copy(alpha = 0.08f),
                        ) {
                            Text(
                                text = when {
                                    track.isLocal -> stringResource(R.string.player_local_badge)
                                    track.isPreviewOnly -> "PREVIEW · 30s"
                                    else -> stringResource(R.string.player_preview_badge)
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = when {
                                    track.isLocal -> palette.secondary
                                    track.isPreviewOnly -> palette.tertiary
                                    else -> Color(0xFF34D399)
                                },
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            )
                        }
                        if (track.isPreviewOnly) {
                            Surface(
                                shape = CircleShape,
                                color = palette.tertiary.copy(alpha = 0.24f),
                                border = BorderStroke(1.dp, palette.tertiary.copy(alpha = 0.55f)),
                                modifier = Modifier
                                    .testTag("player_open_full_song_button")
                                    .clickable { onOpenFullSongClick(track) },
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                                ) {
                                    Text(
                                        text = "OPEN FULL",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = PearlPrimary,
                                    )
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                        contentDescription = "Open full song",
                                        tint = PearlPrimary,
                                        modifier = Modifier.size(11.dp),
                                    )
                                }
                            }
                        } else if (playbackState.activeVibeId != "original") {
                            Surface(
                                shape = CircleShape,
                                color = palette.primary.copy(alpha = 0.22f),
                            ) {
                                Text(
                                    text = "%.2f×".format(playbackState.speed),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.primary,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                )
                            }
                        }
                    }
                }

                Row {
                    IconButton(
                        onClick = onOpenSonicLab,
                        modifier = Modifier.testTag("player_sonic_lab_button"),
                    ) {
                        Box {
                            Icon(
                                imageVector = Icons.Rounded.Tune,
                                contentDescription = stringResource(R.string.player_sonic_lab),
                                tint = if (sonicLabActive) palette.primary else SlateSecondary,
                                modifier = Modifier.size(22.dp),
                            )
                            if (sonicLabActive) {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(palette.primary)
                                        .align(Alignment.TopEnd)
                                )
                            }
                        }
                    }
                    IconButton(
                        onClick = { showSleepSheet = true },
                        modifier = Modifier.testTag("player_sleep_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Bedtime,
                            contentDescription = stringResource(R.string.player_sleep_timer),
                            tint = if (playbackState.sleepTimerRemainingSec != null) palette.secondary else SlateSecondary,
                            modifier = Modifier.size(21.dp),
                        )
                    }
                    IconButton(
                        onClick = { showQueueSheet = true },
                        modifier = Modifier.testTag("player_queue_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.QueueMusic,
                            contentDescription = stringResource(R.string.player_queue),
                            tint = SlateSecondary,
                            modifier = Modifier.size(23.dp),
                        )
                    }
                }
            }

            // Segmented glass pill mode switcher (Artwork / Lyrics / Orbit)
            GlassSurface(
                shape = CircleShape,
                alpha = 0.56f,
                borderAlpha = 0.16f,
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .padding(top = 4.dp),
            ) {
                Row(
                    modifier = Modifier.padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    ModePillTab(
                        label = stringResource(R.string.player_mode_artwork),
                        selected = visualMode == PlayerVisualMode.ARTWORK,
                        onClick = { onChangeVisualMode(PlayerVisualMode.ARTWORK) },
                        testTag = "player_mode_artwork",
                    )
                    ModePillTab(
                        label = stringResource(R.string.player_mode_lyrics),
                        selected = visualMode == PlayerVisualMode.LYRICS,
                        onClick = { onChangeVisualMode(PlayerVisualMode.LYRICS) },
                        testTag = "player_mode_lyrics",
                    )
                    ModePillTab(
                        label = stringResource(R.string.player_mode_orbit),
                        selected = visualMode == PlayerVisualMode.ORBIT,
                        onClick = { onChangeVisualMode(PlayerVisualMode.ORBIT) },
                        testTag = "player_mode_orbit",
                    )
                }
            }

            // Center interactive stage
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(vertical = 10.dp),
                contentAlignment = Alignment.Center,
            ) {
                AnimatedContent(
                    targetState = visualMode,
                    transitionSpec = { fadeIn(tween(260)) togetherWith fadeOut(tween(200)) },
                    label = "playerStage",
                ) { mode ->
                    when (mode) {
                        PlayerVisualMode.ARTWORK -> {
                            val artScale by animateFloatAsState(
                                targetValue = if (playbackState.isPlaying) 1f else 0.90f,
                                animationSpec = spring(dampingRatio = 0.65f, stiffness = 260f),
                                label = "artScale",
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(0.84f)
                                    .aspectRatio(1f)
                                    .scale(artScale),
                                contentAlignment = Alignment.Center,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize(0.92f)
                                        .clip(RoundedCornerShape(36.dp))
                                        .background(
                                            Brush.radialGradient(
                                                colors = listOf(
                                                    palette.primary.copy(alpha = 0.42f),
                                                    Color.Transparent,
                                                )
                                            )
                                        )
                                )
                                AlbumArtwork(
                                    track = track,
                                    cornerRadius = 28.dp,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }
                        }

                        PlayerVisualMode.LYRICS -> {
                            SyncedLyricsStage(
                                lyrics = lyrics,
                                isLoading = isLyricsLoading,
                                positionMs = playbackState.positionMs,
                                onSeekTo = onSeekTo,
                                onSaveMoment = { text, timeMs ->
                                    onSaveLyricMoment(track, text, timeMs)
                                },
                                onShareLine = { text ->
                                    val share = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(
                                            Intent.EXTRA_TEXT,
                                            "\"$text\"\n— ${track.title} by ${track.artist}",
                                        )
                                    }
                                    context.startActivity(Intent.createChooser(share, "Share Lyric"))
                                },
                            )
                        }

                        PlayerVisualMode.ORBIT -> {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                            ) {
                                GravityOrbitVisualizer(
                                    track = track,
                                    isPlaying = playbackState.isPlaying,
                                    progressFraction = playbackFraction,
                                    orbitStyle = orbitStyle,
                                    speedMultiplier = playbackState.speed,
                                    modifier = Modifier.fillMaxWidth(0.88f),
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Surface(
                                    shape = CircleShape,
                                    color = Color.White.copy(alpha = 0.08f),
                                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                                    modifier = Modifier
                                        .testTag("orbit_style_toggle")
                                        .clickable(onClick = onToggleOrbitStyle),
                                ) {
                                    Text(
                                        text = if (orbitStyle == OrbitStyle.RINGS) {
                                            "Rings · Tap to switch to Spectrum"
                                        } else {
                                            "Spectrum · Tap to switch to Rings"
                                        },
                                        style = MaterialTheme.typography.labelMedium,
                                        color = PearlPrimary.copy(alpha = 0.85f),
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Bottom metadata + seekbar + A-B loop + transport controls
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = track.title,
                            style = MaterialTheme.typography.headlineMedium,
                            color = PearlPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "${track.artist} · ${track.album}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = SlateSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    IconButton(
                        onClick = { onAddToPlaylistClick(track) },
                        modifier = Modifier.testTag("player_add_playlist_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LibraryAdd,
                            contentDescription = stringResource(R.string.player_add_to_playlist),
                            tint = SlateSecondary,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                    IconButton(
                        onClick = onToggleFavorite,
                        modifier = Modifier.testTag("player_favorite_button"),
                    ) {
                        Icon(
                            imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = stringResource(R.string.player_like),
                            tint = if (isFavorite) palette.tertiary else PearlPrimary,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                }

                playbackState.errorMessage?.let {
                    Text(
                        text = stringResource(R.string.player_error),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }

                // Seekbar + timestamps
                Column {
                    Slider(
                        value = sliderFraction,
                        onValueChange = {
                            isDraggingSlider = true
                            dragFraction = it
                        },
                        onValueChangeFinished = {
                            onSeekTo((dragFraction * duration).toLong())
                            isDraggingSlider = false
                        },
                        colors = SliderDefaults.colors(
                            thumbColor = PearlPrimary,
                            activeTrackColor = palette.primary,
                            inactiveTrackColor = Color.White.copy(alpha = 0.16f),
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("player_seek_slider"),
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        val displayPos = if (isDraggingSlider) (dragFraction * duration).toLong() else playbackState.positionMs
                        Text(
                            text = formatDuration(displayPos),
                            style = MaterialTheme.typography.labelMedium,
                            color = SlateSecondary,
                        )
                        // Compact A-B loop control strip
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            LoopMiniPill(
                                label = if (playbackState.loopStartMs != null) {
                                    "A ${formatDuration(playbackState.loopStartMs)}"
                                } else "Loop A",
                                active = playbackState.loopStartMs != null,
                                onClick = onSetLoopA,
                            )
                            LoopMiniPill(
                                label = if (playbackState.loopEndMs != null) {
                                    "B ${formatDuration(playbackState.loopEndMs)}"
                                } else "Loop B",
                                active = playbackState.loopEndMs != null,
                                onClick = onSetLoopB,
                            )
                            if (playbackState.loopStartMs != null || playbackState.loopEndMs != null) {
                                LoopMiniPill(
                                    label = "Clear",
                                    active = false,
                                    onClick = onClearLoop,
                                )
                            }
                        }
                        Text(
                            text = formatDuration(duration),
                            style = MaterialTheme.typography.labelMedium,
                            color = SlateSecondary,
                        )
                    }
                }

                // Transport buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(
                        onClick = onToggleShuffle,
                        modifier = Modifier.testTag("player_shuffle_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Shuffle,
                            contentDescription = stringResource(R.string.player_shuffle),
                            tint = if (playbackState.shuffleEnabled) palette.primary else SlateSecondary,
                            modifier = Modifier.size(22.dp),
                        )
                    }

                    IconButton(
                        onClick = onSkipPrevious,
                        modifier = Modifier.testTag("player_previous_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SkipPrevious,
                            contentDescription = stringResource(R.string.player_previous),
                            tint = PearlPrimary,
                            modifier = Modifier.size(36.dp),
                        )
                    }

                    Surface(
                        shape = CircleShape,
                        color = PearlPrimary,
                        modifier = Modifier
                            .size(72.dp)
                            .testTag("player_play_pause_button")
                            .clickable(onClick = onTogglePlayPause),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            if (playbackState.isBuffering) {
                                CircularProgressIndicator(
                                    color = ObsidianVoid,
                                    strokeWidth = 3.dp,
                                    modifier = Modifier.size(28.dp),
                                )
                            } else {
                                Icon(
                                    imageVector = if (playbackState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = stringResource(R.string.player_play_pause),
                                    tint = ObsidianVoid,
                                    modifier = Modifier.size(38.dp),
                                )
                            }
                        }
                    }

                    IconButton(
                        onClick = onSkipNext,
                        modifier = Modifier.testTag("player_next_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SkipNext,
                            contentDescription = stringResource(R.string.player_next),
                            tint = PearlPrimary,
                            modifier = Modifier.size(36.dp),
                        )
                    }

                    IconButton(
                        onClick = onCycleRepeat,
                        modifier = Modifier.testTag("player_repeat_button"),
                    ) {
                        Icon(
                            imageVector = if (playbackState.repeatMode == RepeatMode.ONE) {
                                Icons.Rounded.RepeatOne
                            } else {
                                Icons.Rounded.Repeat
                            },
                            contentDescription = stringResource(R.string.player_repeat),
                            tint = if (playbackState.repeatMode != RepeatMode.OFF) palette.primary else SlateSecondary,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
            }
        }
    }

    // Up Next Queue sheet
    if (showQueueSheet) {
        ModalBottomSheet(
            onDismissRequest = { showQueueSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = ElevatedGlass,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 28.dp),
            ) {
                Text(
                    text = stringResource(R.string.player_up_next),
                    style = MaterialTheme.typography.headlineMedium,
                    color = PearlPrimary,
                    modifier = Modifier.padding(bottom = 12.dp),
                )
                LazyColumn(
                    modifier = Modifier.height(320.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    itemsIndexed(
                        items = playbackState.queue,
                        key = { idx, item -> "q_${idx}_${item.id}" },
                    ) { index, item ->
                        val isCurrent = index == playbackState.currentIndex
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    if (isCurrent) palette.primary.copy(alpha = 0.16f) else Color.Transparent
                                )
                                .clickable {
                                    onSelectQueueIndex(index)
                                    showQueueSheet = false
                                }
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            AlbumArtwork(track = item, size = 44.dp, cornerRadius = 10.dp)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = if (isCurrent) palette.primary else PearlPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "${item.artist} · ${formatDuration(item.durationMs)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SlateSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            if (isCurrent) {
                                PlayingEqualizerBars(isPlaying = playbackState.isPlaying)
                            } else {
                                IconButton(onClick = { onRemoveFromQueue(index) }) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = stringResource(R.string.player_remove_from_queue),
                                        tint = SlateSecondary,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Sleep timer sheet
    if (showSleepSheet) {
        ModalBottomSheet(
            onDismissRequest = { showSleepSheet = false },
            containerColor = ElevatedGlass,
        ) {
            val options = listOf(null to "Off", 15 to "15 min", 30 to "30 min", 45 to "45 min", 60 to "60 min")
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(bottom = 8.dp),
                ) {
                    Icon(Icons.Rounded.Bedtime, contentDescription = null, tint = palette.secondary)
                    Text(
                        text = stringResource(R.string.player_sleep_timer),
                        style = MaterialTheme.typography.headlineMedium,
                        color = PearlPrimary,
                    )
                }
                options.forEach { (minutes, label) ->
                    val active = playbackState.sleepTimerMinutes == minutes
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (active) palette.secondary.copy(alpha = 0.2f) else Color.White.copy(alpha = 0.05f),
                        border = BorderStroke(
                            1.dp,
                            if (active) palette.secondary.copy(alpha = 0.6f) else Color.White.copy(alpha = 0.08f),
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                onSetSleepTimer(minutes)
                                showSleepSheet = false
                            },
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.titleMedium,
                            color = if (active) PearlPrimary else SlateSecondary,
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LoopMiniPill(
    label: String,
    active: Boolean,
    onClick: () -> Unit,
) {
    val palette = LocalAmbientPalette.current
    Surface(
        shape = CircleShape,
        color = if (active) palette.secondary.copy(alpha = 0.24f) else Color.White.copy(alpha = 0.06f),
        border = BorderStroke(
            1.dp,
            if (active) palette.secondary.copy(alpha = 0.65f) else Color.White.copy(alpha = 0.12f),
        ),
        modifier = Modifier.clickable(onClick = onClick),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (active) PearlPrimary else SlateSecondary,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
        )
    }
}

@Composable
private fun ModePillTab(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
) {
    val palette = LocalAmbientPalette.current
    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(if (selected) palette.primary.copy(alpha = 0.28f) else Color.Transparent)
            .testTag(testTag)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) PearlPrimary else SlateSecondary,
        )
    }
}

@Composable
private fun SyncedLyricsStage(
    lyrics: LyricsData?,
    isLoading: Boolean,
    positionMs: Long,
    onSeekTo: (Long) -> Unit,
    onSaveMoment: (String, Long) -> Unit,
    onShareLine: (String) -> Unit,
) {
    val palette = LocalAmbientPalette.current
    val listState = rememberLazyListState()

    val lines = lyrics?.lines.orEmpty()
    val activeIndex by remember(lines, positionMs) {
        derivedStateOf {
            if (lines.isEmpty()) -1
            else lines.indexOfLast { it.timeMs <= positionMs + 250L }.coerceAtLeast(0)
        }
    }

    LaunchedEffect(activeIndex) {
        if (activeIndex >= 0 && lyrics?.isSynced == true) {
            listState.animateScrollToItem(index = (activeIndex - 2).coerceAtLeast(0))
        }
    }

    when {
        isLoading -> {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                CircularProgressIndicator(color = palette.primary)
                Text(
                    text = stringResource(R.string.player_lyrics_loading),
                    style = MaterialTheme.typography.bodyMedium,
                    color = SlateSecondary,
                )
            }
        }

        lines.isEmpty() -> {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(horizontal = 24.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Lyrics,
                    contentDescription = null,
                    tint = SlateMuted,
                    modifier = Modifier.size(42.dp),
                )
                Text(
                    text = stringResource(R.string.player_lyrics_unavailable),
                    style = MaterialTheme.typography.bodyLarge,
                    color = SlateSecondary,
                    textAlign = TextAlign.Center,
                )
            }
        }

        else -> {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = palette.primary,
                        modifier = Modifier.size(14.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Tap to seek · Bookmark lines as Lyric Moments",
                        style = MaterialTheme.typography.labelMedium,
                        color = SlateSecondary,
                    )
                }

                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(vertical = 44.dp, horizontal = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    itemsIndexed(lines, key = { idx, line -> "${idx}_${line.timeMs}" }) { index, line ->
                        val isActive = lyrics?.isSynced == true && index == activeIndex
                        val lineAlpha by animateFloatAsState(
                            targetValue = when {
                                lyrics?.isSynced != true -> 0.85f
                                isActive -> 1f
                                kotlin.math.abs(index - activeIndex) == 1 -> 0.56f
                                else -> 0.30f
                            },
                            animationSpec = tween(260),
                            label = "lyricAlpha",
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .alpha(lineAlpha)
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (isActive) Color.White.copy(alpha = 0.06f) else Color.Transparent)
                                .clickable(enabled = lyrics?.isSynced == true) {
                                    onSeekTo(line.timeMs)
                                }
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = line.text,
                                style = MaterialTheme.typography.headlineMedium.copy(
                                    fontSize = if (isActive) 23.sp else 19.sp,
                                    lineHeight = if (isActive) 30.sp else 26.sp,
                                    fontWeight = if (isActive) FontWeight.Bold else FontWeight.SemiBold,
                                ),
                                color = if (isActive) PearlPrimary else SlateSecondary,
                                modifier = Modifier.weight(1f),
                            )

                            if (isActive) {
                                IconButton(
                                    onClick = { onSaveMoment(line.text, line.timeMs) },
                                    modifier = Modifier.testTag("save_lyric_moment_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.BookmarkAdd,
                                        contentDescription = "Save Lyric Moment",
                                        tint = palette.primary,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                                IconButton(
                                    onClick = { onShareLine(line.text) },
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Share,
                                        contentDescription = "Share lyric",
                                        tint = SlateSecondary,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
