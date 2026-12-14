package com.kyawzinlinn.sonora.navigation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ShareLinkTest {

    private val id = "dQw4w9WgXcQ"

    @Test
    fun `round trip returns the same id and hides it`() {
        val code = ShareLink.encode(id)!!
        assertEquals(30, code.length)
        assertFalse(code.contains(id))
        assertEquals(id, ShareLink.decode(code))
    }

    @Test
    fun `same id always gives the same link`() {
        assertEquals(ShareLink.encode(id), ShareLink.encode(id))
    }

    @Test
    fun `ids with dashes and underscores work`() {
        val odd = "a-_B9z-_0Q1"
        assertEquals(odd, ShareLink.decode(ShareLink.encode(odd)!!))
    }

    @Test
    fun `altered or invented codes are rejected`() {
        val code = ShareLink.encode(id)!!
        val flipped = code.take(5) + (if (code[5] == 'A') 'B' else 'A') + code.drop(6)
        assertNull(ShareLink.decode(flipped))
        assertNull(ShareLink.decode(code.dropLast(1)))
        assertNull(ShareLink.decode(code + "A"))
        assertNull(ShareLink.decode(""))
        assertNull(ShareLink.decode("not a code!"))
        assertNull(ShareLink.decode("A".repeat(30)))
    }

    @Test
    fun `ids that cannot be shared this way give no link`() {
        assertNull(ShareLink.encode("local:123"))
        assertNull(ShareLink.encode("short"))
        assertNull(ShareLink.urlFor("local:123"))
    }

    @Test
    fun `parser opens a share link as a song and ignores bad ones`() {
        val url = ShareLink.urlFor(id)!!
        assertTrue(url.startsWith("https://${ShareLink.HOST}/s/"))
        assertEquals(ParsedExternalIntent.PlayVideo(id), DeepLinkParser.parseUri(url))
        assertNotNull(DeepLinkParser.parseSharedText("Song — Artist\n$url"))
        assertNull(DeepLinkParser.parseUri("https://${ShareLink.HOST}/s/AAAAAAAAAAAAAAAAAAAAAAAAAAAAAA"))
        assertNull(DeepLinkParser.parseUri("https://${ShareLink.HOST}/other"))
        assertNull(DeepLinkParser.parseUri("http://${ShareLink.HOST}/s/" + ShareLink.encode(id)))
    }
}
