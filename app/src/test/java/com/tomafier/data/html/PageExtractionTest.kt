package com.tomafier.data.html

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PageExtractionTest {
    @Test
    fun `decodes a WebView result and retains headings from fixture`() {
        val html = requireNotNull(javaClass.getResource("/sample_listicle.html")).readText()
        val title = "Editor’s \"list\""
        val snapshot = decodeSnapshot(snapshotJson(title, html))
        assertEquals(html, snapshot?.html)
        val page = requireNotNull(snapshot?.cleanArticle())
        assertEquals(title, page.title)
        assertTrue(page.text.contains("## "))
    }

    @Test
    fun `rejects short pages and likely challenge pages before analysis`() {
        val short = decodeSnapshot(snapshotJson("Some article", "<p>One title</p>"))
        assertNotNull(short)
        assertNull(short?.cleanArticle())
        val challenge =
            decodeSnapshot(snapshotJson("Just a moment…", "<p>${"text ".repeat(100)}</p>"))
        assertNull(challenge?.cleanArticle())
    }

    @Test
    fun `rejects non HTTPS malformed and oversized WebView results`() {
        assertNull(decodeSnapshot("null"))
        assertNull(decodeSnapshot("["))
        assertNull(decodeSnapshot("[\"https://example.test\",\"Title\",123]"))
        assertNull(
            decodeSnapshot(snapshotJson("Title", "<p>text</p>", url = "http://example.test"))
        )
        assertNull(decodeSnapshot(snapshotJson("Title", "x".repeat(MAX_HTML_CHARS + 1))))
    }

    private fun snapshotJson(
        title: String,
        html: String,
        url: String = "https://example.test/list/",
    ) = JsonArray(listOf(url, title, html).map(::JsonPrimitive)).toString()
}
