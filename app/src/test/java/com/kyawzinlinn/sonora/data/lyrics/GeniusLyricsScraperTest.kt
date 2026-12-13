package com.kyawzinlinn.sonora.data.lyrics

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GeniusLyricsScraperTest {

    private val page = """
        <html><body>
        <div data-lyrics-container="true" class="Lyrics__Container-x">[Verse 1]<br/>First made-up line<br/>Tom &amp; Jerry&#x27;s second line<br/><br/>[Chorus]<br/><a href="/x"><span>Third made-up line</span></a></div>
        <div data-lyrics-container="true"><div data-exclude-from-selection="true">Contributors list</div>Another block of text here<br/>Last line</div>
        </body></html>
    """.trimIndent()

    @Test
    fun `lyrics blocks are read line by line and decoded`() {
        val text = GeniusLyricsScraper.parseLyrics(page)!!
        assertTrue(text.contains("First made-up line\nTom & Jerry's second line"))
        assertTrue(text.contains("[Chorus]\nThird made-up line"))
        assertTrue(text.contains("Another block of text here\nLast line"))
        assertTrue(!text.contains("Contributors"))
    }

    @Test
    fun `a page without lyrics gives null`() {
        assertNull(GeniusLyricsScraper.parseLyrics("<html><body>nothing</body></html>"))
    }

    @Test
    fun `only a matching song is picked`() {
        val results = Json.parseToJsonElement(
            """[{"title":"Other Song","url":"https://genius.com/a","primary_artist":{"name":"Someone"}},
               {"title":"My Song","url":"https://genius.com/b","primary_artist":{"name":"Some Artist"},"artist_names":"Some Artist"}]""",
        ).let { (it as kotlinx.serialization.json.JsonArray).map { e -> e.jsonObject } }
        assertEquals("https://genius.com/b", GeniusLyricsScraper.pickSongUrl(results, "My Song", "Some Artist"))
        assertNull(GeniusLyricsScraper.pickSongUrl(results, "Unrelated", "Nobody"))
    }

    @Test
    fun `contains matches work but exact matches win`() {
        val results = Json.parseToJsonElement(
            """[{"title":"My Song Remix","url":"https://genius.com/remix","primary_artist":{"name":"Some Artist"}},
               {"title":"My Song","url":"https://genius.com/exact","primary_artist":{"name":"Some Artist"}},
               {"title":"Big Hit Live Version","url":"https://genius.com/live","primary_artist":{"name":"Some Artist"}}]""",
        ).let { (it as kotlinx.serialization.json.JsonArray).map { e -> e.jsonObject } }
        assertEquals("https://genius.com/exact", GeniusLyricsScraper.pickSongUrl(results, "My Song", "Some Artist"))
        assertEquals("https://genius.com/live", GeniusLyricsScraper.pickSongUrl(results, "Big Hit", "Some Artist"))
        assertNull(GeniusLyricsScraper.pickSongUrl(results, "Hit", "Some Artist"))
    }

    @Test
    fun `romanized name in brackets and other scripts still match`() {
        val results = Json.parseToJsonElement(
            """[{"title":"အစားထိုး (A Sar Htoe)","url":"https://genius.com/burmese","primary_artist":{"name":"Bunny Phyoe"},"artist_names":"Bunny Phyoe (Ft. Myet Myet)"}]""",
        ).let { (it as kotlinx.serialization.json.JsonArray).map { e -> e.jsonObject } }
        assertEquals(
            "https://genius.com/burmese",
            GeniusLyricsScraper.pickSongUrl(results, "A Sar Htoe", "Bunny Phyoe"),
        )
        assertEquals(
            "https://genius.com/burmese",
            GeniusLyricsScraper.pickSongUrl(results, "အစားထိုး", "Bunny Phyoe"),
        )
    }
}
