package com.tomafier.data.local.db

import androidx.room.withTransaction
import com.tomafier.domain.model.MediaType

internal class RoomArticleCache(private val db: TomafierDatabase) : ArticleCache {
    private val articles = db.articleDao()
    private val media = db.mediaDao()

    override suspend fun load(id: Long): CachedArticle? =
        db.withTransaction { articles.article(id)?.let { CachedArticle(it, articles.rows(it.id)) } }

    override suspend fun find(url: String, type: MediaType): CachedArticle? =
        db.withTransaction {
            articles.find(url, type)?.let { CachedArticle(it, articles.rows(it.id)) }
        }

    override suspend fun history(): List<ArticleEntity> = articles.history()

    override suspend fun match(titleKey: String, yearKey: Int, type: MediaType): MediaItemEntity? =
        media.match(titleKey, yearKey, type)

    override suspend fun putMatch(alias: TitleMatchEntity, media: MediaItemEntity): Unit =
        db.withTransaction {
            this.media.insert(media)
            this.media.upsertAlias(alias)
        }

    override suspend fun replace(article: ArticleEntity, items: List<ArticleItemCrossRef>): Long =
        db.withTransaction {
            val id =
                if (article.id == 0L) articles.insertArticle(article)
                else article.id.also { articles.updateArticle(article) }
            articles.deleteRows(id)
            articles.insertRows(items.map { it.copy(articleId = id) })
            id
        }

    override suspend fun applyRematch(item: ArticleItemCrossRef, media: MediaItemEntity): Unit =
        db.withTransaction {
            this.media.insert(media)
            articles.updateRow(item)
        }

    override suspend fun updateScores(media: List<MediaItemEntity>) = this.media.updateScores(media)

    override suspend fun clearScores() = media.clearScores()
}
