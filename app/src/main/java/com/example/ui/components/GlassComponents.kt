package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.data.model.Track
import com.example.ui.theme.ElevatedGlass
import com.example.ui.theme.HairlineGlass
import com.example.ui.theme.HairlineSubtle
import com.example.ui.theme.LocalAmbientPalette
import com.example.ui.theme.PearlPrimary
import com.example.ui.theme.SlateSecondary
import kotlin.math.abs

@Composable
fun GlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(22.dp),
    alpha: Float = 0.68f,
    borderAlpha: Float = 0.14f,
    content: @Composable () -> Unit,
) {
    Surface(
        modifier = modifier,
        shape = shape,
        color = ElevatedGlass.copy(alpha = alpha),
        border = BorderStroke(
            width = 1.dp,
            brush = Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = borderAlpha * 1.4f),
                    Color.White.copy(alpha = borderAlpha * 0.45f),
                )
            ),
        ),
        content = content,
    )
}

@Composable
fun AlbumArtwork(
    track: Track?,
    size: Dp? = null,
    cornerRadius: Dp = 14.dp,
    modifier: Modifier = Modifier,
) {
    val palette = LocalAmbientPalette.current
    val shape = RoundedCornerShape(cornerRadius)
    val sizedModifier = if (size != null) modifier.size(size) else modifier
    val gradientColors = if (track != null) {
        gradientForKey(track.id, palette.primary, palette.secondary, palette.tertiary)
    } else {
        listOf(palette.primary.copy(alpha = 0.45f), palette.secondary.copy(alpha = 0.3f))
    }

    Box(
        modifier = sizedModifier
            .clip(shape)
            .background(Brush.linearGradient(gradientColors))
            .border(width = 0.8.dp, color = HairlineSubtle, shape = shape),
        contentAlignment = Alignment.Center,
    ) {
        if (!track?.artworkUrl.isNullOrBlank()) {
            AsyncImage(
                model = ImageRequest.Builder(LocalContext.current)
                    .data(track?.artworkUrl)
                    .crossfade(true)
                    .build(),
                contentDescription = track?.album ?: "Album artwork",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Icon(
                imageVector = if (track?.isLocal == true) Icons.Rounded.GraphicEq else Icons.Rounded.MusicNote,
                contentDescription = null,
                tint = PearlPrimary.copy(alpha = 0.85f),
                modifier = Modifier.size(if (size != null) size * 0.42f else 28.dp),
            )
        }
    }
}

fun gradientForKey(
    key: String,
    primary: Color,
    secondary: Color,
    tertiary: Color,
): List<Color> {
    return when (abs(key.hashCode()) % 4) {
        0 -> listOf(primary.copy(alpha = 0.72f), secondary.copy(alpha = 0.46f))
        1 -> listOf(secondary.copy(alpha = 0.72f), tertiary.copy(alpha = 0.46f))
        2 -> listOf(tertiary.copy(alpha = 0.68f), primary.copy(alpha = 0.48f))
        else -> listOf(Color(0xFF4F46E5).copy(alpha = 0.75f), secondary.copy(alpha = 0.45f))
    }
}

@Composable
fun PlayingEqualizerBars(
    isPlaying: Boolean,
    tint: Color = LocalAmbientPalette.current.primary,
    modifier: Modifier = Modifier,
) {
    val transition = rememberInfiniteTransition(label = "eq")
    val bar1 by transition.animateFloat(
        initialValue = 0.25f,
        targetValue = 0.95f,
        animationSpec = infiniteRepeatable(tween(460, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "b1",
    )
    val bar2 by transition.animateFloat(
        initialValue = 0.85f,
        targetValue = 0.28f,
        animationSpec = infiniteRepeatable(tween(580, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "b2",
    )
    val bar3 by transition.animateFloat(
        initialValue = 0.35f,
        targetValue = 0.88f,
        animationSpec = infiniteRepeatable(tween(510, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "b3",
    )

    Row(
        modifier = modifier.height(16.dp),
        horizontalArrangement = Arrangement.spacedBy(2.5.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        val heights = if (isPlaying) listOf(bar1, bar2, bar3) else listOf(0.35f, 0.55f, 0.35f)
        heights.forEach { fraction ->
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height((15f * fraction).dp)
                    .clip(CircleShape)
                    .background(tint)
            )
        }
    }
}

@Composable
fun TrackRowItem(
    track: Track,
    isCurrent: Boolean,
    isPlaying: Boolean,
    isFavorite: Boolean,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    onMoreClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val palette = LocalAmbientPalette.current
    val rowBg = if (isCurrent) palette.primary.copy(alpha = 0.14f) else Color.Transparent

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(rowBg)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(contentAlignment = Alignment.Center) {
            AlbumArtwork(
                track = track,
                size = 54.dp,
                cornerRadius = 12.dp,
            )
            if (isCurrent) {
                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.Black.copy(alpha = 0.42f)),
                    contentAlignment = Alignment.Center,
                ) {
                    PlayingEqualizerBars(isPlaying = isPlaying, tint = PearlPrimary)
                }
            }
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = track.title,
                style = MaterialTheme.typography.titleMedium,
                color = if (isCurrent) palette.primary else PearlPrimary,
                fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                when {
                    track.isLocal -> MiniBadge("LOCAL", palette.secondary)
                    !track.isPreviewOnly -> MiniBadge("FULL", Color(0xFF34D399))
                    else -> MiniBadge("PREVIEW", palette.tertiary)
                }
                if (track.isSoundtrack) {
                    MiniBadge("OST", palette.primary)
                }
                Text(
                    text = if (track.durationMs > 0L) {
                        "${track.artist} · ${formatDuration(track.durationMs)}"
                    } else {
                        track.artist
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = SlateSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (!track.matchedLyricSnippet.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = "“${track.matchedLyricSnippet}”",
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontStyle = androidx.compose.ui.text.font.FontStyle.Italic,
                    ),
                    color = palette.primary.copy(alpha = 0.92f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        IconButton(
            onClick = onToggleFavorite,
            modifier = Modifier.testTag("track_like_${track.id}"),
        ) {
            Icon(
                imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                contentDescription = stringResource(R.string.player_like),
                tint = if (isFavorite) palette.tertiary else SlateSecondary,
                modifier = Modifier.size(20.dp),
            )
        }

        if (onMoreClick != null) {
            IconButton(
                onClick = onMoreClick,
                modifier = Modifier.testTag("track_more_${track.id}"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.MoreVert,
                    contentDescription = "More options",
                    tint = SlateSecondary,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

@Composable
private fun MiniBadge(
    label: String,
    accent: Color,
) {
    Surface(
        color = accent.copy(alpha = 0.2f),
        shape = RoundedCornerShape(4.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = accent,
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
            maxLines = 1,
        )
    }
}

fun formatDuration(ms: Long): String {
    val totalSeconds = (ms / 1_000L).coerceAtLeast(0L)
    val minutes = totalSeconds / 60L
    val seconds = totalSeconds % 60L
    return "%d:%02d".format(minutes, seconds)
}

val GlassBorderStroke = BorderStroke(1.dp, HairlineGlass)
