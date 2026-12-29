package com.tomafier.data.remote

import com.tomafier.data.remote.dto.ChatRequest
import com.tomafier.data.remote.dto.ChatResponse
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.Header
import retrofit2.http.POST

internal interface OpenRouterApi {
    @POST("chat/completions")
    suspend fun complete(
        @Header("Authorization") authorization: String,
        @Body request: ChatRequest,
    ): Response<ChatResponse>
}
