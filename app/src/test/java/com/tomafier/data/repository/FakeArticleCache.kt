package com.tomafier.data.repository

import com.tomafier.data.local.db.ArticleCache
import com.tomafier.data.local.db.ArticleEntity
import com.tomafier.data.local.db.ArticleItemCrossRef
import com.tomafier.data.local.db.CachedArticle
import com.tomafier.data.local.db.CachedRow
import com.tomafier.data.local.db.MediaItemEntity
import com.tomafier.data.local.db.TitleMatchEntity
import com.tomafier.domain.model.MediaType

internal class FakeArticleCache : ArticleCache {
    private var nextId = 1L
    private val articles = mutableMapOf<Long, ArticleEntity>()
    private val refs = mutableMapOf<Long, List<ArticleItemCrossRef>>()
    private val items = mutableMapOf<Pair<MediaType, Int>, MediaItemEntity>()
    private val aliases = mutableMapOf<Triple<String, Int, MediaType>, Int>()

    override suspend fun load(id: Long): CachedArticle? =
        articles[id]?.let { article ->
            val rows =
                refs.getValue(id).map { ref -> CachedRow(ref, items[ref.mediaType to ref.tmdbId]) }
            CachedArticle(article, rows)
        }

    override suspend fun find(url: String, type: MediaType): CachedArticle? =
        articles.values.firstOrNull { it.url == url && it.mediaType == type }?.let { load(it.id) }

    override suspend fun history(): List<ArticleEntity> =
        articles.values.sortedWith(
            compareByDescending<ArticleEntity> { it.parsedAtEpochMs }.thenByDescending { it.id }
        )

    override suspend fun match(titleKey: String, yearKey: Int, type: MediaType): MediaItemEntity? =
        items[type to aliases[Triple(titleKey, yearKey, type)]]

    override suspend fun putMatch(alias: TitleMatchEntity, media: MediaItemEntity) {
        items.putIfAbsent(media.mediaType to media.tmdbId, media)
        aliases[Triple(alias.normalizedTitle, alias.yearKey, alias.mediaType)] = alias.tmdbId
    }

    override suspend fun replace(article: ArticleEntity, items: List<ArticleItemCrossRef>): Long {
        val id = article.id.takeIf { it != 0L } ?: nextId++
        articles[id] = article.copy(id = id)
        refs[id] = items.map { it.copy(articleId = id) }
        return id
    }

    override suspend fun applyRematch(item: ArticleItemCrossRef, media: MediaItemEntity) {
        items.putIfAbsent(media.mediaType to media.tmdbId, media)
        refs[item.articleId] =
            refs.getValue(item.articleId).map { if (it.position == item.position) item else it }
    }

    override suspend fun updateScores(media: List<MediaItemEntity>) {
        media.forEach { items[it.mediaType to it.tmdbId] = it }
    }

    override suspend fun clearScores() {
        items.replaceAll { _, media ->
            media.copy(
                tomatometerScore = null,
                popcornScore = null,
                rtUrl = null,
                ratingsFetchedAtEpochMs = null,
            )
        }
    }
}
