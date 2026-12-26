package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AppDestination
import com.example.player.PlaybackState
import com.example.ui.theme.LocalAmbientPalette
import com.example.ui.theme.PearlPrimary
import com.example.ui.theme.SlateSecondary

/**
 * Floating glassmorphic mini-player + floating pill bottom navigation bar
 * modeled after Gravity Music's calm Apple Music-inspired aesthetic.
 */
@Composable
fun FloatingBottomDock(
    playbackState: PlaybackState,
    currentDestination: AppDestination,
    onSelectDestination: (AppDestination) -> Unit,
    onExpandPlayer: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSkipNext: () -> Unit,
    showBottomNav: Boolean = true,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        val track = playbackState.currentTrack
        AnimatedVisibility(
            visible = track != null,
            enter = slideInVertically { it / 2 } + fadeIn(),
            exit = slideOutVertically { it / 2 } + fadeOut(),
        ) {
            if (track != null) {
                val palette = LocalAmbientPalette.current
                val progress = if (playbackState.durationMs > 0L) {
                    (playbackState.positionMs.toFloat() / playbackState.durationMs.toFloat()).coerceIn(0f, 1f)
                } else 0f

                GlassSurface(
                    shape = RoundedCornerShape(22.dp),
                    alpha = 0.84f,
                    borderAlpha = 0.22f,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("mini_player_card")
                        .clickable(onClick = onExpandPlayer),
                ) {
                    Column {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 10.dp, end = 6.dp, top = 8.dp, bottom = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            AlbumArtwork(
                                track = track,
                                size = 46.dp,
                                cornerRadius = 12.dp,
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = track.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = PearlPrimary,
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

                            if (playbackState.isBuffering) {
                                Box(
                                    modifier = Modifier.size(48.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(20.dp),
                                        strokeWidth = 2.dp,
                                        color = palette.primary,
                                    )
                                }
                            } else {
                                IconButton(
                                    onClick = onTogglePlayPause,
                                    modifier = Modifier.testTag("mini_player_play_pause"),
                                ) {
                                    Icon(
                                        imageVector = if (playbackState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                        contentDescription = stringResource(R.string.player_play_pause),
                                        tint = PearlPrimary,
                                        modifier = Modifier.size(26.dp),
                                    )
                                }
                            }

                            IconButton(
                                onClick = onSkipNext,
                                modifier = Modifier.testTag("mini_player_next"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.SkipNext,
                                    contentDescription = stringResource(R.string.player_next),
                                    tint = PearlPrimary,
                                    modifier = Modifier.size(24.dp),
                                )
                            }
                        }

                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(2.5.dp),
                            color = palette.primary,
                            trackColor = Color.White.copy(alpha = 0.08f),
                        )
                    }
                }
            }
        }

        if (showBottomNav) {
            GlassSurface(
                shape = CircleShape,
                alpha = 0.86f,
                borderAlpha = 0.18f,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    FloatingNavItem(
                        label = stringResource(R.string.nav_home),
                        selected = currentDestination == AppDestination.HOME,
                        selectedIcon = Icons.Rounded.Home,
                        unselectedIcon = Icons.Outlined.Home,
                        onClick = { onSelectDestination(AppDestination.HOME) },
                        testTag = "nav_home",
                        modifier = Modifier.weight(1f),
                    )
                    FloatingNavItem(
                        label = stringResource(R.string.nav_search),
                        selected = currentDestination == AppDestination.SEARCH,
                        selectedIcon = Icons.Rounded.Search,
                        unselectedIcon = Icons.Outlined.Search,
                        onClick = { onSelectDestination(AppDestination.SEARCH) },
                        testTag = "nav_search",
                        modifier = Modifier.weight(1f),
                    )
                    FloatingNavItem(
                        label = stringResource(R.string.nav_library),
                        selected = currentDestination == AppDestination.LIBRARY,
                        selectedIcon = Icons.Rounded.LibraryMusic,
                        unselectedIcon = Icons.Outlined.LibraryMusic,
                        onClick = { onSelectDestination(AppDestination.LIBRARY) },
                        testTag = "nav_library",
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun FloatingNavItem(
    label: String,
    selected: Boolean,
    selectedIcon: androidx.compose.ui.graphics.vector.ImageVector,
    unselectedIcon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
) {
    val palette = LocalAmbientPalette.current
    Box(
        modifier = modifier
            .height(48.dp)
            .clip(CircleShape)
            .background(if (selected) palette.primary.copy(alpha = 0.22f) else Color.Transparent)
            .testTag(testTag)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.padding(horizontal = 12.dp),
        ) {
            Icon(
                imageVector = if (selected) selectedIcon else unselectedIcon,
                contentDescription = label,
                tint = if (selected) PearlPrimary else SlateSecondary,
                modifier = Modifier.size(21.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) PearlPrimary else SlateSecondary,
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}
