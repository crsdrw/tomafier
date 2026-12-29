package com.tomafier.data.html

import org.junit.Assert.assertEquals
import org.junit.Test

class ArticleHtmlCleanerTest {
    @Test
    fun `listicle keeps headings and copy but strips ads embeds and chrome`() {
        val html =
            requireNotNull(javaClass.getResourceAsStream("/sample_listicle.html"))
                .bufferedReader(Charsets.UTF_8)
                .use { it.readText() }

        assertEquals(
            """
            # Holiday films for a winter night

            If you grew up watching Home Alone, try these picks for your next movie night.

            ## Klaus

            A postman & a toymaker bring a frozen town together.

            ### The Holiday

            Two women swap homes and find more than a change of scenery.

            #### Bonus picks

            - Arthur Christmas

            - Featuring Santa's youngest son
            """
                .trimIndent(),
            ArticleHtmlCleaner.clean(html),
        )
    }

    @Test
    fun `main takes priority over the body when there is no article`() {
        assertEquals(
            "## The main story\n\nText with emphasis.",
            ArticleHtmlCleaner.clean(
                "<p>Outside</p><main><h2>The main story</h2><p>Text with <em>emphasis</em>.</p></main>"
            ),
        )
    }

    @Test
    fun `body is used when there is no article or main`() {
        assertEquals("- A body entry", ArticleHtmlCleaner.clean("<ol><li>A body entry</li></ol>"))
        assertEquals("", ArticleHtmlCleaner.clean("<nav><p>Navigation only</p></nav>"))
    }

    @Test
    fun `output cap includes Markdown and does not split a surrogate pair`() {
        val emoji = "🎬"
        val exactlyFits = "x".repeat(31_995) + emoji
        val wouldSplitEmoji = "x".repeat(31_996)
        assertEquals("## $exactlyFits", ArticleHtmlCleaner.clean("<h2>${exactlyFits}extra</h2>"))
        assertEquals(
            "## $wouldSplitEmoji",
            ArticleHtmlCleaner.clean("<h2>$wouldSplitEmoji$emoji</h2><p>Later text</p>"),
        )
    }
}
