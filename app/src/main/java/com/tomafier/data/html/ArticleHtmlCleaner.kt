package com.tomafier.data.html

import org.jsoup.Jsoup
import org.jsoup.nodes.Element

/** Converts already-loaded HTML to bounded Markdown without fetching any external content. */
object ArticleHtmlCleaner {
    private const val MAX_MARKDOWN_CHARS = 32_000
    private const val HEADINGS = "h1, h2, h3, h4"
    private const val BLOCKS = "$HEADINGS, p, li"
    private const val NOISE =
        "script, style, noscript, svg, iframe, nav, footer, header, aside, form, " +
            ".ad, [class*=advert], [class*=embed], [data-testid~=^(?i)(ad|ads|advert)([-_].*|$)], " +
            ".twitter-tweet, .instagram-media, .tiktok-embed"
    private val boilerplate =
        Regex(
            "^(?:advertisement\\s*[-–—:]?\\s*continue reading below|view full post on\\b)",
            RegexOption.IGNORE_CASE,
        )

    fun clean(html: String): String {
        val document = Jsoup.parse(html)
        document.select(NOISE).remove()
        val root =
            document.selectFirst("article") ?: document.selectFirst("main") ?: document.body()
        val blocks =
            root
                .select(BLOCKS)
                .asSequence()
                .map { prefixFor(it.normalName()) to blockText(it) }
                .filter { (_, text) -> text.isNotBlank() && !boilerplate.containsMatchIn(text) }
        return buildString {
                for ((prefix, text) in blocks) {
                    val separator = if (isEmpty()) "" else "\n\n"
                    val remaining = MAX_MARKDOWN_CHARS - length - separator.length - prefix.length
                    val end = textEnd(text, remaining)
                    if (end > 0) append(separator).append(prefix).append(text, 0, end)
                    if (end < text.length) break
                }
            }
            .trimEnd()
    }

    private fun blockText(element: Element): String =
        when {
            element.normalName() == "li" ->
                // Nested lists and headings are emitted independently in document order.
                element.clone().apply { select("ol, ul, $HEADINGS").remove() }.text()
            element.normalName() == "p" && element.parents().any { it.normalName() == "li" } ->
                "" // The enclosing list item already includes this paragraph.
            else -> element.text()
        }

    private fun prefixFor(tag: String): String =
        when (tag) {
            "h1" -> "# "
            "h2" -> "## "
            "h3" -> "### "
            "h4" -> "#### "
            "li" -> "- "
            else -> ""
        }

    private fun textEnd(text: String, remaining: Int): Int {
        val end = remaining.coerceIn(0, text.length)
        return if (end in 1 until text.length && text[end - 1].isHighSurrogate()) end - 1 else end
    }
}
