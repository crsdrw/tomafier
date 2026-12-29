package com.tomafier.data.remote

import com.tomafier.data.remote.dto.TmdbMovie
import com.tomafier.data.remote.dto.TmdbSearchPage
import com.tomafier.data.remote.dto.TmdbShow
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Query

internal interface TmdbApi {
    @GET("search/movie")
    suspend fun searchMovies(
        @Header("Authorization") authorization: String,
        @Query("query") title: String,
        @Query("year") year: Int?,
    ): Response<TmdbSearchPage<TmdbMovie>>

    @GET("search/tv")
    suspend fun searchTv(
        @Header("Authorization") authorization: String,
        @Query("query") title: String,
        @Query("first_air_date_year") year: Int?,
    ): Response<TmdbSearchPage<TmdbShow>>
}
