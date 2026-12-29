package com.tomafier.domain.model

enum class MediaType {
    MOVIE,
    TV,
}

class ArticleInput(val url: String?, val title: String?, val text: String, val mediaType: MediaType)

data class ArticleSummary(
    val id: Long,
    val url: String?,
    val title: String?,
    val mediaType: MediaType,
    val parsedAtEpochMs: Long,
)

data class TitleCandidate(
    val tmdbId: Int,
    val mediaType: MediaType,
    val title: String,
    val year: Int?,
    val posterPath: String?,
)

data class RottenTomatoesScores(val tomatometer: Int?, val popcornmeter: Int?)

data class MediaResult(
    val position: Int,
    val extractedTitle: String,
    val extractedYear: Int?,
    val match: TitleCandidate?,
    val isManualMatch: Boolean,
    val scores: RottenTomatoesScores,
    val rottenTomatoesUrl: String,
)

data class ArticleResult(
    val article: ArticleSummary,
    val items: List<MediaResult>,
    val ratingsWarning: ServiceProblem? = null,
)

enum class AnalysisStage {
    EXTRACTING_TITLES,
    LOOKING_UP_TITLES,
    FETCHING_SCORES,
}

enum class CatalogService {
    OPEN_ROUTER,
    TMDB,
    MDB_LIST,
}

enum class ServiceProblem {
    MISSING_CREDENTIAL,
    AUTHORIZATION,
    QUOTA,
    INVALID_RESPONSE,
    UNAVAILABLE,
    NETWORK,
    REQUEST_REJECTED,
}

/** Contains no credential, URL, request body, server message, or nested network exception. */
class CatalogFailure(val service: CatalogService, val problem: ServiceProblem) :
    Exception("$service: $problem")
