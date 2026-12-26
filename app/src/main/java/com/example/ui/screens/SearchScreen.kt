package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.LibraryAdd
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import com.example.R
import com.example.data.model.CuratedMoods
import com.example.data.model.SearchFilter
import com.example.data.model.Track
import com.example.ui.components.GlassSurface
import com.example.ui.components.TrackRowItem
import com.example.ui.theme.ElevatedGlass
import com.example.ui.theme.LocalAmbientPalette
import com.example.ui.theme.PearlPrimary
import com.example.ui.theme.SlateMuted
import com.example.ui.theme.SlateSecondary

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SearchScreen(
    query: String,
    selectedFilter: SearchFilter,
    hidePreviews: Boolean,
    results: List<Track>,
    isSearching: Boolean,
    hasSearched: Boolean,
    errorMessage: String?,
    currentTrackId: String?,
    isPlaying: Boolean,
    favoriteIds: Set<String>,
    contentBottomPadding: Dp,
    onQueryChange: (String) -> Unit,
    onSelectFilter: (SearchFilter) -> Unit,
    onToggleHidePreviews: () -> Unit,
    onSubmitSearch: (String) -> Unit,
    onPlayTrack: (Track, List<Track>) -> Unit,
    onToggleFavorite: (Track) -> Unit,
    onPlayNext: (Track) -> Unit,
    onAddToPlaylistClick: (Track) -> Unit,
    onOpenFullSongClick: (Track) -> Unit,
    onImportAudioClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalAmbientPalette.current
    val keyboard = LocalSoftwareKeyboardController.current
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
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Text(
                text = stringResource(R.string.search_title),
                style = MaterialTheme.typography.headlineLarge,
                color = PearlPrimary,
            )
        }

        // Glass search field
        item {
            OutlinedTextField(
                value = query,
                onValueChange = onQueryChange,
                placeholder = {
                    Text(
                        text = stringResource(R.string.search_placeholder),
                        color = SlateMuted,
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = palette.primary,
                    )
                },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(
                            onClick = { onQueryChange("") },
                            modifier = Modifier.testTag("search_clear_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = stringResource(R.string.search_clear),
                                tint = SlateSecondary,
                            )
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(20.dp),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(
                    onSearch = {
                        keyboard?.hide()
                        onSubmitSearch(query)
                    }
                ),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = ElevatedGlass.copy(alpha = 0.85f),
                    unfocusedContainerColor = ElevatedGlass.copy(alpha = 0.68f),
                    focusedBorderColor = palette.primary.copy(alpha = 0.72f),
                    unfocusedBorderColor = Color.White.copy(alpha = 0.14f),
                    focusedTextColor = PearlPrimary,
                    unfocusedTextColor = PearlPrimary,
                    cursorColor = palette.primary,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("search_input"),
            )
        }

        // Smart search filter pills (All / Lyrics / Soundtracks / Full Tracks)
        item {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(SearchFilter.entries) { filter ->
                    val selected = filter == selectedFilter
                    Surface(
                        shape = CircleShape,
                        color = if (selected) palette.primary.copy(alpha = 0.26f) else ElevatedGlass.copy(alpha = 0.65f),
                        border = BorderStroke(
                            1.dp,
                            if (selected) palette.primary.copy(alpha = 0.72f) else Color.White.copy(alpha = 0.14f),
                        ),
                        modifier = Modifier
                            .testTag("search_filter_${filter.name.lowercase()}")
                            .clickable { onSelectFilter(filter) },
                    ) {
                        Text(
                            text = filter.label,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selected) PearlPrimary else SlateSecondary,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            maxLines = 1,
                        )
                    }
                }
                item {
                    Surface(
                        shape = CircleShape,
                        color = if (hidePreviews) Color(0xFF34D399).copy(alpha = 0.22f) else ElevatedGlass.copy(alpha = 0.65f),
                        border = BorderStroke(
                            1.dp,
                            if (hidePreviews) Color(0xFF34D399).copy(alpha = 0.7f) else Color.White.copy(alpha = 0.14f),
                        ),
                        modifier = Modifier
                            .testTag("search_hide_previews_toggle")
                            .clickable(onClick = onToggleHidePreviews),
                    ) {
                        Text(
                            text = if (hidePreviews) "No Previews ✓" else "Hide 30s Previews",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (hidePreviews) Color(0xFF6EE7B7) else SlateSecondary,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            maxLines = 1,
                        )
                    }
                }
            }
        }

        // Zero-permission local audio import shortcut
        item {
            GlassSurface(
                shape = RoundedCornerShape(18.dp),
                alpha = 0.64f,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("search_import_card")
                    .clickable(onClick = onImportAudioClick),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LibraryAdd,
                        contentDescription = null,
                        tint = palette.secondary,
                        modifier = Modifier.size(22.dp),
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.search_import_local),
                            style = MaterialTheme.typography.titleMedium,
                            color = PearlPrimary,
                        )
                        Text(
                            text = "Play MP3, FLAC, M4A & WAV directly from your phone",
                            style = MaterialTheme.typography.bodySmall,
                            color = SlateSecondary,
                        )
                    }
                }
            }
        }

        if (query.isBlank()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = stringResource(R.string.search_trending),
                        style = MaterialTheme.typography.titleLarge,
                        color = PearlPrimary,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        CuratedMoods.quickSearches.forEach { term ->
                            Surface(
                                shape = CircleShape,
                                color = ElevatedGlass.copy(alpha = 0.72f),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                                modifier = Modifier
                                    .testTag("quick_search_$term")
                                    .clickable {
                                        keyboard?.hide()
                                        onSubmitSearch(term)
                                    },
                            ) {
                                Text(
                                    text = term,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = PearlPrimary,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                                )
                            }
                        }
                    }
                }
            }

            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    AsyncImage(
                        model = R.drawable.img_empty_vinyl,
                        contentDescription = stringResource(R.string.search_empty_title),
                        placeholder = emptyPreview,
                        error = emptyPreview,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(148.dp)
                            .clip(RoundedCornerShape(28.dp)),
                    )
                    Text(
                        text = stringResource(R.string.search_empty_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = PearlPrimary,
                    )
                    Text(
                        text = stringResource(R.string.search_empty_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = SlateSecondary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 24.dp),
                    )
                }
            }
        } else if (isSearching) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(200.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator(color = palette.primary)
                }
            }
        } else if (errorMessage != null) {
            item {
                GlassSurface(
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = errorMessage,
                        style = MaterialTheme.typography.bodyMedium,
                        color = SlateSecondary,
                        modifier = Modifier.padding(18.dp),
                    )
                }
            }
        } else if (hasSearched && results.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(160.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(R.string.search_no_results),
                        style = MaterialTheme.typography.bodyLarge,
                        color = SlateSecondary,
                    )
                }
            }
        } else if (results.isNotEmpty()) {
            item {
                Text(
                    text = stringResource(R.string.search_results_count, results.size),
                    style = MaterialTheme.typography.labelLarge,
                    color = SlateSecondary,
                )
            }
            items(results, key = { "search_${it.id}" }) { track ->
                var menuExpanded by remember { mutableStateOf(false) }
                Box {
                    TrackRowItem(
                        track = track,
                        isCurrent = track.id == currentTrackId,
                        isPlaying = isPlaying && track.id == currentTrackId,
                        isFavorite = track.id in favoriteIds,
                        onClick = { onPlayTrack(track, results) },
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
                        if (track.isPreviewOnly) {
                            DropdownMenuItem(
                                text = { Text("Open full song", color = PearlPrimary) },
                                leadingIcon = {
                                    Icon(
                                        Icons.AutoMirrored.Rounded.OpenInNew,
                                        contentDescription = null,
                                        tint = palette.tertiary,
                                    )
                                },
                                onClick = {
                                    menuExpanded = false
                                    onOpenFullSongClick(track)
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}
