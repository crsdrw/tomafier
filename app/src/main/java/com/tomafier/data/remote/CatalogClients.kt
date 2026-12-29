package com.tomafier.data.remote

import java.util.concurrent.TimeUnit
import kotlinx.serialization.json.Json
import okhttp3.Call
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory

internal val wireJson = Json {
    ignoreUnknownKeys = true
    explicitNulls = false
}

internal object CatalogClients {
    private const val CALL_TIMEOUT_SECONDS = 90L

    fun create(): RemoteCatalog {
        val client =
            OkHttpClient.Builder()
                .followRedirects(false)
                .followSslRedirects(false)
                .retryOnConnectionFailure(false)
                .callTimeout(CALL_TIMEOUT_SECONDS, TimeUnit.SECONDS)
                .build()
        return create(client)
    }

    fun create(calls: Call.Factory): RemoteCatalog =
        RemoteCatalog(
            retrofit("https://openrouter.ai/api/v1/", calls).create(OpenRouterApi::class.java),
            retrofit("https://api.themoviedb.org/3/", calls).create(TmdbApi::class.java),
            retrofit("https://api.mdblist.com/", calls).create(MdbListApi::class.java),
        )

    private fun retrofit(baseUrl: String, calls: Call.Factory): Retrofit =
        Retrofit.Builder()
            .baseUrl(baseUrl)
            .callFactory(calls)
            .addConverterFactory(wireJson.asConverterFactory("application/json".toMediaType()))
            .build()
}
