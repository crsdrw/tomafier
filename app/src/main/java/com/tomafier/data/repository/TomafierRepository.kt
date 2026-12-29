package com.tomafier.data.repository

import com.tomafier.data.local.db.ArticleCache
import com.tomafier.data.local.db.ArticleEntity
import com.tomafier.data.local.db.ArticleItemCrossRef
import com.tomafier.data.local.db.CachedArticle
import com.tomafier.data.local.db.TitleMatchEntity
import com.tomafier.data.local.prefs.AppSettings
import com.tomafier.data.remote.RemoteCatalog
import com.tomafier.data.remote.TITLE_CHAR_LIMIT
import com.tomafier.data.remote.dto.ExtractedTitle
import com.tomafier.data.remote.requireCredential
import com.tomafier.domain.model.AnalysisStage
import com.tomafier.domain.model.ArticleInput
import com.tomafier.domain.model.ArticleResult
import com.tomafier.domain.model.ArticleSummary
import com.tomafier.domain.model.CatalogService
import com.tomafier.domain.model.MediaType
import com.tomafier.domain.model.TitleCandidate
import com.tomafier.domain.util.cleanTitle
import com.tomafier.domain.util.normalizeTitle
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class TomafierRepository
internal constructor(
    private val cache: ArticleCache,
    private val remote: RemoteCatalog,
    private val readSettings: suspend () -> AppSettings,
    private val nowMillis: () -> Long = System::currentTimeMillis,
) {
    private val writes = Mutex()
    private val ratings = RatingRefresher(cache, remote, nowMillis)

    suspend fun history(): List<ArticleSummary> = cache.history().map(ArticleEntity::toSummary)

    suspend fun cachedArticle(id: Long): ArticleResult? = cache.load(id)?.toResult()

    /** Resolve a stored result offline, or preflight credentials before the UI loads a page. */
    suspend fun prepareAnalysis(url: String, type: MediaType): ArticleResult? {
        val cached = cache.find(url, type)?.toResult()
        if (cached == null) readSettings().requireAnalysisCredentials()
        return cached
    }

    suspend fun analyze(
        input: ArticleInput,
        refresh: Boolean = false,
        onStage: (AnalysisStage) -> Unit = {},
    ): ArticleResult =
        writes.withLock {
            val previous = input.url?.let { cache.find(it, input.mediaType) }
            if (previous != null && !refresh) return@withLock previous.toResult()
            require(input.text.isNotBlank()) { "Article text is empty" }
            val settings = readSettings().requireAnalysisCredentials()
            onStage(AnalysisStage.EXTRACTING_TITLES)
            val titles =
                remote.extract(
                    settings.openRouterKey,
                    settings.modelId,
                    input.mediaType,
                    input.text,
                )
            onStage(AnalysisStage.LOOKING_UP_TITLES)
            val items = resolveTitles(settings.tmdbToken, input.mediaType, titles, previous)
            val id =
                cache.replace(
                    ArticleEntity(
                        previous?.article?.id ?: 0L,
                        input.url,
                        input.title,
                        input.mediaType,
                        nowMillis(),
                    ),
                    items,
                )
            val warning =
                ratings.refresh(cache.requireArticle(id).mediaItems(), { settings.mdbListKey }) {
                    onStage(AnalysisStage.FETCHING_SCORES)
                }
            cache.requireArticle(id).toResult(warning)
        }

    /**
     * Refresh scores for an existing article without reloading the page or re-extracting titles.
     */
    suspend fun refreshRatings(id: Long): ArticleResult =
        writes.withLock {
            val warning =
                ratings.refresh(
                    cache.requireArticle(id).mediaItems(),
                    { readSettings().mdbListKey },
                )
            cache.requireArticle(id).toResult(warning)
        }

    suspend fun searchCandidates(title: String, type: MediaType): List<TitleCandidate> {
        val query = cleanTitle(title)
        if (query.isEmpty()) return emptyList()
        require(query.length <= TITLE_CHAR_LIMIT) { "Search title is too long" }
        val token = readSettings().tmdbToken
        requireCredential(token, CatalogService.TMDB)
        return remote.search(token, type, query, null).take(MANUAL_SEARCH_LIMIT)
    }

    suspend fun rematch(id: Long, position: Int, candidate: TitleCandidate): ArticleResult =
        writes.withLock {
            val current = cache.requireArticle(id).rows.firstOrNull { it.ref.position == position }
            requireNotNull(current) { "Unknown article item" }
            require(candidate.tmdbId > 0 && candidate.title.isNotBlank()) {
                "Invalid TMDb candidate"
            }
            cache.applyRematch(
                current.ref.copy(
                    mediaType = candidate.mediaType,
                    tmdbId = candidate.tmdbId,
                    isManualMatch = true,
                ),
                candidate.toEntity(),
            )
            val selected =
                cache.requireArticle(id).rows.single { it.ref.position == position }.media
            val warning = ratings.refresh(listOfNotNull(selected), { readSettings().mdbListKey })
            cache.requireArticle(id).toResult(warning)
        }

    suspend fun clearRatingCache(): Unit = writes.withLock { cache.clearScores() }

    private suspend fun resolveTitles(
        token: String,
        type: MediaType,
        titles: List<ExtractedTitle>,
        previous: CachedArticle?,
    ): List<ArticleItemCrossRef> {
        val manual =
            previous
                ?.rows
                .orEmpty()
                .map { it.ref }
                .filter { it.isManualMatch }
                .associateBy { it.normalizedTitle }
        return titles.mapIndexed { position, extracted ->
            val normalized = normalizeTitle(extracted.title)
            val old = manual[normalized]
            val matchId =
                if (old != null) old.tmdbId else resolveId(token, type, extracted, normalized)
            ArticleItemCrossRef(
                position = position,
                normalizedTitle = normalized,
                extractedTitle = extracted.title,
                extractedYear = extracted.year,
                mediaType = old?.mediaType ?: type,
                tmdbId = matchId,
                isManualMatch = old != null,
            )
        }
    }

    private suspend fun resolveId(
        token: String,
        type: MediaType,
        title: ExtractedTitle,
        key: String,
    ): Int? {
        val yearKey = title.year ?: 0
        cache.match(key, yearKey, type)?.let {
            return it.tmdbId
        }
        val match = remote.search(token, type, title.title, title.year).firstOrNull()
        if (match != null) {
            cache.putMatch(TitleMatchEntity(key, yearKey, type, match.tmdbId), match.toEntity())
        }
        return match?.tmdbId
    }

    private companion object {
        const val MANUAL_SEARCH_LIMIT = 5
    }
}

private suspend fun ArticleCache.requireArticle(id: Long): CachedArticle =
    requireNotNull(load(id)) { "Unknown article" }

private fun CachedArticle.mediaItems() = rows.mapNotNull { it.media }

private fun AppSettings.requireAnalysisCredentials(): AppSettings = apply {
    requireCredential(openRouterKey, CatalogService.OPEN_ROUTER)
    requireCredential(tmdbToken, CatalogService.TMDB)
    requireCredential(mdbListKey, CatalogService.MDB_LIST)
}
