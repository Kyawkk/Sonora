package com.kyawzinlinn.sonora.data.network

import com.kyawzinlinn.sonora.domain.repository.SearchFilter
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** "See all" search pages: every browse result belongs to the requested filter. */
class SearchCategoryParserTest {

    private val json = Json { ignoreUnknownKeys = true }

    private fun item(browseId: String, title: String, pageType: String?): String {
        val config = pageType?.let {
            ""","browseEndpointContextSupportedConfigs":{"browseEndpointContextMusicConfig":{"pageType":"$it"}}"""
        }.orEmpty()
        return """
            {"musicResponsiveListItemRenderer":{
              "flexColumns":[{"musicResponsiveListItemFlexColumnRenderer":{"text":{"runs":[{"text":"$title"}]}}}],
              "navigationEndpoint":{"browseEndpoint":{"browseId":"$browseId"$config}}}}
        """.trimIndent()
    }

    private fun page(vararg items: String) = json.parseToJsonElement(
        """{"contents":{"musicShelfRenderer":{"contents":[${items.joinToString(",")}],
           "continuations":[{"nextContinuationData":{"continuation":"NEXT"}}]}}}""",
    ).jsonObject

    @Test
    fun `artist filter keeps user channels and items without a page type`() {
        val root = page(
            item("UCaaa", "Artist", "MUSIC_PAGE_TYPE_ARTIST"),
            item("UCbbb", "Channel", "MUSIC_PAGE_TYPE_USER_CHANNEL"),
            item("UCccc", "Unknown", null),
        )

        val result = InnerTubeParser.parseSearchResultsPage(root, filter = SearchFilter.ARTISTS)

        assertEquals(listOf("Artist", "Channel", "Unknown"), result.results.artists.map { it.name })
        assertTrue(result.results.playlists.isEmpty())
        assertEquals("NEXT", result.continuation)
    }

    @Test
    fun `album filter keeps albums whose id is not MPREb`() {
        val root = page(item("OLAK5uy_x", "EP", null))

        val result = InnerTubeParser.parseSearchResultsPage(root, filter = SearchFilter.ALBUMS)

        assertEquals(listOf("EP"), result.results.albums.map { it.title })
    }
    private fun song(videoId: String, title: String, subtitleRuns: String) = """
        {"musicResponsiveListItemRenderer":{
          "playlistItemData":{"videoId":"$videoId"},
          "flexColumns":[
            {"musicResponsiveListItemFlexColumnRenderer":{"text":{"runs":[{"text":"$title"}]}}},
            {"musicResponsiveListItemFlexColumnRenderer":{"text":{"runs":[$subtitleRuns]}}}]}}
    """.trimIndent()

    private fun artistRun(name: String, id: String) =
        """{"text":"$name","navigationEndpoint":{"browseEndpoint":{"browseId":"$id"}}}"""

    @Test
    fun `song subtitle skips the type label and keeps every linked artist`() {
        val runs = listOf(
            """{"text":"Song"}""", """{"text":" • "}""",
            artistRun("Floke Rose", "UC1"), """{"text":" & "}""", artistRun("G Fatt", "UC2"),
            """{"text":" • "}""", """{"text":"Album"}""", """{"text":" • "}""", """{"text":"3:21"}""",
        ).joinToString(",")
        val result = InnerTubeParser.parseSearchResultsPage(page(song("v1", "Crush", runs)), filter = SearchFilter.SONGS)

        val parsed = result.results.songs.single()
        assertEquals("Floke Rose & G Fatt", parsed.artist)
        assertEquals("UC1", parsed.artistId)
        assertEquals(201_000L, parsed.durationMs)
    }

    @Test
    fun `unlinked subtitle drops type label and view count`() {
        val runs = listOf(
            """{"text":"Video"}""", """{"text":" • "}""", """{"text":"M3 Music Channel"}""",
            """{"text":" • "}""", """{"text":"2.7K views"}""", """{"text":" • "}""", """{"text":"1:24:43"}""",
        ).joinToString(",")
        val result = InnerTubeParser.parseSearchResultsPage(page(song("v2", "Mix", runs)), filter = SearchFilter.VIDEOS)

        assertEquals("M3 Music Channel", result.results.videos.single().artist)
    }
}
