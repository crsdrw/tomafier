package com.tomafier.data.remote

import com.tomafier.data.remote.dto.ExtractedTitle
import com.tomafier.domain.model.CatalogFailure
import com.tomafier.domain.model.CatalogService
import com.tomafier.domain.model.MediaType
import com.tomafier.domain.model.ServiceProblem
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CatalogClientsTest {
    @Test
    fun `OpenRouter sends strict non streaming schema and reads deduplicated titles`() =
        runBlocking {
            FixtureHttp { StubReply(fixture("openrouter-titles.json")) }
                .use { http ->
                    val titles =
                        http.catalog.extract(
                            "router-test",
                            "test/model",
                            MediaType.TV,
                            "## Winter Signal",
                        )
                    assertEquals(
                        listOf(
                            ExtractedTitle("Winter Signal", 2008),
                            ExtractedTitle("Sound of Snow", null),
                        ),
                        titles,
                    )
                    val request = http.requests.single()
                    assertEquals(
                        "https://openrouter.ai/api/v1/chat/completions",
                        request.url.toString(),
                    )
                    assertEquals("POST", request.method)
                    assertEquals("Bearer router-test", request.header("Authorization"))
                    val payload = wireJson.parseToJsonElement(request.bodyText()).jsonObject
                    assertEquals("test/model", payload["model"]?.jsonPrimitive?.content)
                    assertEquals("false", payload["stream"]?.toString())
                    assertEquals("10000", payload["max_completion_tokens"]?.toString())
                    val format = requireNotNull(payload["response_format"]).jsonObject
                    assertEquals("json_schema", format["type"]?.jsonPrimitive?.content)
                    assertEquals(
                        "true",
                        format["json_schema"]?.jsonObject?.get("strict")?.toString(),
                    )
                    assertEquals(
                        "true",
                        payload["provider"]?.jsonObject?.get("require_parameters")?.toString(),
                    )
                    assertEquals(
                        "response-healing",
                        payload["plugins"]
                            ?.jsonArray
                            ?.single()
                            ?.jsonObject
                            ?.get("id")
                            ?.jsonPrimitive
                            ?.content,
                    )
                    val messages = requireNotNull(payload["messages"]).jsonArray
                    assertTrue(
                        messages.first().jsonObject["content"].toString().contains("TV shows")
                    )
                    assertEquals(
                        "## Winter Signal",
                        messages.last().jsonObject["content"]?.jsonPrimitive?.content,
                    )
                }
        }

    @Test
    fun `OpenRouter sends bounded Unicode input and rejects truncated completions`() = runBlocking {
        val fixture = fixture("openrouter-titles.json").replace("\"stop\"", "\"length\"")
        FixtureHttp { StubReply(fixture) }
            .use { http ->
                val prefix = "a".repeat(31_999)
                val failure =
                    runCatching {
                            http.catalog.extract(
                                "router-test",
                                "test/model",
                                MediaType.MOVIE,
                                "$prefix🎬end",
                            )
                        }
                        .exceptionOrNull() as CatalogFailure
                assertEquals(CatalogService.OPEN_ROUTER, failure.service)
                assertEquals(ServiceProblem.INVALID_RESPONSE, failure.problem)
                val payload =
                    wireJson.parseToJsonElement(http.requests.single().bodyText()).jsonObject
                val user = requireNotNull(payload["messages"]).jsonArray.last().jsonObject
                assertEquals(prefix, user["content"]?.jsonPrimitive?.content)
            }
    }

    @Test
    fun `TMDb retries empty year search and ranks exact title before year and popularity`() =
        runBlocking {
            FixtureHttp { request ->
                    val json =
                        when {
                            request.url.queryParameter("first_air_date_year") != null ->
                                """{"results":[]}"""
                            request.url.encodedPath == "/3/search/tv" -> fixture("tmdb-tv.json")
                            else -> fixture("tmdb-movies.json")
                        }
                    StubReply(json)
                }
                .use { http ->
                    val tv = http.catalog.search("tmdb-test", MediaType.TV, "winter signal", 2008)
                    val movies =
                        http.catalog.search("tmdb-test", MediaType.MOVIE, "Sound of Snow", 2011)
                    assertEquals(listOf(27, 20, 21, 19), tv.map { it.tmdbId })
                    assertEquals("/signal.jpg", tv.first().posterPath)
                    assertNull(tv[2].posterPath)
                    assertNull(tv[2].year)
                    assertEquals(2011, movies.single().year)
                    val (restricted, unrestricted, movie) = http.requests.toList()
                    assertEquals("2008", restricted.url.queryParameter("first_air_date_year"))
                    assertEquals("winter signal", unrestricted.url.queryParameter("query"))
                    assertNull(unrestricted.url.queryParameter("first_air_date_year"))
                    assertEquals(
                        "https://api.themoviedb.org/3/search/movie",
                        movie.url.toString().substringBefore('?'),
                    )
                    assertEquals("2011", movie.url.queryParameter("year"))
                    assertTrue(
                        http.requests.all { it.header("Authorization") == "Bearer tmdb-test" }
                    )
                }
        }

    @Test
    fun `MDBList matches nested IDs and ignores absent nonnumeric and invalid scores`() =
        runBlocking {
            FixtureHttp { StubReply(fixture("mdblist-tv.json")) }
                .use { http ->
                    val ratings = http.catalog.ratings("mdb-test", MediaType.TV, listOf(27, 20, 21))
                    assertEquals(setOf(27, 20), ratings.keys)
                    assertEquals(97, ratings[27]?.tomatometer)
                    assertEquals(0, ratings[27]?.popcornmeter)
                    assertNull(ratings[20]?.tomatometer)
                    assertNull(ratings[20]?.popcornmeter)
                    assertEquals(
                        "https://www.rottentomatoes.com/tv/winter_signal",
                        ratings[27]?.url("Winter Signal"),
                    )
                    assertEquals(
                        "https://www.rottentomatoes.com/search?search=Winter%20Signal",
                        ratings[20]?.url("Winter Signal"),
                    )
                    val request = http.requests.single()
                    assertEquals(
                        "https://api.mdblist.com/tmdb/show/?apikey=mdb-test",
                        request.url.toString(),
                    )
                    assertEquals("POST", request.method)
                    assertEquals("""{"ids":[27,20,21]}""", request.bodyText())
                }
        }

    @Test
    fun `HTTP errors expose only service and reason not URL or response body`() = runBlocking {
        FixtureHttp { StubReply("""{"error":"private-body"}""", 429) }
            .use { http ->
                val failure =
                    runCatching { http.catalog.ratings("private-key", MediaType.MOVIE, listOf(34)) }
                        .exceptionOrNull() as CatalogFailure
                assertEquals(CatalogService.MDB_LIST, failure.service)
                assertEquals(ServiceProblem.QUOTA, failure.problem)
                assertFalse(failure.toString().contains("private"))
                assertNull(failure.cause)
                assertEquals(1, http.requests.size)
            }
    }
}
