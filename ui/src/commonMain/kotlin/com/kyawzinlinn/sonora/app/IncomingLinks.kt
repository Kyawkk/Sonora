package com.kyawzinlinn.sonora.app

import com.kyawzinlinn.sonora.link.ExternalLink
import com.kyawzinlinn.sonora.link.ExternalLinkParser
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Where links that open Sonora arrive (a tapped share link, `sonora://` link, or YouTube link).
 * Each platform's entry point calls [offer]; the app shell opens whatever is pending.
 */
object IncomingLinks {
    private val _pending = MutableStateFlow<ExternalLink?>(null)
    val pending: StateFlow<ExternalLink?> = _pending.asStateFlow()

    /** Returns true when [url] was a link Sonora can open. */
    fun offer(url: String): Boolean {
        val link = ExternalLinkParser.parseSharedText(url) ?: return false
        _pending.value = link
        return true
    }

    fun consume() {
        _pending.value = null
    }
}
