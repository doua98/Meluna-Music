package com.example.data.remote

import com.squareup.moshi.Json
import retrofit2.http.GET
import retrofit2.http.Query

interface AudiusApi {
    @GET("v1/tracks/trending")
    suspend fun getTrendingTracks(
        @Query("genre") genre: String? = null,
        @Query("time") time: String = "week",
        @Query("limit") limit: Int = 25,
        @Query("app_name") appName: String = APP_NAME,
    ): AudiusTracksResponse

    @GET("v1/tracks/search")
    suspend fun searchTracks(
        @Query("query") query: String,
        @Query("limit") limit: Int = 25,
        @Query("app_name") appName: String = APP_NAME,
    ): AudiusTracksResponse

    companion object {
        const val APP_NAME = "GravityMusic"
        const val BASE_URL = "https://api.audius.co/"

        fun streamUrlFor(trackId: String): String {
            return "${BASE_URL}v1/tracks/$trackId/stream?app_name=$APP_NAME"
        }
    }
}

data class AudiusTracksResponse(
    @Json(name = "data") val data: List<AudiusTrackDto> = emptyList(),
)

data class AudiusTrackDto(
    @Json(name = "id") val id: String? = null,
    @Json(name = "title") val title: String? = null,
    @Json(name = "duration") val duration: Int? = null,
    @Json(name = "genre") val genre: String? = null,
    @Json(name = "mood") val mood: String? = null,
    @Json(name = "play_count") val playCount: Long? = null,
    @Json(name = "artwork") val artwork: AudiusArtworkDto? = null,
    @Json(name = "user") val user: AudiusUserDto? = null,
    @Json(name = "is_stream_gated") val isStreamGated: Boolean? = null,
    @Json(name = "is_available") val isAvailable: Boolean? = null,
)

data class AudiusArtworkDto(
    @Json(name = "150x150") val small: String? = null,
    @Json(name = "480x480") val medium: String? = null,
    @Json(name = "1000x1000") val large: String? = null,
)

data class AudiusUserDto(
    @Json(name = "id") val id: String? = null,
    @Json(name = "name") val name: String? = null,
    @Json(name = "handle") val handle: String? = null,
)
