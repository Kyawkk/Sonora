package com.kyawzinlinn.sonora.data.account

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class YouTubeMusicSessionTest {

    @Test
    fun `signature is sha1 of time, sapisid and origin`() {
        assertEquals(
            "ca8c70f4bdddce91f59a5f10a7983f25c34ebdf0",
            YouTubeMusicSession.sapisidHash(1_700_000_000L, "TESTSAPISID", "https://music.youtube.com"),
        )
    }

    @Test
    fun `sapisid is read from a cookie header`() {
        assertEquals("abc123", YouTubeMusicSession.sapisid("SID=x; SAPISID=abc123; HSID=y"))
        assertEquals("zzz", YouTubeMusicSession.sapisid("SID=x; __Secure-3PAPISID=zzz"))
    }

    @Test
    fun `cookies without a session are not usable`() {
        assertNull(YouTubeMusicSession.sapisid("VISITOR_INFO1_LIVE=abc; PREF=f6=40000000"))
        assertNull(YouTubeMusicSession.sapisid("SAPISID="))
        assertNull(YouTubeMusicSession.sapisid(""))
    }

    @Test
    fun `only the signing cookies are kept`() {
        val kept = YouTubeMusicSession.filterCookies(
            "PREF=f6=4; SID=a; VISITOR_INFO1_LIVE=v; SAPISID=b; YSC=y; __Secure-3PAPISID=c; NID=n",
        )
        assertEquals("SID=a; SAPISID=b; __Secure-3PAPISID=c", kept)
        assertEquals("", YouTubeMusicSession.filterCookies("PREF=1; YSC=2"))
    }
}
