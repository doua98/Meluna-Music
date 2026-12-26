package com.example.ui.components

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.Track
import com.example.ui.theme.ElevatedGlass
import com.example.ui.theme.LocalAmbientPalette
import com.example.ui.theme.PearlPrimary
import com.example.ui.theme.SlateSecondary
import java.net.URLEncoder

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FullSongHandoffSheet(
    track: Track,
    onDismiss: () -> Unit,
    onFindOpenFullVersions: (String) -> Unit,
) {
    val context = LocalContext.current
    val palette = LocalAmbientPalette.current
    val encodedQuery = URLEncoder.encode("${track.title} ${track.artist}", "UTF-8")

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = ElevatedGlass,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                AlbumArtwork(track = track, size = 56.dp, cornerRadius = 14.dp)
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Open Full Song",
                        style = MaterialTheme.typography.titleLarge,
                        color = PearlPrimary,
                    )
                    Text(
                        text = "${track.title} · ${track.artist}",
                        style = MaterialTheme.typography.bodySmall,
                        color = SlateSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Text(
                text = "Licensed releases stream as 30s previews here. Launch the full song on your music service — or find open full-length versions right inside Gravity Music.",
                style = MaterialTheme.typography.bodySmall,
                color = SlateSecondary,
            )

            Spacer(modifier = Modifier.height(2.dp))

            HandoffRow(
                label = "YouTube Music",
                subtitle = "Play full song & official audio",
                icon = Icons.Rounded.PlayCircle,
                accent = Color(0xFFFF4E45),
                testTag = "handoff_yt_music",
                onClick = {
                    openUrl(context, "https://music.youtube.com/search?q=$encodedQuery")
                    onDismiss()
                },
            )
            HandoffRow(
                label = "YouTube",
                subtitle = "Official video, OST & live versions",
                icon = Icons.Rounded.PlayCircle,
                accent = Color(0xFFFF6B6B),
                testTag = "handoff_youtube",
                onClick = {
                    openUrl(context, "https://www.youtube.com/results?search_query=$encodedQuery")
                    onDismiss()
                },
            )
            HandoffRow(
                label = "Spotify",
                subtitle = "Stream full track on Spotify",
                icon = Icons.Rounded.GraphicEq,
                accent = Color(0xFF1DB954),
                testTag = "handoff_spotify",
                onClick = {
                    openUrl(context, "https://open.spotify.com/search/$encodedQuery")
                    onDismiss()
                },
            )
            HandoffRow(
                label = "Apple Music",
                subtitle = "Open full track & album",
                icon = Icons.Rounded.MusicNote,
                accent = Color(0xFFFA586A),
                testTag = "handoff_apple_music",
                onClick = {
                    openUrl(context, "https://music.apple.com/search?term=$encodedQuery")
                    onDismiss()
                },
            )
            HandoffRow(
                label = "Find Open Full-Length Versions",
                subtitle = "Search Audius & Internet Archive inside this app",
                icon = Icons.Rounded.Search,
                accent = palette.secondary,
                testTag = "handoff_open_full",
                onClick = {
                    onFindOpenFullVersions(track.title)
                    onDismiss()
                },
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Lyrics,
                    contentDescription = null,
                    tint = palette.primary,
                    modifier = Modifier.size(14.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Synced lyrics & Sonic Lab stay ready right here",
                    style = MaterialTheme.typography.labelSmall,
                    color = SlateSecondary,
                )
            }
        }
    }
}

@Composable
private fun HandoffRow(
    label: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    testTag: String,
    onClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color.White.copy(alpha = 0.06f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.1f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(20.dp),
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = PearlPrimary,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = SlateSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                contentDescription = null,
                tint = SlateSecondary,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

private fun openUrl(context: Context, url: String) {
    runCatching {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }
}
