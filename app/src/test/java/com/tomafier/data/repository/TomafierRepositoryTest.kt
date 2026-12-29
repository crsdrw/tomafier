package com.tomafier.data.repository

import com.tomafier.data.local.prefs.AppSettings
import com.tomafier.data.remote.dto.ExtractedTitle
import com.tomafier.domain.model.AnalysisStage
import com.tomafier.domain.model.ArticleInput
import com.tomafier.domain.model.CatalogFailure
import com.tomafier.domain.model.CatalogService
import com.tomafier.domain.model.MediaType
import com.tomafier.domain.model.ServiceProblem
import com.tomafier.domain.model.TitleCandidate
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TomafierRepositoryTest {
    @Test
    fun `article cache works offline and match aliases include normalized title year and type`() =
        runTest {
            val fixture = RepositoryFixture()
            val stages = mutableListOf<AnalysisStage>()
            val repo = fixture.repo
            val primary = repo.analyze(article(), onStage = stages::add)
            fixture.settings = AppSettings()
            assertEquals(primary, repo.analyze(article()))
            assertEquals(primary, repo.cachedArticle(primary.article.id))
            assertEquals(
                primary,
                repo.prepareAnalysis(requireNotNull(primary.article.url), MediaType.MOVIE),
            )
            assertEquals(1, fixture.settingsReads)
            assertEquals(AnalysisStage.entries.toList(), stages)

            fixture.settings = configuredSettings()
            fixture.api.titles = listOf(ExtractedTitle(" film   1 ", 2010))
            val sameMatch = repo.analyze(article("/second"))
            assertEquals(primary.items.single().match, sameMatch.items.single().match)
            assertEquals(1, fixture.api.searchCalls.size)
            assertEquals(1, fixture.api.ratingCalls.size)

            fixture.api.titles = listOf(ExtractedTitle("Film 1", null))
            repo.analyze(article("/third"))
            val tv = repo.analyze(article(type = MediaType.TV))
            assertEquals(listOf(2010, null, null), fixture.api.searchCalls.map { it.year })
            assertEquals(listOf("movie", "show"), fixture.api.ratingCalls.map { it.path })
            assertEquals("/show.jpg", tv.items.single().match?.posterPath)
            assertEquals(4, repo.history().size)
        }

    @Test
    fun `a new URL preflights credentials without calling any API`() = runTest {
        val fixture = RepositoryFixture()
        val url = "https://example.test/article"
        assertNull(fixture.repo.prepareAnalysis(url, MediaType.MOVIE))
        fixture.settings = AppSettings()
        val failure =
            runCatching { fixture.repo.prepareAnalysis(url, MediaType.MOVIE) }.exceptionOrNull()
                as CatalogFailure
        assertEquals(ServiceProblem.MISSING_CREDENTIAL, failure.problem)
        assertEquals(CatalogService.OPEN_ROUTER, failure.service)
        assertEquals(0, fixture.api.extractCount)
        assertTrue(fixture.api.searchCalls.isEmpty())
        assertTrue(fixture.api.ratingCalls.isEmpty())
    }

    @Test
    fun `TTL expires at seven days and omitted titles are also cached until then`() = runTest {
        val fixture = RepositoryFixture()
        fixture.api.titles = listOf(ExtractedTitle("Film 1", null), ExtractedTitle("Film 2", null))
        fixture.api.omittedIds = setOf(2)
        val initial = fixture.repo.analyze(article())
        val articleId = initial.article.id
        assertEquals(listOf(90, null), initial.items.map { it.scores.tomatometer })

        fixture.now = ratingTtlMillis - 1
        assertEquals(initial, fixture.repo.refreshRatings(articleId))
        assertEquals(1, fixture.api.ratingCalls.size)
        assertEquals(1, fixture.settingsReads)

        fixture.now++
        fixture.api.failedRatingIds = setOf(1)
        val stale = fixture.repo.refreshRatings(articleId)
        assertEquals(ServiceProblem.QUOTA, stale.ratingsWarning)
        assertEquals(initial.items, stale.items)
        assertEquals(2, fixture.api.ratingCalls.size)

        fixture.api.failedRatingIds = emptySet()
        assertNull(fixture.repo.refreshRatings(articleId).ratingsWarning)
        assertEquals(initial, fixture.repo.refreshRatings(articleId))
        assertEquals(3, fixture.api.ratingCalls.size)
        assertEquals(1, fixture.api.extractCount)
    }

    @Test
    fun `batch refresh deduplicates IDs and retries only stale IDs after a chunk fails`() =
        runTest {
            val fixture = RepositoryFixture()
            fixture.api.titles = (1..202).map { ExtractedTitle("Film $it", null) }
            fixture.api.resolve = { title ->
                title.substringAfterLast(' ').toInt().let { if (it == 202) 1 else it }
            }
            fixture.api.failedRatingIds = setOf(201)
            val result = fixture.repo.analyze(article())
            assertEquals(ServiceProblem.QUOTA, result.ratingsWarning)
            assertEquals(
                listOf((1..200).toList(), listOf(201)),
                fixture.api.ratingCalls.map { it.ids },
            )
            assertEquals((1..201).toList() + 1, result.items.map { it.match?.tmdbId })
            assertEquals(90, result.items.last().scores.tomatometer)
            assertNull(result.items[200].scores.tomatometer)

            fixture.api.failedRatingIds = emptySet()
            val recovered = fixture.repo.refreshRatings(result.article.id)
            assertNull(recovered.ratingsWarning)
            assertEquals(listOf(201), fixture.api.ratingCalls.last().ids)
            assertEquals(3, fixture.api.ratingCalls.size)
            assertTrue(recovered.items.all { it.scores.tomatometer == 90 })
        }

    @Test
    fun `manual rematch survives reordering and is local to its article`() = runTest {
        val fixture = RepositoryFixture()
        val repo = fixture.repo
        fixture.api.titles = listOf(ExtractedTitle("Film 1", null), ExtractedTitle("Film 2", null))
        val initial = repo.analyze(article())
        val manual = TitleCandidate(1, MediaType.TV, "The First Show", null, "/manual.jpg")
        val changed = repo.rematch(initial.article.id, 0, manual)
        assertEquals(manual, changed.items.first().match)
        assertEquals("show", fixture.api.ratingCalls.last().path)

        fixture.api.titles = listOf(ExtractedTitle("Film 2", null), ExtractedTitle("film 1", 2008))
        val reordered = repo.analyze(article(), refresh = true)
        assertEquals(initial.article.id, reordered.article.id)
        assertEquals(manual, reordered.items.last().match)
        assertTrue(reordered.items.last().isManualMatch)
        assertEquals(2, fixture.api.searchCalls.size)
        assertEquals(
            MediaType.MOVIE,
            repo.analyze(article("/another")).items.last().match?.mediaType,
        )

        repo.clearRatingCache()
        assertTrue(
            repo.cachedArticle(initial.article.id)?.items.orEmpty().all {
                it.scores.tomatometer == null
            }
        )
        fixture.api.ratingCalls.clear()
        repo.refreshRatings(initial.article.id)
        assertEquals(
            listOf(RatingCall("movie", listOf(2)), RatingCall("show", listOf(1))),
            fixture.api.ratingCalls,
        )
    }

    @Test
    fun `missing credentials fail before dispatching requests and OpenRouter quota keeps existing article`() =
        runTest {
            val fixture = RepositoryFixture()
            fixture.settings = AppSettings(openRouterKey = "router-test")
            val missing =
                runCatching { fixture.repo.analyze(article()) }.exceptionOrNull() as CatalogFailure
            assertEquals(CatalogService.TMDB, missing.service)
            assertEquals(ServiceProblem.MISSING_CREDENTIAL, missing.problem)
            assertEquals(0, fixture.api.extractCount)
            assertTrue(fixture.repo.history().isEmpty())

            fixture.settings = configuredSettings()
            val saved = fixture.repo.analyze(article())
            fixture.api.failExtraction = true
            val quota =
                runCatching { fixture.repo.analyze(article(), refresh = true) }.exceptionOrNull()
                    as CatalogFailure
            assertEquals(CatalogService.OPEN_ROUTER, quota.service)
            assertEquals(ServiceProblem.QUOTA, quota.problem)
            assertEquals(saved, fixture.repo.cachedArticle(saved.article.id))
        }

    @Test
    fun `unmatched extracted titles are retained with a safe search link`() = runTest {
        val fixture = RepositoryFixture()
        fixture.api.titles = listOf(ExtractedTitle("An Unmatched Film", null))
        val result =
            fixture.repo.analyze(ArticleInput(null, null, "Fixture article text", MediaType.MOVIE))
        val item = result.items.single()
        assertEquals("An Unmatched Film", item.extractedTitle)
        assertNull(item.match)
        assertEquals(
            "https://www.rottentomatoes.com/search?search=An%20Unmatched%20Film",
            item.rottenTomatoesUrl,
        )
        assertTrue(fixture.api.ratingCalls.isEmpty())
        assertEquals(result, fixture.repo.cachedArticle(result.article.id))
    }
}

private fun article(path: String = "/article", type: MediaType = MediaType.MOVIE): ArticleInput =
    ArticleInput("https://example.test$path", "Winter picks", "# Fixture article", type)

private fun configuredSettings() =
    AppSettings(openRouterKey = "router-test", tmdbToken = "tmdb-test", mdbListKey = "mdb-test")

private class RepositoryFixture {
    val api = FakeCatalogApis()
    var settings = configuredSettings()
    var settingsReads = 0
    var now = 0L
    val repo =
        TomafierRepository(
            FakeArticleCache(),
            api.remote,
            {
                settingsReads++
                settings
            },
            { now },
        )
}
