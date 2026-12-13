package com.kyawzinlinn.sonora.feature.settings

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SignInUrlTest {
    @Test
    fun `google and youtube pages over https are allowed`() {
        assertTrue(isAllowedSignInUrl("https", "accounts.google.com"))
        assertTrue(isAllowedSignInUrl("https", "music.youtube.com"))
        assertTrue(isAllowedSignInUrl("https", "accounts.google.com.vn"))
        assertTrue(isAllowedSignInUrl("https", "ssl.gstatic.com"))
        assertTrue(isAllowedSignInUrl("https", "www.google.co.uk"))
    }

    @Test
    fun `other hosts, look-alikes and plain http are blocked`() {
        assertFalse(isAllowedSignInUrl("http", "accounts.google.com"))
        assertFalse(isAllowedSignInUrl("https", "evil.com"))
        assertFalse(isAllowedSignInUrl("https", "evilgoogle.com"))
        assertFalse(isAllowedSignInUrl("https", "google.com.evil.com"))
        assertFalse(isAllowedSignInUrl("https", "google.evil.com"))
        assertFalse(isAllowedSignInUrl("intent", "accounts.google.com"))
        assertFalse(isAllowedSignInUrl("https", null))
    }
}
