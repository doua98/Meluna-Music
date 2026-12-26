package com.example.data.remote

import com.example.data.model.Track
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import okhttp3.ResponseBody
import org.json.JSONObject
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query
import java.net.URLEncoder

interface InternetArchiveService {
    @GET("advancedsearch.php")
    suspend fun searchItems(
        @Query("q") query: String,
        @Query("fl[]") fields: List<String> = listOf("identifier", "title", "creator", "downloads"),
        @Query("rows") rows: Int = 8,
        @Query("output") output: String = "json",
    ): ResponseBody

    @GET("metadata/{identifier}")
    suspend fun getItemMetadata(
        @Path("identifier") identifier: String,
    ): ResponseBody
}

/**
 * Queries Internet Archive's open public audio collection for real full-length
 * MP3 recordings (classical, film-score-inspired, ambient, jazz, vintage & live).
 * Uses org.json so mixed String/Array metadata fields never crash deserialization.
 */
class InternetArchiveClient(private val service: InternetArchiveService) {

    suspend fun searchFullTracks(query: String, limit: Int = 6): List<Track> = coroutineScope {
        val clean = query.trim().replace("\"", "")
        if (clean.isEmpty()) return@coroutineScope emptyList()

        val searchQuery = "mediatype:audio AND format:MP3 AND ($clean)"
        val rawBody = runCatching {
            service.searchItems(query = searchQuery, rows = limit.coerceIn(1, 10)).string()
        }.getOrNull() ?: return@coroutineScope emptyList()

        val identifiers = parseIdentifiers(rawBody)
        if (identifiers.isEmpty()) return@coroutineScope emptyList()

        identifiers.take(limit).map { hit ->
            async {
                resolvePlayableTrack(hit.identifier, hit.title, hit.creator, hit.downloads)
            }
        }.awaitAll().filterNotNull()
    }

    private data class ArchiveHit(
        val identifier: String,
        val title: String,
        val creator: String,
        val downloads: Long,
    )

    private fun parseIdentifiers(jsonText: String): List<ArchiveHit> {
        val results = mutableListOf<ArchiveHit>()
        runCatching {
            val root = JSONObject(jsonText)
            val docs = root.optJSONObject("response")?.optJSONArray("docs") ?: return emptyList()
            for (i in 0 until docs.length()) {
                val doc = docs.optJSONObject(i) ?: continue
                val id = doc.optString("identifier").takeIf { it.isNotBlank() } ?: continue
                val title = extractString(doc, "title").ifBlank { id.replace("_", " ") }
                val creator = extractString(doc, "creator").ifBlank { "Internet Archive" }
                val downloads = doc.optLong("downloads", 0L)
                results.add(ArchiveHit(id, title, creator, downloads))
            }
        }
        return results
    }

    private suspend fun resolvePlayableTrack(
        identifier: String,
        fallbackTitle: String,
        fallbackCreator: String,
        downloads: Long,
    ): Track? {
        val metaRaw = runCatching { service.getItemMetadata(identifier).string() }.getOrNull()
            ?: return null
        return runCatching {
            val root = JSONObject(metaRaw)
            val files = root.optJSONArray("files") ?: return@runCatching null
            var bestName: String? = null
            var bestTitle: String? = null
            var bestArtist: String? = null
            var bestDurationMs = 0L

            for (i in 0 until files.length()) {
                val file = files.optJSONObject(i) ?: continue
                val name = file.optString("name")
                if (!name.endsWith(".mp3", ignoreCase = true)) continue
                val format = file.optString("format").lowercase()
                // Prefer direct VBR / 128/64Kbps MP3 streams
                if (bestName == null || format.contains("vbr") || format.contains("mp3")) {
                    bestName = name
                    bestTitle = file.optString("title").takeIf { it.isNotBlank() }
                    bestArtist = file.optString("artist").takeIf { it.isNotBlank() }
                        ?: file.optString("creator").takeIf { it.isNotBlank() }
                    bestDurationMs = parseLengthToMs(file.optString("length"))
                    if (bestDurationMs in 30_000L..1_800_000L) break
                }
            }

            val fileName = bestName ?: return@runCatching null
            val encodedFile = URLEncoder.encode(fileName, "UTF-8").replace("+", "%20")
            val streamUrl = "https://archive.org/download/$identifier/$encodedFile"
            val artworkUrl = "https://archive.org/services/img/$identifier"
            val finalTitle = bestTitle ?: fallbackTitle
            val isOst = finalTitle.contains("soundtrack", true) ||
                finalTitle.contains("score", true) ||
                finalTitle.contains("theme", true) ||
                finalTitle.contains("ost", true)

            Track(
                id = "archive_${identifier}_${fileName.hashCode()}",
                title = finalTitle.take(120),
                artist = (bestArtist ?: fallbackCreator).take(80),
                album = "Internet Archive · Full Audio",
                artworkUrl = artworkUrl,
                audioUri = streamUrl,
                durationMs = if (bestDurationMs > 0L) bestDurationMs else 180_000L,
                genre = if (isOst) "Soundtrack" else "Archive",
                isLocal = false,
                playCount = downloads,
                isPreviewOnly = false,
                isSoundtrack = isOst,
            )
        }.getOrNull()
    }

    private fun extractString(obj: JSONObject, key: String): String {
        val raw = obj.opt(key) ?: return ""
        return when (raw) {
            is String -> raw.trim()
            is org.json.JSONArray -> (0 until raw.length())
                .mapNotNull { raw.optString(it).takeIf { s -> s.isNotBlank() } }
                .firstOrNull().orEmpty()
            else -> raw.toString().trim()
        }
    }

    private fun parseLengthToMs(length: String): Long {
        val trimmed = length.trim()
        if (trimmed.isEmpty()) return 0L
        return if (trimmed.contains(":")) {
            val parts = trimmed.split(":").mapNotNull { it.toLongOrNull() }
            when (parts.size) {
                2 -> (parts[0] * 60L + parts[1]) * 1_000L
                3 -> (parts[0] * 3600L + parts[1] * 60L + parts[2]) * 1_000L
                else -> 0L
            }
        } else {
            ((trimmed.toDoubleOrNull() ?: 0.0) * 1_000.0).toLong()
        }
    }
}
