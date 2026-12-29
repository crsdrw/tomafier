package com.tomafier.data.remote

import com.tomafier.data.remote.dto.MdbBatchRequest
import com.tomafier.data.remote.dto.MdbMedia
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

internal interface MdbListApi {
    @POST("tmdb/{mediaType}/")
    suspend fun ratings(
        @Path("mediaType") mediaType: String,
        @Query("apikey") apiKey: String,
        @Body request: MdbBatchRequest,
    ): Response<List<MdbMedia>>
}
