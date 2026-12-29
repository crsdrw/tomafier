package com.tomafier.data.local.db

import com.tomafier.domain.model.MediaType

internal interface ArticleCache {
    suspend fun load(id: Long): CachedArticle?

    suspend fun find(url: String, type: MediaType): CachedArticle?

    suspend fun history(): List<ArticleEntity>

    suspend fun match(titleKey: String, yearKey: Int, type: MediaType): MediaItemEntity?

    suspend fun putMatch(alias: TitleMatchEntity, media: MediaItemEntity)

    suspend fun replace(article: ArticleEntity, items: List<ArticleItemCrossRef>): Long

    suspend fun applyRematch(item: ArticleItemCrossRef, media: MediaItemEntity)

    suspend fun updateScores(media: List<MediaItemEntity>)

    suspend fun clearScores()
}
