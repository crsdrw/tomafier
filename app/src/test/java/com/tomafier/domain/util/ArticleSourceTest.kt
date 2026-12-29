package com.tomafier.domain.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ArticleSourceTest {
    @Test
    fun `share text selects first web link and ignores the browser title`() {
        val input =
            "Holiday picks: <https://example.com/watch?q=holiday%20picks> https://example.org/more"
        assertEquals(
            ArticleSource.Page("https://example.com/watch?q=holiday%20picks"),
            articleSource(input, asText = false),
        )
        assertEquals(ArticleSource.Text(input), articleSource(input, asText = true))
        assertEquals(
            "HTTP://example.com/article",
            firstArticleUrl("Read (HTTP://example.com/article)."),
        )
    }

    @Test
    fun `rejects non web and malformed destinations`() {
        val urls =
            listOf(
                "file:///private",
                "javascript:alert(1)",
                "intent://example.com/",
                "https:///oops",
                "https://name@example.com/",
                "https://example.com\\@example.org/",
            )
        urls.forEach { assertNull(it, articleSource(it, asText = false)) }
        assertNull(firstArticleUrl("https://example.org/" + "z".repeat(5000)))
    }

    @Test
    fun `raw input bypasses link extraction and caps without splitting a surrogate pair`() {
        val text = "x".repeat(ARTICLE_TEXT_LIMIT - 1) + "😀"
        assertEquals(ARTICLE_TEXT_LIMIT - 1, boundedText(text).length)
        assertNull(articleSource("  \n", asText = true))
        assertTrue(articleSource("A film guide without links", asText = true) is ArticleSource.Text)
    }
}
