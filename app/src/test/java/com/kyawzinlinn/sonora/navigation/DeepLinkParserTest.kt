package com.kyawzinlinn.sonora.navigation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DeepLinkParserTest {

    @Test
    fun parseUri_musifyPlaylist_returnsOpenPlaylist() {
        val result = DeepLinkParser.parseUri("musify://playlist/PL12345_abc-xyz")
        assertEquals(
            ParsedExternalIntent.OpenPlaylist("PL12345_abc-xyz"),
            result
        )
    }

    @Test
    fun parseUri_youtubeWatchUrl_returnsPlayVideo() {
        val result = DeepLinkParser.parseUri("https://www.youtube.com/watch?v=dQw4w9WgXcQ&t=42")
        assertEquals(
            ParsedExternalIntent.PlayVideo("dQw4w9WgXcQ"),
            result
        )
    }

    @Test
    fun parseUri_youtubeMusicPlaylist_returnsOpenPlaylist() {
        val result = DeepLinkParser.parseUri("https://music.youtube.com/playlist?list=RDCLAK5uy_n9Fbdw")
        assertEquals(
            ParsedExternalIntent.OpenPlaylist("RDCLAK5uy_n9Fbdw"),
            result
        )
    }

    @Test
    fun parseUri_youtuBeShortLink_returnsPlayVideo() {
        val result = DeepLinkParser.parseUri("https://youtu.be/dQw4w9WgXcQ?si=abcdef")
        assertEquals(
            ParsedExternalIntent.PlayVideo("dQw4w9WgXcQ"),
            result
        )
    }

    @Test
    fun parseUri_untrustedHost_returnsNull() {
        assertNull(DeepLinkParser.parseUri("https://evil.example.com/watch?v=dQw4w9WgXcQ"))
    }

    @Test
    fun parseUri_invalidVideoIdCharacters_returnsNull() {
        assertNull(DeepLinkParser.parseUri("https://www.youtube.com/watch?v=bad/id!"))
    }

    @Test
    fun parseSharedText_extractsFirstValidYouTubeUrl() {
        val shared = "Check out this song! https://music.youtube.com/watch?v=abc1234_XYZ - amazing"
        assertEquals(
            ParsedExternalIntent.PlayVideo("abc1234_XYZ"),
            DeepLinkParser.parseSharedText(shared)
        )
    }

    @Test
    fun parseSharedText_blankOrMissingUrl_returnsNull() {
        assertNull(DeepLinkParser.parseSharedText("   "))
        assertNull(DeepLinkParser.parseSharedText(null))
        assertNull(DeepLinkParser.parseSharedText("No links here"))
    }

    @Test
    fun parsesYouTubeMusicAlbumLink() {
        assertEquals(
            ParsedExternalIntent.OpenPlaylist("MPREb_abc123XYZ"),
            DeepLinkParser.parseUri("https://music.youtube.com/browse/MPREb_abc123XYZ"),
        )
    }

    @Test
    fun parsesYouTubeMusicArtistLinks() {
        assertEquals(
            ParsedExternalIntent.OpenArtist("UCabcdefghijklmnop"),
            DeepLinkParser.parseUri("https://music.youtube.com/channel/UCabcdefghijklmnop"),
        )
        assertEquals(
            ParsedExternalIntent.OpenArtist("UCabcdefghijklmnop"),
            DeepLinkParser.parseUri("https://music.youtube.com/browse/UCabcdefghijklmnop"),
        )
    }

    @Test
    fun watchLinkWithListPlaysTheSong() {
        assertEquals(
            ParsedExternalIntent.PlayVideo("dQw4w9WgXcQ"),
            DeepLinkParser.parseUri("https://music.youtube.com/watch?v=dQw4w9WgXcQ&list=RDAMVMdQw4w9WgXcQ"),
        )
    }

    @Test
    fun parseUri_sharedMusicPlaylistWithTracking_returnsOpenPlaylist() {
        val result = DeepLinkParser.parseUri("https://music.youtube.com/playlist?list=PLabc123XYZ_-9&si=tracking123")
        assertEquals(ParsedExternalIntent.OpenPlaylist("PLabc123XYZ_-9"), result)
    }

    @Test
    fun parseUri_watchWithPlaylist_opensPlaylistFromThatSong() {
        val result = DeepLinkParser.parseUri("https://music.youtube.com/watch?v=dQw4w9WgXcQ&list=PLabc123XYZ_-9")
        assertEquals(ParsedExternalIntent.OpenPlaylist("PLabc123XYZ_-9", startVideoId = "dQw4w9WgXcQ"), result)
    }

    @Test
    fun parseUri_watchWithAutoMix_playsSingleVideo() {
        val result = DeepLinkParser.parseUri("https://music.youtube.com/watch?v=dQw4w9WgXcQ&list=RDAMVMdQw4w9WgXcQ")
        assertEquals(ParsedExternalIntent.PlayVideo("dQw4w9WgXcQ"), result)
    }

    @Test
    fun parseSharedText_playlistMessage_returnsOpenPlaylist() {
        val result = DeepLinkParser.parseSharedText("Listen to this https://music.youtube.com/playlist?list=PLabc123XYZ_-9 now")
        assertEquals(ParsedExternalIntent.OpenPlaylist("PLabc123XYZ_-9"), result)
    }

    @Test
    fun parseUri_youtubePlaylistPage_returnsOpenPlaylist() {
        val result = DeepLinkParser.parseUri("https://youtube.com/playlist?list=PLabc123XYZ_-9&si=tracking")
        assertEquals(ParsedExternalIntent.OpenPlaylist("PLabc123XYZ_-9"), result)
    }

    @Test
    fun parseUri_youtuBeSongInPlaylist_opensPlaylistFromThatSong() {
        val result = DeepLinkParser.parseUri("https://youtu.be/dQw4w9WgXcQ?list=PLabc123XYZ_-9&si=x")
        assertEquals(ParsedExternalIntent.OpenPlaylist("PLabc123XYZ_-9", startVideoId = "dQw4w9WgXcQ"), result)
    }
}
