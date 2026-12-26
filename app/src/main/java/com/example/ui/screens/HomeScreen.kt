package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.LibraryAdd
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.CuratedMoods
import com.example.data.model.MoodMix
import com.example.data.model.TasteProfile
import com.example.data.model.Track
import com.example.ui.components.AlbumArtwork
import com.example.ui.components.GlassSurface
import com.example.ui.components.PlayingEqualizerBars
import com.example.ui.components.TrackRowItem
import com.example.ui.theme.ElevatedGlass
import com.example.ui.theme.LocalAmbientPalette
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.PearlPrimary
import com.example.ui.theme.SlateSecondary
import java.util.Calendar

@Composable
fun HomeScreen(
    selectedMood: MoodMix,
    discoveryTracks: List<Track>,
    cachedTracks: List<Track>,
    recentlyPlayed: List<Track>,
    tasteProfile: TasteProfile,
    currentTrackId: String?,
    isPlaying: Boolean,
    favoriteIds: Set<String>,
    isLoading: Boolean,
    errorMessage: String?,
    contentBottomPadding: androidx.compose.ui.unit.Dp,
    onSelectMood: (MoodMix) -> Unit,
    onRetry: () -> Unit,
    onPlayTrack: (Track, List<Track>) -> Unit,
    onToggleFavorite: (Track) -> Unit,
    onPlayNext: (Track) -> Unit,
    onAddToPlaylistClick: (Track) -> Unit,
    onImportAudioClick: () -> Unit,
    onOpenSonicLab: () -> Unit,
    sonicLabActive: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val palette = LocalAmbientPalette.current
    val visibleTracks = if (discoveryTracks.isNotEmpty()) discoveryTracks else cachedTracks
    val greetingRes = remember {
        when (Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
            in 5..11 -> R.string.home_greeting_morning
            in 12..16 -> R.string.home_greeting_afternoon
            in 17..21 -> R.string.home_greeting_evening
            else -> R.string.home_greeting_night
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 12.dp,
            bottom = contentBottomPadding,
        ),
        verticalArrangement = Arrangement.spacedBy(22.dp),
    ) {
        // Editorial header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.app_name).uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.primary,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = stringResource(greetingRes),
                        style = MaterialTheme.typography.headlineLarge,
                        color = PearlPrimary,
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        shape = CircleShape,
                        color = if (sonicLabActive) palette.primary.copy(alpha = 0.24f) else ElevatedGlass.copy(alpha = 0.72f),
                        border = BorderStroke(
                            1.dp,
                            if (sonicLabActive) palette.primary.copy(alpha = 0.72f) else Color.White.copy(alpha = 0.14f),
                        ),
                        modifier = Modifier
                            .testTag("home_sonic_lab_pill")
                            .clickable(onClick = onOpenSonicLab),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Tune,
                                contentDescription = stringResource(R.string.player_sonic_lab),
                                tint = if (sonicLabActive) palette.primary else PearlPrimary,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = "Lab",
                                style = MaterialTheme.typography.labelLarge,
                                color = PearlPrimary,
                                maxLines = 1,
                            )
                        }
                    }

                    Surface(
                        shape = CircleShape,
                        color = ElevatedGlass.copy(alpha = 0.72f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                        modifier = Modifier
                            .testTag("home_import_pill")
                            .clickable(onClick = onImportAudioClick),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LibraryAdd,
                                contentDescription = stringResource(R.string.library_import_device),
                                tint = palette.secondary,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = "Import",
                                style = MaterialTheme.typography.labelLarge,
                                color = PearlPrimary,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }

        // Hero Banner
        item {
            HeroBannerCard(
                selectedMood = selectedMood,
                canPlay = visibleTracks.isNotEmpty(),
                onPlayMix = {
                    if (visibleTracks.isNotEmpty()) {
                        onPlayTrack(visibleTracks.first(), visibleTracks)
                    }
                },
            )
        }

        // Mood Mix Chips
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = stringResource(R.string.home_mood_mixes),
                    style = MaterialTheme.typography.titleLarge,
                    color = PearlPrimary,
                )
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(end = 8.dp),
                ) {
                    items(CuratedMoods.all, key = { it.id }) { mood ->
                        MoodPillChip(
                            mood = mood,
                            selected = mood.id == selectedMood.id,
                            onClick = { onSelectMood(mood) },
                        )
                    }
                }
            }
        }

        // Error banner if offline
        if (errorMessage != null) {
            item {
                GlassSurface(
                    shape = RoundedCornerShape(16.dp),
                    alpha = 0.65f,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = stringResource(R.string.home_offline_tip),
                            style = MaterialTheme.typography.bodySmall,
                            color = SlateSecondary,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(
                            onClick = onRetry,
                            modifier = Modifier.testTag("home_retry_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(stringResource(R.string.home_retry))
                        }
                    }
                }
            }
        }

        // Picked for you horizontal showcase
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.home_made_for_you),
                        style = MaterialTheme.typography.titleLarge,
                        color = PearlPrimary,
                    )
                    Text(
                        text = selectedMood.label,
                        style = MaterialTheme.typography.labelLarge,
                        color = Color(selectedMood.accentHex),
                    )
                }

                if (isLoading && visibleTracks.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(170.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator(
                                color = palette.primary,
                                strokeWidth = 2.5.dp,
                                modifier = Modifier.size(28.dp),
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = stringResource(R.string.home_loading),
                                style = MaterialTheme.typography.bodySmall,
                                color = SlateSecondary,
                            )
                        }
                    }
                } else if (visibleTracks.isNotEmpty()) {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        items(visibleTracks.take(8), key = { "card_${it.id}" }) { track ->
                            FeaturedAlbumCard(
                                track = track,
                                isCurrent = track.id == currentTrackId,
                                isPlaying = isPlaying && track.id == currentTrackId,
                                onClick = { onPlayTrack(track, visibleTracks) },
                            )
                        }
                    }
                }
            }
        }

        // Recently played row
        if (recentlyPlayed.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = stringResource(R.string.home_recently_played),
                        style = MaterialTheme.typography.titleLarge,
                        color = PearlPrimary,
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(recentlyPlayed.take(10), key = { "recent_${it.id}" }) { track ->
                            CompactRecentCard(
                                track = track,
                                isCurrent = track.id == currentTrackId,
                                onClick = { onPlayTrack(track, recentlyPlayed) },
                            )
                        }
                    }
                }
            }
        }

        // On-Device Taste Profile ("Your Gravity")
        item {
            TasteOrbitCard(tasteProfile = tasteProfile)
        }

        // Curated track list
        if (visibleTracks.isNotEmpty()) {
            item {
                Text(
                    text = "${selectedMood.label} Session",
                    style = MaterialTheme.typography.titleLarge,
                    color = PearlPrimary,
                )
            }
            items(visibleTracks.take(12), key = { "row_${it.id}" }) { track ->
                var menuExpanded by remember { mutableStateOf(false) }
                Box {
                    TrackRowItem(
                        track = track,
                        isCurrent = track.id == currentTrackId,
                        isPlaying = isPlaying && track.id == currentTrackId,
                        isFavorite = track.id in favoriteIds,
                        onClick = { onPlayTrack(track, visibleTracks) },
                        onToggleFavorite = { onToggleFavorite(track) },
                        onMoreClick = { menuExpanded = true },
                    )
                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false },
                        containerColor = ElevatedGlass,
                    ) {
                        DropdownMenuItem(
                            text = { Text("Play next", color = PearlPrimary) },
                            leadingIcon = {
                                Icon(Icons.Rounded.QueueMusic, contentDescription = null, tint = palette.primary)
                            },
                            onClick = {
                                menuExpanded = false
                                onPlayNext(track)
                            },
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.player_add_to_playlist), color = PearlPrimary) },
                            leadingIcon = {
                                Icon(Icons.Rounded.LibraryAdd, contentDescription = null, tint = palette.secondary)
                            },
                            onClick = {
                                menuExpanded = false
                                onAddToPlaylistClick(track)
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroBannerCard(
    selectedMood: MoodMix,
    canPlay: Boolean,
    onPlayMix: () -> Unit,
) {
    val accent = Color(selectedMood.accentHex)
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_gravity_hero)
    } else null

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(16f / 9.2f)
            .clip(RoundedCornerShape(28.dp))
            .clickable(enabled = canPlay, onClick = onPlayMix)
            .testTag("home_hero_card"),
    ) {
        AsyncImage(
            model = R.drawable.img_gravity_hero,
            contentDescription = stringResource(R.string.home_hero_title),
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to ObsidianVoid.copy(alpha = 0.25f),
                        0.45f to ObsidianVoid.copy(alpha = 0.42f),
                        1f to ObsidianVoid.copy(alpha = 0.88f),
                    )
                )
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        0f to accent.copy(alpha = 0.22f),
                        0.6f to Color.Transparent,
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(20.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Surface(
                shape = CircleShape,
                color = Color.Black.copy(alpha = 0.36f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f)),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(13.dp),
                    )
                    Text(
                        text = stringResource(R.string.home_hero_badge),
                        style = MaterialTheme.typography.labelSmall,
                        color = PearlPrimary,
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = selectedMood.subtitle,
                    style = MaterialTheme.typography.labelLarge,
                    color = PearlPrimary.copy(alpha = 0.85f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom,
                ) {
                    Text(
                        text = stringResource(R.string.home_hero_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = PearlPrimary,
                        modifier = Modifier.weight(1f),
                        maxLines = 2,
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Button(
                        onClick = onPlayMix,
                        enabled = canPlay,
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = PearlPrimary,
                            contentColor = ObsidianVoid,
                        ),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                        modifier = Modifier.testTag("home_play_mix_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = stringResource(R.string.home_play_featured),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MoodPillChip(
    mood: MoodMix,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val accent = Color(mood.accentHex)
    val bg by animateColorAsState(
        targetValue = if (selected) accent.copy(alpha = 0.24f) else ElevatedGlass.copy(alpha = 0.65f),
        animationSpec = tween(260),
        label = "moodBg",
    )
    val border by animateColorAsState(
        targetValue = if (selected) accent.copy(alpha = 0.7f) else Color.White.copy(alpha = 0.12f),
        animationSpec = tween(260),
        label = "moodBorder",
    )

    Surface(
        shape = CircleShape,
        color = bg,
        border = BorderStroke(1.dp, border),
        modifier = Modifier
            .testTag("mood_chip_${mood.id}")
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(accent)
            )
            Text(
                text = mood.label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) PearlPrimary else SlateSecondary,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun FeaturedAlbumCard(
    track: Track,
    isCurrent: Boolean,
    isPlaying: Boolean,
    onClick: () -> Unit,
) {
    val palette = LocalAmbientPalette.current
    Column(
        modifier = Modifier
            .width(156.dp)
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag("featured_card_${track.id}"),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f),
        ) {
            AlbumArtwork(
                track = track,
                cornerRadius = 18.dp,
                modifier = Modifier.fillMaxSize(),
            )
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(10.dp)
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.56f)),
                contentAlignment = Alignment.Center,
            ) {
                if (isCurrent && isPlaying) {
                    PlayingEqualizerBars(isPlaying = true, tint = palette.primary)
                } else {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        tint = PearlPrimary,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = track.title,
            style = MaterialTheme.typography.titleMedium,
            color = if (isCurrent) palette.primary else PearlPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = track.artist,
            style = MaterialTheme.typography.bodySmall,
            color = SlateSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun CompactRecentCard(
    track: Track,
    isCurrent: Boolean,
    onClick: () -> Unit,
) {
    val palette = LocalAmbientPalette.current
    GlassSurface(
        shape = RoundedCornerShape(16.dp),
        alpha = 0.62f,
        modifier = Modifier
            .width(204.dp)
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AlbumArtwork(
                track = track,
                size = 46.dp,
                cornerRadius = 10.dp,
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = track.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = if (isCurrent) palette.primary else PearlPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = track.artist,
                    style = MaterialTheme.typography.bodySmall,
                    color = SlateSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun TasteOrbitCard(tasteProfile: TasteProfile) {
    val palette = LocalAmbientPalette.current
    GlassSurface(
        shape = RoundedCornerShape(24.dp),
        alpha = 0.72f,
        borderAlpha = 0.18f,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        listOf(
                            palette.primary.copy(alpha = 0.12f),
                            Color.Transparent,
                            palette.secondary.copy(alpha = 0.08f),
                        )
                    )
                )
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.GraphicEq,
                        contentDescription = null,
                        tint = palette.primary,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = stringResource(R.string.home_taste_orbit),
                        style = MaterialTheme.typography.titleLarge,
                        color = PearlPrimary,
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Shield,
                        contentDescription = null,
                        tint = palette.secondary,
                        modifier = Modifier.size(14.dp),
                    )
                    Text(
                        text = "On-Device",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.secondary,
                    )
                }
            }

            if (tasteProfile.totalPlays == 0) {
                Text(
                    text = "Play a few tracks to shape your personal listening gravity — computed strictly on your device with zero tracking.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = SlateSecondary,
                )
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    StatMiniBlock(
                        value = tasteProfile.totalPlays.toString(),
                        label = "PLAYS",
                        modifier = Modifier.weight(1f),
                    )
                    StatMiniBlock(
                        value = "${tasteProfile.listeningMinutes}m",
                        label = "LISTENING",
                        modifier = Modifier.weight(1f),
                    )
                    StatMiniBlock(
                        value = tasteProfile.uniqueArtists.toString(),
                        label = "ARTISTS",
                        modifier = Modifier.weight(1f),
                    )
                }

                if (tasteProfile.topGenres.isNotEmpty()) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        tasteProfile.topGenres.take(3).forEach { (genre, _) ->
                            Surface(
                                shape = CircleShape,
                                color = palette.primary.copy(alpha = 0.16f),
                                border = BorderStroke(1.dp, palette.primary.copy(alpha = 0.35f)),
                            ) {
                                Text(
                                    text = genre,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = PearlPrimary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatMiniBlock(
    value: String,
    label: String,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(Color.White.copy(alpha = 0.05f))
            .padding(vertical = 10.dp, horizontal = 12.dp),
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.headlineMedium,
            color = PearlPrimary,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = SlateSecondary,
        )
    }
}
