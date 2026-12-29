package com.tomafier.data.remote

import java.util.concurrent.ConcurrentLinkedQueue
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import okio.Buffer

internal class FixtureHttp(reply: (Request) -> StubReply) : AutoCloseable {
    val requests = ConcurrentLinkedQueue<Request>()
    private val client =
        OkHttpClient.Builder()
            .addInterceptor { chain ->
                val request = chain.request()
                requests += request
                val response = reply(request)
                Response.Builder()
                    .request(request)
                    .protocol(Protocol.HTTP_1_1)
                    .code(response.code)
                    .message("Fixture")
                    .body(response.json.toResponseBody("application/json".toMediaType()))
                    .build()
            }
            .build()
    val catalog = CatalogClients.create(client)

    override fun close() {
        client.dispatcher.executorService.shutdown()
    }
}

internal data class StubReply(val json: String, val code: Int = 200)

internal fun fixture(name: String): String =
    requireNotNull(FixtureHttp::class.java.getResourceAsStream("/api/$name"))
        .bufferedReader(Charsets.UTF_8)
        .use { it.readText() }

internal fun Request.bodyText(): String = Buffer().apply { body?.writeTo(this) }.readUtf8()
