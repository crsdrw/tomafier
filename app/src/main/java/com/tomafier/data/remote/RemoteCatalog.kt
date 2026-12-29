package com.tomafier.data.remote

import com.tomafier.data.remote.dto.ExtractedTitle
import com.tomafier.data.remote.dto.ExtractedTitles
import com.tomafier.data.remote.dto.MdbBatchRequest
import com.tomafier.data.remote.dto.MdbMedia
import com.tomafier.domain.model.CatalogFailure
import com.tomafier.domain.model.CatalogService
import com.tomafier.domain.model.MediaType
import com.tomafier.domain.model.ServiceProblem
import com.tomafier.domain.model.TitleCandidate
import com.tomafier.domain.util.RottenTomatoesUrlBuilder
import com.tomafier.domain.util.cleanTitle
import com.tomafier.domain.util.normalizeTitle
import java.io.IOException
import java.net.HttpURLConnection.HTTP_FORBIDDEN
import java.net.HttpURLConnection.HTTP_INTERNAL_ERROR
import java.net.HttpURLConnection.HTTP_PAYMENT_REQUIRED
import java.net.HttpURLConnection.HTTP_UNAUTHORIZED
import kotlin.math.abs
import kotlinx.serialization.SerializationException
import retrofit2.Response

internal const val TITLE_CHAR_LIMIT = 300
private const val HTTP_TOO_MANY_REQUESTS = 429
private const val LAST_HTTP_SERVER_ERROR = 599
private const val FIRST_FOUR_DIGIT_YEAR = 1000
private const val LAST_FOUR_DIGIT_YEAR = 9999
private val serverErrors = HTTP_INTERNAL_ERROR..LAST_HTTP_SERVER_ERROR
private val releaseYears = FIRST_FOUR_DIGIT_YEAR..LAST_FOUR_DIGIT_YEAR
private val posterFile = Regex("/[A-Za-z0-9._-]+\\.(jpg|jpeg|png|webp)", RegexOption.IGNORE_CASE)

internal class RemoteCatalog(
    private val openRouter: OpenRouterApi,
    private val tmdb: TmdbApi,
    private val mdbList: MdbListApi,
) {
    suspend fun extract(
        key: String,
        model: String,
        type: MediaType,
        text: String,
    ): List<ExtractedTitle> =
        serviceCall(CatalogService.OPEN_ROUTER) {
            val request = extractionRequest(model, type, text)
            val choice =
                openRouter
                    .complete("Bearer $key", request)
                    .payload(CatalogService.OPEN_ROUTER)
                    .choices
                    .firstOrNull()
            val content = choice?.message?.content
            if (choice?.finishReason != "stop" || content.isNullOrBlank()) {
                throw CatalogFailure(CatalogService.OPEN_ROUTER, ServiceProblem.INVALID_RESPONSE)
            }
            wireJson
                .decodeFromString<ExtractedTitles>(content)
                .items
                .asSequence()
                .map { ExtractedTitle(cleanTitle(it.title), it.year?.takeIf(::isReleaseYear)) }
                .filter { it.title.length in 1..TITLE_CHAR_LIMIT }
                .distinctBy { normalizeTitle(it.title) }
                .take(MAX_EXTRACTED_ITEMS)
                .toList()
        }

    suspend fun search(
        token: String,
        type: MediaType,
        title: String,
        year: Int?,
    ): List<TitleCandidate> =
        serviceCall(CatalogService.TMDB) {
            val filtered = searchPage(token, type, title, year)
            val hits =
                if (filtered.isEmpty() && year != null) searchPage(token, type, title, null)
                else filtered
            val titleKey = normalizeTitle(title)
            hits
                .mapNotNull { hit ->
                    hit.toCandidate(type)?.let { RankedCandidate(it, hit.popularity) }
                }
                .sortedWith(
                    compareByDescending<RankedCandidate> {
                            normalizeTitle(it.match.title) == titleKey
                        }
                        .thenBy { yearDistance(year, it.match.year) }
                        .thenByDescending { it.popularity }
                        .thenBy { it.match.tmdbId }
                )
                .map { it.match }
        }

    suspend fun ratings(key: String, type: MediaType, ids: List<Int>): Map<Int, RemoteRatings> =
        serviceCall(CatalogService.MDB_LIST) {
            val requested = ids.toSet()
            val mediaPath =
                when (type) {
                    MediaType.MOVIE -> "movie"
                    MediaType.TV -> "show"
                }
            mdbList
                .ratings(mediaPath, key, MdbBatchRequest(ids))
                .payload(CatalogService.MDB_LIST)
                .mapNotNull { item ->
                    val id = item.ids?.tmdb?.takeIf { it in requested }
                    if (id != null && (item.type == null || item.type == mediaPath)) {
                        id to item.toRatings()
                    } else {
                        null
                    }
                }
                .toMap()
        }

    private suspend fun searchPage(
        token: String,
        type: MediaType,
        title: String,
        year: Int?,
    ): List<TmdbHit> =
        when (type) {
            MediaType.MOVIE ->
                tmdb
                    .searchMovies("Bearer $token", title, year)
                    .payload(CatalogService.TMDB)
                    .results
                    .map { TmdbHit(it.id, it.title, it.releaseDate, it.posterPath, it.popularity) }
            MediaType.TV ->
                tmdb
                    .searchTv("Bearer $token", title, year)
                    .payload(CatalogService.TMDB)
                    .results
                    .map { TmdbHit(it.id, it.name, it.firstAirDate, it.posterPath, it.popularity) }
        }
}

internal class RemoteRatings(
    val tomatometer: Int?,
    val popcornmeter: Int?,
    val rawLinks: List<String>,
) {
    fun url(title: String): String {
        val fallback = RottenTomatoesUrlBuilder.build(null, title)
        return rawLinks
            .asSequence()
            .map { RottenTomatoesUrlBuilder.build(it, title) }
            .firstOrNull { it != fallback } ?: fallback
    }
}

private class RankedCandidate(val match: TitleCandidate, val popularity: Double)

private class TmdbHit(
    val id: Int,
    val title: String,
    val date: String?,
    val posterPath: String?,
    val popularity: Double,
)

private fun TmdbHit.toCandidate(type: MediaType): TitleCandidate? {
    val cleaned = cleanTitle(title).takeIf { it.isNotEmpty() } ?: return null
    return if (id > 0) {
        TitleCandidate(
            id,
            type,
            cleaned,
            date?.substringBefore('-')?.toIntOrNull()?.takeIf(::isReleaseYear),
            posterPath?.takeIf(posterFile::matches),
        )
    } else {
        null
    }
}

private fun MdbMedia.toRatings(): RemoteRatings {
    val valid = ratings.orEmpty().filter { it.validScore() != null }
    val critics = valid.firstOrNull { it.source == "tomatoes" }
    val audience = valid.firstOrNull { it.source == "popcorn" }
    return RemoteRatings(
        critics?.validScore(),
        audience?.validScore(),
        listOfNotNull(critics?.urlText(), audience?.urlText()),
    )
}

private fun isReleaseYear(year: Int): Boolean = year in releaseYears

private fun yearDistance(expected: Int?, actual: Int?): Int =
    when {
        expected == null -> 0
        actual == null -> Int.MAX_VALUE
        else -> abs(expected - actual)
    }

internal fun requireCredential(key: String, service: CatalogService) {
    if (key.isBlank()) throw CatalogFailure(service, ServiceProblem.MISSING_CREDENTIAL)
    if (key.any { it !in '!'..'~' }) throw CatalogFailure(service, ServiceProblem.REQUEST_REJECTED)
}

private inline fun <T> serviceCall(service: CatalogService, block: () -> T): T =
    try {
        block()
    } catch (_: SerializationException) {
        throw CatalogFailure(service, ServiceProblem.INVALID_RESPONSE)
    } catch (_: IOException) {
        throw CatalogFailure(service, ServiceProblem.NETWORK)
    }

private fun <T : Any> Response<T>.payload(service: CatalogService): T {
    if (!isSuccessful) {
        errorBody()?.close()
        throw CatalogFailure(service, httpProblem(code()))
    }
    return body() ?: throw CatalogFailure(service, ServiceProblem.INVALID_RESPONSE)
}

private fun httpProblem(status: Int): ServiceProblem =
    when (status) {
        HTTP_UNAUTHORIZED,
        HTTP_FORBIDDEN -> ServiceProblem.AUTHORIZATION
        HTTP_PAYMENT_REQUIRED,
        HTTP_TOO_MANY_REQUESTS -> ServiceProblem.QUOTA
        in serverErrors -> ServiceProblem.UNAVAILABLE
        else -> ServiceProblem.REQUEST_REJECTED
    }
