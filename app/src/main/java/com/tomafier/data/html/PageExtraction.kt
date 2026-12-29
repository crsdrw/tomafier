package com.tomafier.data.html

import com.tomafier.domain.util.articleUri
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonPrimitive

internal const val MAX_HTML_CHARS = 1_000_000
// A UTF-16 code unit can occupy up to six characters when JSON-escaped.
private const val MAX_SNAPSHOT_JSON_CHARS = 6 * MAX_HTML_CHARS + 30_000

private const val MIN_ARTICLE_CHARS = 300
private const val TITLE_LIMIT = 200
private val challenge =
    Regex(
        "checking your browser|verify (?:that )?you are human|just a moment|access denied|" +
            "enable javascript and cookies|before you continue",
        RegexOption.IGNORE_CASE,
    )

internal data class PageSnapshot(val url: String, val title: String, val html: String)

internal data class CleanPage(val title: String?, val text: String)

internal fun decodeSnapshot(json: String?): PageSnapshot? {
    if (json == null || json.length > MAX_SNAPSHOT_JSON_CHARS) return null
    return try {
        val parts = Json.parseToJsonElement(json) as? JsonArray
        val url =
            parts?.stringAt(0)?.takeIf { articleUri(it)?.scheme.equals("https", ignoreCase = true) }
        val title = parts?.stringAt(1)
        val html = parts?.stringAt(2)?.takeIf { it.length <= MAX_HTML_CHARS }
        if (url != null && title != null && html != null) PageSnapshot(url, title, html) else null
    } catch (_: SerializationException) {
        null
    }
}

private fun JsonArray.stringAt(index: Int): String? =
    (getOrNull(index) as? JsonPrimitive)?.takeIf { it.isString }?.content

internal fun PageSnapshot.cleanArticle(): CleanPage? {
    val text = ArticleHtmlCleaner.clean(html)
    val title = title.trim().take(TITLE_LIMIT).trimEnd { it.isHighSurrogate() }
    if (
        articleUri(url) == null ||
            text.length < MIN_ARTICLE_CHARS ||
            challenge.containsMatchIn(title)
    ) {
        return null
    }
    return CleanPage(title.ifBlank { null }, text)
}
