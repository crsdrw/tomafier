package com.tomafier.domain.util

import org.junit.Assert.assertEquals
import org.junit.Test

class RottenTomatoesUrlBuilderTest {
    @Test
    fun `movie and TV paths resolve against the canonical origin`() {
        assertEquals("$ORIGIN/m/jaws", RottenTomatoesUrlBuilder.build(" /m/jaws ", "Jaws"))
        assertEquals(
            "$ORIGIN/tv/the_bear/s01",
            RottenTomatoesUrlBuilder.build("/tv/the_bear/s01", "The Bear"),
        )
    }

    @Test
    fun `full HTTPS URL on the canonical host is preserved`() {
        val url = "$ORIGIN/m/jaws?foo=bar#reviews"
        assertEquals(url, RottenTomatoesUrlBuilder.build("  $url  ", "Jaws"))
    }

    @Test
    fun `invalid values fall back to a UTF-8 query with percent encoded spaces`() {
        val expected = "$ORIGIN/search?search=Am%C3%A9lie%20%2B%20Friends%20%26%20Co%3F"
        listOf(null, "", "5000", "/search?search=other", "/m/invalid%zzz").forEach { invalid ->
            assertEquals(
                expected,
                RottenTomatoesUrlBuilder.build(invalid, "Amélie + Friends & Co?"),
            )
        }
    }

    @Test
    fun `rejects noncanonical authorities and unsafe schemes`() {
        val invalidUrls =
            listOf(
                "https://www.rottentomatoes.com.example/m/jaws",
                "https://www.rottentomatoes.com@other.example/m/jaws",
                "https://other.example@www.rottentomatoes.com/m/jaws",
                "https://www.rottentomatoes.com:8443/m/jaws",
                "http://www.rottentomatoes.com/m/jaws",
                "//other.example/m/jaws",
                "javascript:void(0)",
                "/m/\\other.example",
            )
        invalidUrls.forEach { invalid ->
            assertEquals(
                invalid,
                "$ORIGIN/search?search=Jaws",
                RottenTomatoesUrlBuilder.build(invalid, "Jaws"),
            )
        }
    }

    private companion object {
        const val ORIGIN = "https://www.rottentomatoes.com"
    }
}
