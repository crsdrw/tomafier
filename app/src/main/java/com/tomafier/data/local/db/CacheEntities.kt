package com.tomafier.data.local.db

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.tomafier.domain.model.MediaType

@Entity(tableName = "articles", indices = [Index(value = ["url", "mediaType"], unique = true)])
internal data class ArticleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val url: String?,
    val title: String?,
    val mediaType: MediaType,
    val parsedAtEpochMs: Long,
)

@Entity(tableName = "media_items", primaryKeys = ["mediaType", "tmdbId"])
internal data class MediaItemEntity(
    val mediaType: MediaType,
    val tmdbId: Int,
    val title: String,
    val year: Int?,
    val posterPath: String?,
    val tomatometerScore: Int? = null,
    val popcornScore: Int? = null,
    val rtUrl: String? = null,
    val ratingsFetchedAtEpochMs: Long? = null,
)

@Entity(
    tableName = "article_items",
    primaryKeys = ["articleId", "position"],
    foreignKeys =
        [
            ForeignKey(
                entity = ArticleEntity::class,
                parentColumns = ["id"],
                childColumns = ["articleId"],
                onDelete = ForeignKey.CASCADE,
            ),
            ForeignKey(
                entity = MediaItemEntity::class,
                parentColumns = ["mediaType", "tmdbId"],
                childColumns = ["mediaType", "tmdbId"],
            ),
        ],
    indices = [Index(value = ["mediaType", "tmdbId"])],
)
internal data class ArticleItemCrossRef(
    val articleId: Long = 0,
    val position: Int,
    val normalizedTitle: String,
    val extractedTitle: String,
    val extractedYear: Int?,
    val mediaType: MediaType,
    val tmdbId: Int?,
    val isManualMatch: Boolean = false,
)

/** Separates a search alias from shared canonical metadata; an absent year is encoded as zero. */
@Entity(
    tableName = "title_matches",
    primaryKeys = ["normalizedTitle", "yearKey", "mediaType"],
    foreignKeys =
        [
            ForeignKey(
                entity = MediaItemEntity::class,
                parentColumns = ["mediaType", "tmdbId"],
                childColumns = ["mediaType", "tmdbId"],
            )
        ],
    indices = [Index(value = ["mediaType", "tmdbId"])],
)
internal data class TitleMatchEntity(
    val normalizedTitle: String,
    val yearKey: Int,
    val mediaType: MediaType,
    val tmdbId: Int,
)

internal class CachedRow(
    @Embedded val ref: ArticleItemCrossRef,
    @Embedded(prefix = "media_") val media: MediaItemEntity?,
)

internal class CachedArticle(val article: ArticleEntity, val rows: List<CachedRow>)
