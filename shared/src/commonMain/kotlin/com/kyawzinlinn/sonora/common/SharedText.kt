package com.kyawzinlinn.sonora.common

/**
 * Text that shared, non-UI code shows (error messages, fallback titles, filter names). Each app
 * plugs in its own translations through [SharedTexts.resolver]; English is the fallback.
 */
enum class SharedText(val english: String) {
    ERROR_OFFLINE("You're offline."),
    ERROR_NETWORK("Network request failed. Please try again."),
    ERROR_UNAVAILABLE("This track or source is currently unavailable."),
    ERROR_YOUTUBE_BLOCKED("YouTube is temporarily blocking playback on this network. Try again later or switch networks."),
    ERROR_RATE_LIMITED("Too many requests. Please wait a moment."),
    ERROR_INVALID("Invalid request."),
    ERROR_UNKNOWN("Something went wrong."),
    ERROR_PLAYLIST_EMPTY("This playlist has no songs."),
    ERROR_EMPTY_QUERY("Type something to search."),
    ERROR_INVALID_PLAYLIST("This playlist link isn't valid."),
    ERROR_INVALID_ARTIST("This artist link isn't valid."),
    ERROR_INVALID_TRACK("This song link isn't valid."),
    FALLBACK_FEATURED("Featured"),
    MOODS_GENRES_TITLE("Moods & genres"),
    FALLBACK_PLAYLIST("Playlist"),
    FALLBACK_ARTIST("Artist"),
    SEARCH_FILTER_SONGS("Songs"),
    SEARCH_FILTER_VIDEOS("Videos"),
    SEARCH_FILTER_ARTISTS("Artists"),
    SEARCH_FILTER_ALBUMS("Albums"),
    SEARCH_FILTER_PLAYLISTS("Playlists"),
}

object SharedTexts {
    /** Set once at app start to look up the translated text. */
    var resolver: (SharedText) -> String = { it.english }

    fun get(text: SharedText): String =
        runCatching { resolver(text) }.getOrNull()?.takeIf { it.isNotEmpty() } ?: text.english
}
