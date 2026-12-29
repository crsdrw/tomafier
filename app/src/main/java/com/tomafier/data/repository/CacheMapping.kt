package com.tomafier.data.repository

import com.tomafier.data.local.db.ArticleEntity
import com.tomafier.data.local.db.CachedArticle
import com.tomafier.data.local.db.CachedRow
import com.tomafier.data.local.db.MediaItemEntity
import com.tomafier.domain.model.ArticleResult
import com.tomafier.domain.model.ArticleSummary
import com.tomafier.domain.model.MediaResult
import com.tomafier.domain.model.RottenTomatoesScores
import com.tomafier.domain.model.ServiceProblem
import com.tomafier.domain.model.TitleCandidate
import com.tomafier.domain.util.RottenTomatoesUrlBuilder

internal fun ArticleEntity.toSummary(): ArticleSummary =
    ArticleSummary(id, url, title, mediaType, parsedAtEpochMs)

internal fun CachedArticle.toResult(warning: ServiceProblem? = null): ArticleResult =
    ArticleResult(article.toSummary(), rows.map(CachedRow::toResult), warning)

private fun CachedRow.toResult(): MediaResult =
    MediaResult(
        position = ref.position,
        extractedTitle = ref.extractedTitle,
        extractedYear = ref.extractedYear,
        match =
            media?.let {
                TitleCandidate(it.tmdbId, it.mediaType, it.title, it.year, it.posterPath)
            },
        isManualMatch = ref.isManualMatch,
        scores = RottenTomatoesScores(media?.tomatometerScore, media?.popcornScore),
        rottenTomatoesUrl =
            RottenTomatoesUrlBuilder.build(media?.rtUrl, media?.title ?: ref.extractedTitle),
    )

internal fun TitleCandidate.toEntity(): MediaItemEntity =
    MediaItemEntity(mediaType, tmdbId, title, year, posterPath)
