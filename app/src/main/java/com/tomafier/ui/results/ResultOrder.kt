package com.tomafier.ui.results

import com.tomafier.domain.model.MediaResult

internal enum class ResultOrder {
    ARTICLE,
    CRITICS,
    AUDIENCE,
}

internal fun List<MediaResult>.visibleResults(
    order: ResultOrder,
    hideUnrated: Boolean,
): List<MediaResult> {
    val filtered =
        if (hideUnrated) filter { it.scores.tomatometer != null || it.scores.popcornmeter != null }
        else this
    return when (order) {
        ResultOrder.ARTICLE -> filtered.sortedBy { it.position }
        ResultOrder.CRITICS ->
            filtered.sortedWith(
                compareByDescending<MediaResult> { it.scores.tomatometer }.thenBy { it.position }
            )
        ResultOrder.AUDIENCE ->
            filtered.sortedWith(
                compareByDescending<MediaResult> { it.scores.popcornmeter }.thenBy { it.position }
            )
    }
}

private val posterPath = Regex("/[A-Za-z0-9_-]+\\.(?:jpg|jpeg|png|webp)")

internal fun posterUrl(path: String?): String? =
    path?.takeIf(posterPath::matches)?.let { "https://image.tmdb.org/t/p/w500$it" }
