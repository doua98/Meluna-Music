package com.example.data.remote

import com.squareup.moshi.Json
import retrofit2.http.GET
import retrofit2.http.Query

interface LrclibApi {
    @GET("api/search")
    suspend fun searchLyrics(
        @Query("track_name") trackName: String,
        @Query("artist_name") artistName: String,
    ): List<LrclibResponseDto>

    @GET("api/search")
    suspend fun searchByQuery(
        @Query("q") query: String,
    ): List<LrclibResponseDto>
}

data class LrclibResponseDto(
    @Json(name = "id") val id: Long? = null,
    @Json(name = "trackName") val trackName: String? = null,
    @Json(name = "artistName") val artistName: String? = null,
    @Json(name = "albumName") val albumName: String? = null,
    @Json(name = "duration") val duration: Double? = null,
    @Json(name = "syncedLyrics") val syncedLyrics: String? = null,
    @Json(name = "plainLyrics") val plainLyrics: String? = null,
    @Json(name = "instrumental") val instrumental: Boolean? = null,
)
