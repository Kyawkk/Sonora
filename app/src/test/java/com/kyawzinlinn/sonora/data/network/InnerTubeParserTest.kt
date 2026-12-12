package com.kyawzinlinn.sonora.data.network

import com.kyawzinlinn.sonora.domain.model.AudioQualityConfig
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class InnerTubeParserTest {

    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun `parseDurationTextToMs handles mm ss and hh mm ss`() {
        assertEquals(0L, InnerTubeParser.parseDurationTextToMs(null))
        assertEquals(0L, InnerTubeParser.parseDurationTextToMs("invalid"))
        assertEquals(225_000L, InnerTubeParser.parseDurationTextToMs("3:45"))
        assertEquals(3_725_000L, InnerTubeParser.parseDurationTextToMs("1:02:05"))
    }

    @Test
    fun `extractBestAudioStreamUrl selects stream matching quality`() {
        val raw = """
            {
              "streamingData": {
                "adaptiveFormats": [
                  {"mimeType": "video/mp4", "bitrate": 500000, "url": "https://example.com/video"},
                  {"mimeType": "audio/mp4", "bitrate": 48000, "url": "https://example.com/low"},
                  {"mimeType": "audio/webm", "bitrate": 128000, "url": "https://example.com/med"},
                  {"mimeType": "audio/webm", "bitrate": 256000, "url": "https://example.com/high"}
                ]
              }
            }
        """.trimIndent()
        val root = json.parseToJsonElement(raw).jsonObject

        assertEquals("https://example.com/low", InnerTubeParser.extractBestAudioStreamUrl(root, AudioQualityConfig.LOW))
        assertEquals("https://example.com/med", InnerTubeParser.extractBestAudioStreamUrl(root, AudioQualityConfig.MEDIUM))
        assertEquals("https://example.com/high", InnerTubeParser.extractBestAudioStreamUrl(root, AudioQualityConfig.HIGH))
    }

    @Test
    fun `extractBestAudioStreamUrl returns null when no audio formats exist`() {
        val root = json.parseToJsonElement("""{"streamingData":{"adaptiveFormats":[]}}""").jsonObject
        assertNull(InnerTubeParser.extractBestAudioStreamUrl(root, AudioQualityConfig.HIGH))
    }

    @Test
    fun `parseSearchResults extracts songs and artists defensively`() {
        val raw = """
            {
              "contents": {
                "musicResponsiveListItemRenderer": {
                  "playlistItemData": {"videoId": "vid123"},
                  "flexColumns": [
                    {"musicResponsiveListItemFlexColumnRenderer": {"text": {"runs": [{"text": "Midnight City"}]}}},
                    {"musicResponsiveListItemFlexColumnRenderer": {"text": {"runs": [{"text": "M83"}, {"text": " • "}, {"text": "4:03"}]}}}
                  ]
                }
              }
            }
        """.trimIndent()
        val root = json.parseToJsonElement(raw).jsonObject
        val results = InnerTubeParser.parseSearchResults(root)

        assertEquals(1, results.songs.size)
        assertEquals("vid123", results.songs.first().id)
        assertEquals("Midnight City", results.songs.first().title)
        assertEquals("M83", results.songs.first().artist)
        assertEquals(243_000L, results.songs.first().durationMs)
    }

    @Test
    fun `parseHomeFeed preserves named shelf categories`() {
        val raw = """
            {
              "contents": {
                "musicCarouselShelfRenderer": {
                  "header": {
                    "musicCarouselShelfBasicHeaderRenderer": {
                      "title": {"runs": [{"text": "Popular now"}]}
                    }
                  },
                  "contents": [
                    {
                      "musicTwoRowItemRenderer": {
                        "title": {"runs": [{"text": "Top 100 Global"}]},
                        "subtitle": {"runs": [{"text": "Chart"}]},
                        "navigationEndpoint": {
                          "browseEndpoint": {"browseId": "VLPL123"}
                        }
                      }
                    }
                  ]
                }
              }
            }
        """.trimIndent()
        val root = json.parseToJsonElement(raw).jsonObject
        val feed = InnerTubeParser.parseHomeFeed(root)

        assertEquals(1, feed.shelves.size)
        assertEquals("Popular now", feed.shelves.first().title)
        assertEquals(1, feed.shelves.first().playlists.size)
        assertEquals("Top 100 Global", feed.shelves.first().playlists.first().title)
    }
}
