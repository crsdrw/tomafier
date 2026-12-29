package com.tomafier.domain.util

import java.net.URI
import java.net.URISyntaxException

const val ARTICLE_TEXT_LIMIT = 32_000
private const val URL_LIMIT = 4096
private val webLink = Regex("https?://[^\\s<>\"\\p{Cntrl}]+", RegexOption.IGNORE_CASE)

sealed interface ArticleSource {
    data class Page(val url: String) : ArticleSource

    data class Text(val text: String) : ArticleSource
}

fun articleSource(input: String, asText: Boolean): ArticleSource? =
    if (asText) boundedText(input).takeIf { it.isNotBlank() }?.let(ArticleSource::Text)
    else firstArticleUrl(input)?.let(ArticleSource::Page)

fun firstArticleUrl(input: String): String? =
    webLink.find(boundedText(input))?.value?.trimEnd('.', ',', ';', ')', ']', '}')?.takeIf {
        articleUri(it) != null
    }

fun articleUri(url: String): URI? {
    if (url.length > URL_LIMIT || '\\' in url) return null
    val uri =
        try {
            URI(url)
        } catch (_: URISyntaxException) {
            null
        }
    return uri?.takeIf {
        (it.scheme.equals("https", true) || it.scheme.equals("http", true)) &&
            it.host != null &&
            it.rawUserInfo == null
    }
}

fun boundedText(input: String): String =
    input.take(ARTICLE_TEXT_LIMIT).trimEnd { it.isHighSurrogate() }.trim()
