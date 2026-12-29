package com.tomafier.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable internal class TmdbSearchPage<T>(val results: List<T>)

@Serializable
internal class TmdbMovie(
    val id: Int,
    val title: String,
    @SerialName("release_date") val releaseDate: String? = null,
    @SerialName("poster_path") val posterPath: String? = null,
    val popularity: Double = 0.0,
)

@Serializable
internal class TmdbShow(
    val id: Int,
    val name: String,
    @SerialName("first_air_date") val firstAirDate: String? = null,
    @SerialName("poster_path") val posterPath: String? = null,
    val popularity: Double = 0.0,
)
