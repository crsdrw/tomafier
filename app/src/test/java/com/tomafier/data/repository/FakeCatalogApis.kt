package com.tomafier.data.repository

import com.tomafier.data.remote.MdbListApi
import com.tomafier.data.remote.OpenRouterApi
import com.tomafier.data.remote.RemoteCatalog
import com.tomafier.data.remote.TmdbApi
import com.tomafier.data.remote.dto.ChatAnswer
import com.tomafier.data.remote.dto.ChatChoice
import com.tomafier.data.remote.dto.ChatRequest
import com.tomafier.data.remote.dto.ChatResponse
import com.tomafier.data.remote.dto.ExtractedTitle
import com.tomafier.data.remote.dto.ExtractedTitles
import com.tomafier.data.remote.dto.MdbBatchRequest
import com.tomafier.data.remote.dto.MdbIds
import com.tomafier.data.remote.dto.MdbMedia
import com.tomafier.data.remote.dto.MdbRating
import com.tomafier.data.remote.dto.TmdbMovie
import com.tomafier.data.remote.dto.TmdbSearchPage
import com.tomafier.data.remote.dto.TmdbShow
import com.tomafier.data.remote.wireJson
import com.tomafier.domain.model.MediaType
import kotlinx.serialization.json.JsonPrimitive
import okhttp3.ResponseBody.Companion.toResponseBody
import retrofit2.Response

internal data class SearchCall(val type: MediaType, val title: String, val year: Int?)

internal data class RatingCall(val path: String, val ids: List<Int>)

internal class FakeCatalogApis : OpenRouterApi, TmdbApi, MdbListApi {
    var titles = listOf(ExtractedTitle("Film 1", 2010))
    var extractCount = 0
    var failExtraction = false
    var failedRatingIds = emptySet<Int>()
    var omittedIds = emptySet<Int>()
    var resolve: (String) -> Int? = { it.substringAfterLast(' ').toIntOrNull() }
    val searchCalls = mutableListOf<SearchCall>()
    val ratingCalls = mutableListOf<RatingCall>()
    val remote = RemoteCatalog(this, this, this)

    override suspend fun complete(
        authorization: String,
        request: ChatRequest,
    ): Response<ChatResponse> {
        extractCount++
        if (failExtraction) return quota()
        val content = wireJson.encodeToString(ExtractedTitles(titles))
        return Response.success(ChatResponse(listOf(ChatChoice(ChatAnswer(content), "stop"))))
    }

    override suspend fun searchMovies(
        authorization: String,
        title: String,
        year: Int?,
    ): Response<TmdbSearchPage<TmdbMovie>> {
        searchCalls += SearchCall(MediaType.MOVIE, title, year)
        val movie = resolve(title)?.let { TmdbMovie(it, title, "2010-12-01", "/movie.jpg") }
        return Response.success(TmdbSearchPage(listOfNotNull(movie)))
    }

    override suspend fun searchTv(
        authorization: String,
        title: String,
        year: Int?,
    ): Response<TmdbSearchPage<TmdbShow>> {
        searchCalls += SearchCall(MediaType.TV, title, year)
        val show = resolve(title)?.let { TmdbShow(it, title, "2010-06-01", "/show.jpg") }
        return Response.success(TmdbSearchPage(listOfNotNull(show)))
    }

    override suspend fun ratings(
        mediaType: String,
        apiKey: String,
        request: MdbBatchRequest,
    ): Response<List<MdbMedia>> {
        ratingCalls += RatingCall(mediaType, request.ids)
        if (request.ids.any { it in failedRatingIds }) return quota()
        val response =
            request.ids
                .filterNot { it in omittedIds }
                .reversed()
                .map { id ->
                    MdbMedia(
                        MdbIds(id),
                        mediaType,
                        listOf(
                            MdbRating("tomatoes", JsonPrimitive(90), JsonPrimitive("/m/film_$id"))
                        ),
                    )
                }
        return Response.success(response)
    }

    private fun <T> quota(): Response<T> = Response.error(429, "test quota".toResponseBody())
}
