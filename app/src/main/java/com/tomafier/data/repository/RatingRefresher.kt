package com.tomafier.data.repository

import com.tomafier.data.local.db.ArticleCache
import com.tomafier.data.local.db.MediaItemEntity
import com.tomafier.data.remote.RemoteCatalog
import com.tomafier.data.remote.RemoteRatings
import com.tomafier.data.remote.dto.MAX_MDB_BATCH_SIZE
import com.tomafier.data.remote.requireCredential
import com.tomafier.domain.model.CatalogFailure
import com.tomafier.domain.model.CatalogService
import com.tomafier.domain.model.ServiceProblem
import java.util.concurrent.TimeUnit

private const val RATING_TTL_DAYS = 7L
internal val ratingTtlMillis = TimeUnit.DAYS.toMillis(RATING_TTL_DAYS)

internal class RatingRefresher(
    private val cache: ArticleCache,
    private val remote: RemoteCatalog,
    private val nowMillis: () -> Long,
) {
    suspend fun refresh(
        items: List<MediaItemEntity>,
        readKey: suspend () -> String,
        onFetch: () -> Unit = {},
    ): ServiceProblem? {
        val now = nowMillis()
        val stale = items.filter { it.needsRatings(now) }.groupBy { it.mediaType }
        if (stale.isEmpty()) return null
        onFetch()
        return try {
            val key = readKey()
            requireCredential(key, CatalogService.MDB_LIST)
            for ((type, group) in stale) {
                for (chunk in group.distinctBy { it.tmdbId }.chunked(MAX_MDB_BATCH_SIZE)) {
                    val response = remote.ratings(key, type, chunk.map { it.tmdbId })
                    val fetchedAt = nowMillis()
                    cache.updateScores(chunk.map { it.withRatings(response[it.tmdbId], fetchedAt) })
                }
            }
            null
        } catch (failure: CatalogFailure) {
            // A failed chunk stays stale; earlier successful chunks and all TMDb matches remain
            // usable.
            failure.problem
        }
    }
}

private fun MediaItemEntity.needsRatings(now: Long): Boolean {
    val fetched = ratingsFetchedAtEpochMs ?: return true
    return fetched !in 0..now || now - fetched >= ratingTtlMillis
}

private fun MediaItemEntity.withRatings(ratings: RemoteRatings?, fetchedAt: Long): MediaItemEntity =
    if (ratings == null) {
        // An omitted ID is not proof that old ratings vanished. Cache the lookup to protect quota.
        copy(ratingsFetchedAtEpochMs = fetchedAt)
    } else {
        copy(
            tomatometerScore = ratings.tomatometer,
            popcornScore = ratings.popcornmeter,
            rtUrl = ratings.url(title),
            ratingsFetchedAtEpochMs = fetchedAt,
        )
    }
