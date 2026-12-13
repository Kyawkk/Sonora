package com.kyawzinlinn.sonora.data.network

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class YouTubeLyricsParserTest {
    private fun obj(s: String) = Json.parseToJsonElement(s).jsonObject

    @Test
    fun `lyrics page id is read from the next answer`() {
        val root = obj(
            """{"tabs":[{"tabRenderer":{"endpoint":{"browseEndpoint":{"browseId":"MPLYt_abc"}}}},
               {"tabRenderer":{"endpoint":{"browseEndpoint":{"browseId":"MPRE_other"}}}}]}""",
        )
        assertEquals("MPLYt_abc", InnerTubeParser.parseLyricsBrowseId(root))
        assertNull(InnerTubeParser.parseLyricsBrowseId(obj("""{"a":{"browseEndpoint":{"browseId":"UC123"}}}""")))
    }

    @Test
    fun `plain lyrics and source are read`() {
        val root = obj(
            """{"c":{"musicDescriptionShelfRenderer":{"description":{"runs":[{"text":"made-up line one\nline two"}]},
               "footer":{"runs":[{"text":"Source: Someone"}]}}}}""",
        )
        assertEquals("made-up line one\nline two" to "Source: Someone", InnerTubeParser.parsePlainLyrics(root))
    }

    @Test
    fun `timed lyrics are read in time order`() {
        val root = obj(
            """{"x":{"lyricsData":{"timedLyricsData":[
                {"lyricLine":"second","cueRange":{"startTimeMilliseconds":"4000","endTimeMilliseconds":"6000"}},
                {"lyricLine":"first","cueRange":{"startTimeMilliseconds":"1500","endTimeMilliseconds":"3900"}},
                {"lyricLine":"","cueRange":{"startTimeMilliseconds":"7000"}}]}}}""",
        )
        assertEquals(listOf(1500L to "first", 4000L to "second"), InnerTubeParser.parseTimedLyrics(root))
    }
}
