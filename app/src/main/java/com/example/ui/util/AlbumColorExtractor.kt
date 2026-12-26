package com.example.ui.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color as AndroidColor
import android.media.MediaMetadataRetriever
import android.net.Uri
import androidx.compose.ui.graphics.Color
import androidx.core.graphics.drawable.toBitmap
import coil.ImageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import com.example.data.model.Track
import com.example.ui.theme.AmbientPalette
import com.example.ui.theme.AuroraCyan
import com.example.ui.theme.AuroraRose
import com.example.ui.theme.AuroraViolet
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.abs

object AlbumColorExtractor {
    private val cache = mutableMapOf<String, AmbientPalette>()

    suspend fun extractForTrack(context: Context, track: Track): AmbientPalette {
        cache[track.id]?.let { return it }
        return withContext(Dispatchers.IO) {
            val bitmap: Bitmap? = if (track.isLocal) {
                loadEmbeddedArt(context, track.audioUri)
            } else if (!track.artworkUrl.isNullOrBlank()) {
                loadRemoteBitmap(context, track.artworkUrl)
            } else {
                null
            }

            val palette = if (bitmap != null) {
                extractPalette(bitmap)
            } else {
                fallbackPaletteForId(track.id)
            }
            cache[track.id] = palette
            palette
        }
    }

    private suspend fun loadRemoteBitmap(context: Context, url: String): Bitmap? {
        return runCatching {
            val loader = ImageLoader(context)
            val request = ImageRequest.Builder(context)
                .data(url)
                .size(64, 64)
                .allowHardware(false)
                .build()
            val result = loader.execute(request)
            if (result is SuccessResult) {
                result.drawable.toBitmap(64, 64, Bitmap.Config.ARGB_8888)
            } else {
                null
            }
        }.getOrNull()
    }

    private fun loadEmbeddedArt(context: Context, uriString: String): Bitmap? {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(context, Uri.parse(uriString))
            val bytes = retriever.embeddedPicture ?: return null
            val opts = BitmapFactory.Options().apply { inSampleSize = 4 }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
        } catch (_: Exception) {
            null
        } finally {
            runCatching { retriever.release() }
        }
    }

    private fun extractPalette(bitmap: Bitmap): AmbientPalette {
        val scaled = Bitmap.createScaledBitmap(bitmap, 24, 24, true)
        val hueBuckets = FloatArray(12)
        val bucketHues = FloatArray(12)
        val bucketSat = FloatArray(12)
        val bucketVal = FloatArray(12)
        val hsv = FloatArray(3)

        for (y in 0 until scaled.height) {
            for (x in 0 until scaled.width) {
                val pixel = scaled.getPixel(x, y)
                if (AndroidColor.alpha(pixel) < 128) continue
                AndroidColor.colorToHSV(pixel, hsv)
                val sat = hsv[1]
                val value = hsv[2]
                // Weight vibrant, well-lit pixels higher than muddy grays/blacks
                if (value < 0.14f) continue
                val bucket = ((hsv[0] / 30f).toInt()).coerceIn(0, 11)
                val weight = 0.2f + (sat * 1.8f) + (if (value in 0.3f..0.92f) 0.8f else 0.1f)
                hueBuckets[bucket] += weight
                bucketHues[bucket] += hsv[0] * weight
                bucketSat[bucket] += sat * weight
                bucketVal[bucket] += value * weight
            }
        }

        val ranked = (0 until 12)
            .filter { hueBuckets[it] > 0.5f }
            .sortedByDescending { hueBuckets[it] }

        if (ranked.isEmpty()) return AmbientPalette()

        fun colorFromBucket(bucket: Int, minSat: Float, targetVal: Float): Color {
            val w = hueBuckets[bucket].coerceAtLeast(1f)
            val hue = (bucketHues[bucket] / w) % 360f
            val sat = (bucketSat[bucket] / w).coerceIn(minSat, 0.78f)
            val valOut = (bucketVal[bucket] / w).coerceIn(targetVal - 0.12f, targetVal + 0.08f)
            return Color(AndroidColor.HSVToColor(floatArrayOf(hue, sat, valOut)))
        }

        val primaryBucket = ranked.first()
        val secondaryBucket = ranked.drop(1).firstOrNull { candidate ->
            val diff = abs(candidate - primaryBucket)
            diff in 2..10
        } ?: ((primaryBucket + 3) % 12)

        val primary = colorFromBucket(primaryBucket, minSat = 0.42f, targetVal = 0.88f)
        val secondary = if (hueBuckets[secondaryBucket] > 0.5f) {
            colorFromBucket(secondaryBucket, minSat = 0.38f, targetVal = 0.82f)
        } else {
            val w = hueBuckets[primaryBucket].coerceAtLeast(1f)
            val baseHue = (bucketHues[primaryBucket] / w + 48f) % 360f
            Color(AndroidColor.HSVToColor(floatArrayOf(baseHue, 0.55f, 0.84f)))
        }
        val tertiaryHue = (bucketHues[primaryBucket] / hueBuckets[primaryBucket].coerceAtLeast(1f) + 310f) % 360f
        val tertiary = Color(AndroidColor.HSVToColor(floatArrayOf(tertiaryHue, 0.58f, 0.82f)))
        val deepHue = (bucketHues[primaryBucket] / hueBuckets[primaryBucket].coerceAtLeast(1f)) % 360f
        val deepGlow = Color(AndroidColor.HSVToColor(floatArrayOf(deepHue, 0.62f, 0.24f)))

        return AmbientPalette(
            primary = primary,
            secondary = secondary,
            tertiary = tertiary,
            deepGlow = deepGlow,
        )
    }

    private fun fallbackPaletteForId(id: String): AmbientPalette {
        val palettes = listOf(
            AmbientPalette(AuroraViolet, AuroraCyan, AuroraRose, Color(0xFF1A1538)),
            AmbientPalette(Color(0xFF5EEAD4), Color(0xFF60A5FA), Color(0xFFA78BFA), Color(0xFF0E2933)),
            AmbientPalette(Color(0xFFF472B6), Color(0xFFA78BFA), Color(0xFF38BDF8), Color(0xFF2B122A)),
            AmbientPalette(Color(0xFFFBBF24), Color(0xFFFB7185), Color(0xFFC084FC), Color(0xFF2E1E12)),
        )
        return palettes[abs(id.hashCode()) % palettes.size]
    }
}
