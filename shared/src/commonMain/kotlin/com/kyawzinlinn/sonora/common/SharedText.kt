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
    MSG_QUEUED_DOWNLOAD("Queued \"%s\" for download"),
    MSG_ADDED_TO_QUEUE("Added \"%s\" to queue"),
    MSG_IMPORTED_LOCAL("Imported %d local audio file(s)"),
    MSG_FOUND_LOCAL("Found %d audio file(s) on device"),
}

object SharedTexts {
    /** Set once at app start to look up the translated text (format placeholders as `%s` / `%d`). */
    var resolver: (SharedText, List<Any>) -> String = { text, args -> formatText(text.english, args) }

    fun get(text: SharedText, vararg args: Any): String =
        runCatching { resolver(text, args.toList()) }.getOrNull()?.takeIf { it.isNotEmpty() }
            ?: formatText(text.english, args.toList())

    private fun formatText(template: String, args: List<Any>): String {
        var index = 0
        return Regex("%(\\d+\\$)?[sd]").replace(template) {
            args.getOrNull(index++)?.toString().orEmpty()
        }
    }
}
