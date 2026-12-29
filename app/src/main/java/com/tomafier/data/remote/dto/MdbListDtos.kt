package com.tomafier.data.remote.dto

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.intOrNull

@Serializable
internal class MdbBatchRequest(val ids: List<Int>) {
    init {
        require(ids.isNotEmpty() && ids.size <= MAX_MDB_BATCH_SIZE && ids.all { it > 0 })
    }
}

internal const val MAX_MDB_BATCH_SIZE = 200
private const val MAX_PERCENT_SCORE = 100

@Serializable
internal class MdbMedia(
    val ids: MdbIds? = null,
    val type: String? = null,
    val ratings: List<MdbRating>? = null,
)

@Serializable internal class MdbIds(val tmdb: Int? = null)

@Serializable
internal class MdbRating(
    val source: String? = null,
    val score: JsonElement? = null,
    val url: JsonElement? = null,
) {
    fun validScore(): Int? =
        (score as? JsonPrimitive)
            ?.takeUnless { it.isString }
            ?.intOrNull
            ?.takeIf { it in 0..MAX_PERCENT_SCORE }

    fun urlText(): String? = (url as? JsonPrimitive)?.takeIf { it.isString }?.content
}
