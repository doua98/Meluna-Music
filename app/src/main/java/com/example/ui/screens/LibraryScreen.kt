package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.ui.platform.LocalContext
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.LibraryAdd
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.FormatQuote
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.LyricMoment
import com.example.data.model.Playlist
import com.example.data.model.Track
import com.example.ui.components.AlbumArtwork
import com.example.ui.components.GlassSurface
import com.example.ui.components.TrackRowItem
import com.example.ui.components.formatDuration
import com.example.ui.components.gradientForKey
import com.example.ui.theme.ElevatedGlass
import com.example.ui.theme.LocalAmbientPalette
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.PearlPrimary
import com.example.ui.theme.SlateMuted
import com.example.ui.theme.SlateSecondary

private enum class LibraryCollectionView {
    LIKED,
    LOCAL,
}

private enum class CollectionSort(val label: String) {
    NEWEST("Newest"),
    TITLE("Title"),
    ARTIST("Artist"),
    LONGEST("Longest"),
}

@Composable
fun LibraryScreen(
    favoriteTracks: List<Track>,
    localTracks: List<Track>,
    playlists: List<Playlist>,
    lyricMoments: List<LyricMoment>,
    selectedPlaylistId: Long?,
    currentTrackId: String?,
    isPlaying: Boolean,
    favoriteIds: Set<String>,
    contentBottomPadding: Dp,
    onOpenPlaylist: (Long?) -> Unit,
    onCreatePlaylist: (String, String) -> Unit,
    onDeletePlaylist: (Long) -> Unit,
    onRemoveFromPlaylist: (Long, String) -> Unit,
    onPlayTrack: (Track, List<Track>) -> Unit,
    onPlayMoment: (LyricMoment) -> Unit,
    onDeleteMoment: (Long) -> Unit,
    onShuffleQueue: (List<Track>) -> Unit,
    onToggleFavorite: (Track) -> Unit,
    onPlayNext: (Track) -> Unit,
    onAddToPlaylistClick: (Track) -> Unit,
    onImportAudioClick: () -> Unit,
    onRemoveLocalTrack: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalAmbientPalette.current
    val context = LocalContext.current
    var showCreateDialog by remember { mutableStateOf(false) }
    var activeCollection by remember { mutableStateOf<LibraryCollectionView?>(null) }

    val openPlaylist = playlists.firstOrNull { it.id == selectedPlaylistId }

    // Support system back gesture for nested Library views
    if (openPlaylist != null) {
        BackHandler { onOpenPlaylist(null) }
        CollectionDetailView(
            title = openPlaylist.name,
            subtitle = openPlaylist.description.ifBlank { stringResource(R.string.library_tracks_count, openPlaylist.tracks.size) },
            tracks = openPlaylist.tracks,
            currentTrackId = currentTrackId,
            isPlaying = isPlaying,
            favoriteIds = favoriteIds,
            contentBottomPadding = contentBottomPadding,
            onBack = { onOpenPlaylist(null) },
            onDeleteCollection = { onDeletePlaylist(openPlaylist.id) },
            onPlayAll = { if (openPlaylist.tracks.isNotEmpty()) onPlayTrack(openPlaylist.tracks.first(), openPlaylist.tracks) },
            onShuffle = { onShuffleQueue(openPlaylist.tracks) },
            onPlayTrack = { track -> onPlayTrack(track, openPlaylist.tracks) },
            onToggleFavorite = onToggleFavorite,
            onPlayNext = onPlayNext,
            onRemoveTrack = { track -> onRemoveFromPlaylist(openPlaylist.id, track.id) },
            onAddToPlaylistClick = onAddToPlaylistClick,
            modifier = modifier,
        )
        return
    }

    if (activeCollection != null) {
        BackHandler { activeCollection = null }
        val isLiked = activeCollection == LibraryCollectionView.LIKED
        val tracks = if (isLiked) favoriteTracks else localTracks
        CollectionDetailView(
            title = stringResource(if (isLiked) R.string.library_liked_songs else R.string.library_imported_audio),
            subtitle = stringResource(R.string.library_tracks_count, tracks.size),
            tracks = tracks,
            currentTrackId = currentTrackId,
            isPlaying = isPlaying,
            favoriteIds = favoriteIds,
            contentBottomPadding = contentBottomPadding,
            onBack = { activeCollection = null },
            onDeleteCollection = null,
            onPlayAll = { if (tracks.isNotEmpty()) onPlayTrack(tracks.first(), tracks) },
            onShuffle = { onShuffleQueue(tracks) },
            onPlayTrack = { track -> onPlayTrack(track, tracks) },
            onToggleFavorite = onToggleFavorite,
            onPlayNext = onPlayNext,
            onRemoveTrack = if (isLiked) null else { track -> onRemoveLocalTrack(track.id) },
            onAddToPlaylistClick = onAddToPlaylistClick,
            onExtraAction = if (!isLiked) onImportAudioClick else null,
            extraActionLabel = if (!isLiked) stringResource(R.string.library_import_device) else null,
            modifier = modifier,
        )
        return
    }

    val emptyPreview = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_empty_vinyl)
    } else null

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 12.dp,
            bottom = contentBottomPadding,
        ),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.library_title),
                    style = MaterialTheme.typography.headlineLarge,
                    color = PearlPrimary,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    IconButton(
                        onClick = onImportAudioClick,
                        modifier = Modifier.testTag("library_import_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FolderOpen,
                            contentDescription = stringResource(R.string.library_import_device),
                            tint = palette.secondary,
                        )
                    }
                    IconButton(
                        onClick = { showCreateDialog = true },
                        modifier = Modifier.testTag("library_create_playlist_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = stringResource(R.string.library_new_playlist),
                            tint = palette.primary,
                        )
                    }
                }
            }
        }

        // Privacy pill
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Shield,
                    contentDescription = null,
                    tint = palette.secondary,
                    modifier = Modifier.size(14.dp),
                )
                Text(
                    text = stringResource(R.string.library_privacy_badge),
                    style = MaterialTheme.typography.labelMedium,
                    color = SlateSecondary,
                )
            }
        }

        // Smart collection cards (Liked + Local)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                SmartCollectionCard(
                    title = stringResource(R.string.library_liked_songs),
                    countLabel = stringResource(R.string.library_tracks_count, favoriteTracks.size),
                    icon = Icons.Rounded.Favorite,
                    accent = palette.tertiary,
                    secondary = palette.primary,
                    onClick = { activeCollection = LibraryCollectionView.LIKED },
                    testTag = "library_liked_card",
                    modifier = Modifier.weight(1f),
                )
                SmartCollectionCard(
                    title = stringResource(R.string.library_imported_audio),
                    countLabel = stringResource(R.string.library_tracks_count, localTracks.size),
                    icon = Icons.Rounded.GraphicEq,
                    accent = palette.secondary,
                    secondary = palette.primary,
                    onClick = { activeCollection = LibraryCollectionView.LOCAL },
                    testTag = "library_local_card",
                    modifier = Modifier.weight(1f),
                )
            }
        }

        // Saved Lyric Moments shelf
        if (lyricMoments.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FormatQuote,
                            contentDescription = null,
                            tint = palette.primary,
                            modifier = Modifier.size(20.dp),
                        )
                        Text(
                            text = stringResource(R.string.library_lyric_moments),
                            style = MaterialTheme.typography.titleLarge,
                            color = PearlPrimary,
                        )
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(lyricMoments, key = { "moment_${it.id}" }) { moment ->
                            GlassSurface(
                                shape = RoundedCornerShape(20.dp),
                                alpha = 0.72f,
                                borderAlpha = 0.2f,
                                modifier = Modifier
                                    .width(248.dp)
                                    .clickable { onPlayMoment(moment) },
                            ) {
                                Column(
                                    modifier = Modifier
                                        .background(
                                            Brush.linearGradient(
                                                gradientForKey(
                                                    moment.trackId,
                                                    palette.primary.copy(alpha = 0.35f),
                                                    palette.secondary.copy(alpha = 0.22f),
                                                    palette.tertiary.copy(alpha = 0.25f),
                                                )
                                            )
                                        )
                                        .padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Text(
                                        text = "\"${moment.lyricText}\"",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = PearlPrimary,
                                        maxLines = 3,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = moment.trackTitle,
                                                style = MaterialTheme.typography.labelLarge,
                                                color = PearlPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            Text(
                                                text = "${moment.artist} · ${formatDuration(moment.timestampMs)}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = SlateSecondary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                        Row {
                                            IconButton(
                                                onClick = {
                                                    val share = Intent(Intent.ACTION_SEND).apply {
                                                        type = "text/plain"
                                                        putExtra(
                                                            Intent.EXTRA_TEXT,
                                                            "\"${moment.lyricText}\"\n— ${moment.trackTitle} by ${moment.artist}",
                                                        )
                                                    }
                                                    context.startActivity(Intent.createChooser(share, "Share Lyric Moment"))
                                                },
                                            ) {
                                                Icon(
                                                    Icons.Rounded.Share,
                                                    contentDescription = "Share",
                                                    tint = PearlPrimary.copy(alpha = 0.85f),
                                                    modifier = Modifier.size(18.dp),
                                                )
                                            }
                                            IconButton(onClick = { onDeleteMoment(moment.id) }) {
                                                Icon(
                                                    Icons.Rounded.DeleteOutline,
                                                    contentDescription = "Delete",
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
        }

        // Playlists header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.library_playlists),
                    style = MaterialTheme.typography.titleLarge,
                    color = PearlPrimary,
                )
                TextButton(
                    onClick = { showCreateDialog = true },
                    modifier = Modifier.testTag("library_new_playlist_text"),
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(stringResource(R.string.library_new_playlist))
                }
            }
        }

        if (playlists.isEmpty()) {
            item {
                GlassSurface(
                    shape = RoundedCornerShape(24.dp),
                    alpha = 0.62f,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        AsyncImage(
                            model = R.drawable.img_empty_vinyl,
                            contentDescription = stringResource(R.string.library_empty_title),
                            placeholder = emptyPreview,
                            error = emptyPreview,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(116.dp)
                                .clip(RoundedCornerShape(24.dp)),
                        )
                        Text(
                            text = stringResource(R.string.library_empty_title),
                            style = MaterialTheme.typography.titleLarge,
                            color = PearlPrimary,
                        )
                        Text(
                            text = stringResource(R.string.library_empty_subtitle),
                            style = MaterialTheme.typography.bodyMedium,
                            color = SlateSecondary,
                            textAlign = TextAlign.Center,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = { showCreateDialog = true },
                                shape = CircleShape,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = palette.primary,
                                    contentColor = ObsidianVoid,
                                ),
                            ) {
                                Text(stringResource(R.string.library_new_playlist), fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = onImportAudioClick,
                                shape = CircleShape,
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f)),
                            ) {
                                Text(stringResource(R.string.library_import_device), color = PearlPrimary)
                            }
                        }
                    }
                }
            }
        } else {
            items(playlists.chunked(2), key = { pair -> pair.joinToString("_") { it.id.toString() } }) { rowPlaylists ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    rowPlaylists.forEach { playlist ->
                        PlaylistGridCard(
                            playlist = playlist,
                            onClick = { onOpenPlaylist(playlist.id) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                    if (rowPlaylists.size == 1) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        CreatePlaylistDialog(
            onDismiss = { showCreateDialog = false },
            onCreate = { name, desc ->
                onCreatePlaylist(name, desc)
                showCreateDialog = false
            },
        )
    }
}

@Composable
private fun SmartCollectionCard(
    title: String,
    countLabel: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accent: Color,
    secondary: Color,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
) {
    GlassSurface(
        shape = RoundedCornerShape(22.dp),
        alpha = 0.72f,
        modifier = modifier
            .testTag(testTag)
            .clickable(onClick = onClick),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        listOf(accent.copy(alpha = 0.24f), secondary.copy(alpha = 0.08f))
                    )
                )
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.22f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(20.dp),
                )
            }
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = PearlPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = countLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = SlateSecondary,
                )
            }
        }
    }
}

@Composable
private fun PlaylistGridCard(
    playlist: Playlist,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalAmbientPalette.current
    val coverTrack = playlist.tracks.firstOrNull()
    val colors = gradientForKey(playlist.name, palette.primary, palette.secondary, palette.tertiary)

    GlassSurface(
        shape = RoundedCornerShape(20.dp),
        alpha = 0.65f,
        modifier = modifier
            .testTag("playlist_card_${playlist.id}")
            .clickable(onClick = onClick),
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Brush.linearGradient(colors)),
                contentAlignment = Alignment.Center,
            ) {
                if (coverTrack?.artworkUrl != null) {
                    AlbumArtwork(
                        track = coverTrack,
                        cornerRadius = 14.dp,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.QueueMusic,
                        contentDescription = null,
                        tint = PearlPrimary.copy(alpha = 0.85f),
                        modifier = Modifier.size(40.dp),
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = playlist.name,
                style = MaterialTheme.typography.titleMedium,
                color = PearlPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = stringResource(R.string.library_tracks_count, playlist.tracks.size),
                style = MaterialTheme.typography.bodySmall,
                color = SlateSecondary,
            )
        }
    }
}

@Composable
private fun CollectionDetailView(
    title: String,
    subtitle: String,
    tracks: List<Track>,
    currentTrackId: String?,
    isPlaying: Boolean,
    favoriteIds: Set<String>,
    contentBottomPadding: Dp,
    onBack: () -> Unit,
    onDeleteCollection: (() -> Unit)?,
    onPlayAll: () -> Unit,
    onShuffle: () -> Unit,
    onPlayTrack: (Track) -> Unit,
    onToggleFavorite: (Track) -> Unit,
    onPlayNext: (Track) -> Unit,
    onRemoveTrack: ((Track) -> Unit)?,
    onAddToPlaylistClick: (Track) -> Unit,
    onExtraAction: (() -> Unit)? = null,
    extraActionLabel: String? = null,
    modifier: Modifier = Modifier,
) {
    val palette = LocalAmbientPalette.current
    var filterQuery by remember { mutableStateOf("") }
    var sortMode by remember { mutableStateOf(CollectionSort.NEWEST) }

    val displayedTracks = remember(tracks, filterQuery, sortMode) {
        val q = filterQuery.trim().lowercase()
        val matched = if (q.isEmpty()) tracks else tracks.filter {
            it.title.lowercase().contains(q) ||
                it.artist.lowercase().contains(q) ||
                it.album.lowercase().contains(q)
        }
        when (sortMode) {
            CollectionSort.NEWEST -> matched
            CollectionSort.TITLE -> matched.sortedBy { it.title.lowercase() }
            CollectionSort.ARTIST -> matched.sortedBy { it.artist.lowercase() }
            CollectionSort.LONGEST -> matched.sortedByDescending { it.durationMs }
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 8.dp,
            bottom = contentBottomPadding,
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("collection_back_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = PearlPrimary,
                    )
                }
                if (onDeleteCollection != null) {
                    IconButton(
                        onClick = onDeleteCollection,
                        modifier = Modifier.testTag("collection_delete_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = stringResource(R.string.library_delete),
                            tint = SlateSecondary,
                        )
                    }
                }
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineLarge,
                    color = PearlPrimary,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = SlateSecondary,
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = onPlayAll,
                        enabled = displayedTracks.isNotEmpty(),
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.primary,
                            contentColor = ObsidianVoid,
                        ),
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.library_play_all), fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = onShuffle,
                        enabled = displayedTracks.isNotEmpty(),
                        shape = CircleShape,
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f)),
                    ) {
                        Icon(Icons.Rounded.Shuffle, contentDescription = null, tint = PearlPrimary, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.library_shuffle_all), color = PearlPrimary)
                    }
                    if (onExtraAction != null && extraActionLabel != null) {
                        OutlinedButton(
                            onClick = onExtraAction,
                            shape = CircleShape,
                            border = BorderStroke(1.dp, palette.secondary.copy(alpha = 0.5f)),
                        ) {
                            Text(extraActionLabel, color = palette.secondary)
                        }
                    }
                }
            }
        }

        if (tracks.size > 1) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = filterQuery,
                        onValueChange = { filterQuery = it },
                        placeholder = { Text("Filter songs, artists, albums…", color = SlateMuted) },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = palette.primary) },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = ElevatedGlass.copy(alpha = 0.78f),
                            unfocusedContainerColor = ElevatedGlass.copy(alpha = 0.56f),
                            focusedBorderColor = palette.primary.copy(alpha = 0.7f),
                            unfocusedBorderColor = Color.White.copy(alpha = 0.12f),
                            focusedTextColor = PearlPrimary,
                            unfocusedTextColor = PearlPrimary,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("collection_filter_input"),
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(CollectionSort.entries) { option ->
                            val selected = option == sortMode
                            Surface(
                                shape = CircleShape,
                                color = if (selected) palette.primary.copy(alpha = 0.24f) else ElevatedGlass.copy(alpha = 0.6f),
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) palette.primary.copy(alpha = 0.68f) else Color.White.copy(alpha = 0.12f),
                                ),
                                modifier = Modifier.clickable { sortMode = option },
                            ) {
                                Text(
                                    text = option.label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) PearlPrimary else SlateSecondary,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                )
                            }
                        }
                    }
                }
            }
        }

        if (displayedTracks.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(160.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = if (filterQuery.isNotBlank()) "No matching tracks." else "No tracks added yet.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = SlateSecondary,
                    )
                }
            }
        } else {
            items(displayedTracks, key = { "col_${it.id}" }) { track ->
                var menuExpanded by remember { mutableStateOf(false) }
                Box {
                    TrackRowItem(
                        track = track,
                        isCurrent = track.id == currentTrackId,
                        isPlaying = isPlaying && track.id == currentTrackId,
                        isFavorite = track.id in favoriteIds,
                        onClick = { onPlayTrack(track) },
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
                            leadingIcon = { Icon(Icons.Rounded.QueueMusic, contentDescription = null, tint = palette.primary) },
                            onClick = {
                                menuExpanded = false
                                onPlayNext(track)
                            },
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.player_add_to_playlist), color = PearlPrimary) },
                            leadingIcon = { Icon(Icons.Rounded.LibraryAdd, contentDescription = null, tint = palette.secondary) },
                            onClick = {
                                menuExpanded = false
                                onAddToPlaylistClick(track)
                            },
                        )
                        if (onRemoveTrack != null) {
                            DropdownMenuItem(
                                text = { Text("Remove", color = PearlPrimary) },
                                leadingIcon = { Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = SlateSecondary) },
                                onClick = {
                                    menuExpanded = false
                                    onRemoveTrack(track)
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CreatePlaylistDialog(
    onDismiss: () -> Unit,
    onCreate: (String, String) -> Unit,
) {
    val palette = LocalAmbientPalette.current
    var name by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ElevatedGlass,
        title = {
            Text(
                text = stringResource(R.string.library_create_playlist_title),
                color = PearlPrimary,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(stringResource(R.string.library_playlist_name_hint)) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = palette.primary,
                        unfocusedBorderColor = Color.White.copy(alpha = 0.2f),
                        focusedTextColor = PearlPrimary,
                        unfocusedTextColor = PearlPrimary,
                        focusedLabelColor = palette.primary,
                        unfocusedLabelColor = SlateMuted,
                    ),
                    modifier = Modifier.testTag("playlist_name_input"),
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text(stringResource(R.string.library_playlist_desc_hint)) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = palette.primary,
                        unfocusedBorderColor = Color.White.copy(alpha = 0.2f),
                        focusedTextColor = PearlPrimary,
                        unfocusedTextColor = PearlPrimary,
                        focusedLabelColor = palette.primary,
                        unfocusedLabelColor = SlateMuted,
                    ),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onCreate(name, description) },
                enabled = name.isNotBlank(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.primary,
                    contentColor = ObsidianVoid,
                ),
                modifier = Modifier.testTag("playlist_confirm_create"),
            ) {
                Text(stringResource(R.string.library_create), fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.library_cancel), color = SlateSecondary)
            }
        },
    )
}
