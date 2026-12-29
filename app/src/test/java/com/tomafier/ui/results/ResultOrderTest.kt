package com.tomafier.ui.results

import com.tomafier.domain.model.MediaResult
import com.tomafier.domain.model.RottenTomatoesScores
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ResultOrderTest {
    @Test
    fun `sorting leaves missing scores last and breaks ties by article order`() {
        val items =
            listOf(
                media(3, 95, null),
                media(1, 95, 25),
                media(0, null, 100),
                media(2, 0, null),
                media(4, null, null),
            )
        assertEquals(
            listOf(0, 1, 2, 3, 4),
            items.visibleResults(ResultOrder.ARTICLE, false).map { it.position },
        )
        assertEquals(
            listOf(1, 3, 2, 0, 4),
            items.visibleResults(ResultOrder.CRITICS, false).map { it.position },
        )
        assertEquals(
            listOf(0, 1, 2, 3),
            items.visibleResults(ResultOrder.AUDIENCE, true).map { it.position },
        )
    }

    @Test
    fun `only plain TMDb paths become image requests`() {
        assertEquals("https://image.tmdb.org/t/p/w500/An_Example.jpg", posterUrl("/An_Example.jpg"))
        listOf(
                null,
                "https://example.test/poster.jpg",
                "//other.example/poster.jpg",
                "/../poster.jpg",
                "/poster.jpg?token=x",
            )
            .forEach { assertNull(posterUrl(it)) }
    }

    private fun media(position: Int, critics: Int?, audience: Int?) =
        MediaResult(
            position,
            "Example",
            null,
            null,
            false,
            RottenTomatoesScores(critics, audience),
            "https://www.rottentomatoes.com/",
        )
}
