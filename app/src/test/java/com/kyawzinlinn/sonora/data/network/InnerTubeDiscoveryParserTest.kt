package com.kyawzinlinn.sonora.data.network

import com.kyawzinlinn.sonora.domain.model.ArtistSummary
import com.kyawzinlinn.sonora.domain.model.PlaylistSummary
import com.kyawzinlinn.sonora.domain.model.SongItem
import com.kyawzinlinn.sonora.domain.repository.BrowseCategory
import com.kyawzinlinn.sonora.domain.repository.HomeFeed
import com.kyawzinlinn.sonora.domain.repository.HomeShelf
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Parsers for the YouTube Music discovery responses: home chips, Moods & genres, radio. */
class InnerTubeDiscoveryParserTest {

    private val json = Json { ignoreUnknownKeys = true }

    private fun parse(raw: String) = json.parseToJsonElement(raw).jsonObject

    @Test
    fun `parseHomeChips keeps chips with params and drops the All chip`() {
        val root = parse(
            """
            {"header":{"chipCloudRenderer":{"chips":[
              {"chipCloudChipRenderer":{"text":{"runs":[{"text":"All"}]},
                "navigationEndpoint":{"browseEndpoint":{"browseId":"FEmusic_home"}}}},
              {"chipCloudChipRenderer":{"text":{"runs":[{"text":"Relax"}]},
                "navigationEndpoint":{"browseEndpoint":{"browseId":"FEmusic_home","params":"relax_p"}}}},
              {"chipCloudChipRenderer":{"text":{"runs":[{"text":"relax"}]},
                "navigationEndpoint":{"browseEndpoint":{"browseId":"FEmusic_home","params":"dup"}}}},
              {"chipCloudChipRenderer":{"text":{"runs":[{"text":"Workout"}]},
                "navigationEndpoint":{"browseEndpoint":{"browseId":"FEmusic_home","params":"workout_p"}}}}
            ]}}}
            """.trimIndent(),
        )

        val chips = InnerTubeParser.parseHomeChips(root)

        assertEquals(listOf("Relax", "Workout"), chips.map { it.title })
        assertEquals("relax_p", chips.first().params)
        assertEquals("FEmusic_home", chips.first().browseId)
    }

    @Test
    fun `parseMoodsAndGenres reads each grid as a titled section`() {
        val root = parse(
            """
            {"contents":{"sectionListRenderer":{"contents":[
              {"gridRenderer":{
                "header":{"gridHeaderRenderer":{"title":{"runs":[{"text":"Moods & moments"}]}}},
                "items":[
                  {"musicNavigationButtonRenderer":{"buttonText":{"runs":[{"text":"Chill"}]},
                    "solid":{"leftStripeColor":4282664004},
                    "clickCommand":{"browseEndpoint":{"browseId":"FEmusic_moods_and_genres_category","params":"chill"}}}},
                  {"musicNavigationButtonRenderer":{"buttonText":{"runs":[{"text":"chill"}]},
                    "clickCommand":{"browseEndpoint":{"browseId":"FEmusic_moods_and_genres_category","params":"dup"}}}},
                  {"musicNavigationButtonRenderer":{"buttonText":{"runs":[{"text":"No endpoint"}]}}}
                ]}},
              {"gridRenderer":{
                "header":{"gridHeaderRenderer":{"title":{"runs":[{"text":"Genres"}]}}},
                "items":[
                  {"musicNavigationButtonRenderer":{"buttonText":{"runs":[{"text":"Pop"}]},
                    "clickCommand":{"browseEndpoint":{"browseId":"FEmusic_moods_and_genres_category","params":"pop"}}}}
                ]}}
            ]}}}
            """.trimIndent(),
        )

        val sections = InnerTubeParser.parseMoodsAndGenres(root)

        assertEquals(listOf("Moods & moments", "Genres"), sections.map { it.title })
        val chill = sections[0].categories.single()
        assertEquals("Chill", chill.title)
        assertEquals("chill", chill.params)
        assertEquals(4282664004L, chill.colorArgb)
        assertNull(sections[1].categories.single().colorArgb)
    }

    @Test
    fun `parseMoodsAndGenres falls back to loose buttons when there are no grids`() {
        val root = parse(
            """
            {"contents":[
              {"musicNavigationButtonRenderer":{"buttonText":{"runs":[{"text":"Jazz"}]},
                "clickCommand":{"browseEndpoint":{"browseId":"FEmusic_moods_and_genres_category","params":"jazz"}}}}
            ]}
            """.trimIndent(),
        )

        val sections = InnerTubeParser.parseMoodsAndGenres(root)

        assertEquals(1, sections.size)
        assertEquals(listOf("Jazz"), sections.single().categories.map { it.title })
    }

    @Test
    fun `parseMoodsAndGenres returns empty for an unrelated page`() {
        assertTrue(InnerTubeParser.parseMoodsAndGenres(parse("""{"contents":{}}""")).isEmpty())
    }

    @Test
    fun `parseRadio reads songs with artist and album ids and removes duplicates`() {
        val root = parse(
            """
            {"contents":{"playlistPanelRenderer":{"contents":[
              {"playlistPanelVideoRenderer":{"videoId":"v1",
                "title":{"runs":[{"text":"Hello"}]},
                "longBylineText":{"runs":[
                  {"text":"Adele","navigationEndpoint":{"browseEndpoint":{"browseId":"UCadele"}}},
                  {"text":" • "},
                  {"text":"25","navigationEndpoint":{"browseEndpoint":{"browseId":"MPREb_25"}}},
                  {"text":" • "},
                  {"text":"2015"}]},
                "lengthText":{"runs":[{"text":"4:55"}]}}},
              {"playlistPanelVideoRenderer":{"videoId":"v1","title":{"runs":[{"text":"Hello"}]}}},
              {"playlistPanelVideoRenderer":{"title":{"runs":[{"text":"No id"}]}}},
              {"playlistPanelVideoRenderer":{"videoId":"v2","title":{"runs":[{"text":"Skyfall"}]},
                "longBylineText":{"runs":[{"text":"Adele"}]}}}
            ]}}}
            """.trimIndent(),
        )

        val songs = InnerTubeParser.parseRadio(root)

        assertEquals(listOf("v1", "v2"), songs.map { it.id })
        val hello = songs.first()
        assertEquals("Hello", hello.title)
        assertEquals("Adele", hello.artist)
        assertEquals("UCadele", hello.artistId)
        assertEquals("MPREb_25", hello.albumId)
        assertEquals(295_000L, hello.durationMs)
        assertNull(songs[1].artistId)
        assertNull(songs[1].albumId)
    }

    @Test
    fun `home feed survives a JSON round trip for the offline cache`() {
        val cacheJson = Json { ignoreUnknownKeys = true; explicitNulls = false; coerceInputValues = true }
        val feed = HomeFeed(
            shelves = listOf(
                HomeShelf(
                    id = "s1",
                    title = "Quick picks",
                    playlists = listOf(PlaylistSummary(id = "p1", title = "Mix", isAlbum = true, trackCount = 12)),
                    songs = listOf(SongItem(id = "v1", title = "Hello", artist = "Adele", artistId = "UCadele", durationMs = 1L)),
                    artists = listOf(ArtistSummary(id = "UCadele", name = "Adele")),
                ),
            ),
            moodChips = listOf(BrowseCategory(title = "Relax", browseId = "FEmusic_home", params = "p", colorArgb = 42L)),
        )

        val restored = cacheJson.decodeFromString(
            HomeFeed.serializer(),
            cacheJson.encodeToString(HomeFeed.serializer(), feed),
        )

        assertEquals(feed, restored)
    }

    @Test
    fun `home feed cache ignores fields from a newer or older app version`() {
        val cacheJson = Json { ignoreUnknownKeys = true; explicitNulls = false; coerceInputValues = true }
        val restored = cacheJson.decodeFromString(
            HomeFeed.serializer(),
            """{"shelves":[{"id":"s","title":"T","somethingNew":true}],"unknown":1}""",
        )
        assertEquals("T", restored.shelves.single().title)
        assertTrue(restored.moodChips.isEmpty())
    }
}
