package com.tomafier.data.local.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import androidx.room.Upsert
import com.tomafier.domain.model.MediaType

@Dao
internal interface ArticleDao {
    @Query("SELECT * FROM articles WHERE id = :id") suspend fun article(id: Long): ArticleEntity?

    @Query("SELECT * FROM articles WHERE url = :url AND mediaType = :type")
    suspend fun find(url: String, type: MediaType): ArticleEntity?

    @Query("SELECT * FROM articles ORDER BY parsedAtEpochMs DESC, id DESC")
    suspend fun history(): List<ArticleEntity>

    @Query(
        """
        SELECT r.*, m.mediaType AS media_mediaType, m.tmdbId AS media_tmdbId,
            m.title AS media_title, m.year AS media_year, m.posterPath AS media_posterPath,
            m.tomatometerScore AS media_tomatometerScore, m.popcornScore AS media_popcornScore,
            m.rtUrl AS media_rtUrl, m.ratingsFetchedAtEpochMs AS media_ratingsFetchedAtEpochMs
        FROM article_items AS r
        LEFT JOIN media_items AS m ON r.tmdbId = m.tmdbId AND r.mediaType = m.mediaType
        WHERE r.articleId = :id ORDER BY r.position
        """
    )
    suspend fun rows(id: Long): List<CachedRow>

    @Insert suspend fun insertArticle(article: ArticleEntity): Long

    @Update suspend fun updateArticle(article: ArticleEntity)

    @Query("DELETE FROM article_items WHERE articleId = :id") suspend fun deleteRows(id: Long)

    @Insert suspend fun insertRows(items: List<ArticleItemCrossRef>)

    @Update suspend fun updateRow(item: ArticleItemCrossRef)
}

@Dao
internal interface MediaDao {
    @Query(
        """
        SELECT m.* FROM title_matches AS t
        JOIN media_items AS m ON t.mediaType = m.mediaType AND t.tmdbId = m.tmdbId
        WHERE t.normalizedTitle = :titleKey AND t.yearKey = :yearKey AND t.mediaType = :type
        """
    )
    suspend fun match(titleKey: String, yearKey: Int, type: MediaType): MediaItemEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE) suspend fun insert(media: MediaItemEntity)

    @Upsert suspend fun upsertAlias(alias: TitleMatchEntity)

    @Update suspend fun updateScores(media: List<MediaItemEntity>)

    @Query(
        """
        UPDATE media_items SET tomatometerScore = NULL, popcornScore = NULL, rtUrl = NULL,
            ratingsFetchedAtEpochMs = NULL
        """
    )
    suspend fun clearScores()
}
