package com.kyawzinlinn.sonora.common

import androidx.annotation.StringRes
import com.kyawzinlinn.sonora.R

/** The Android string resource for each shared text (all 8 languages live in res/values-*). */
@StringRes
fun SharedText.stringRes(): Int = when (this) {
    SharedText.ERROR_OFFLINE -> R.string.error_offline
    SharedText.ERROR_NETWORK -> R.string.error_network
    SharedText.ERROR_UNAVAILABLE -> R.string.error_unavailable
    SharedText.ERROR_YOUTUBE_BLOCKED -> R.string.error_youtube_blocked
    SharedText.ERROR_RATE_LIMITED -> R.string.error_rate_limited
    SharedText.ERROR_INVALID -> R.string.error_invalid
    SharedText.ERROR_UNKNOWN -> R.string.error_unknown
    SharedText.ERROR_PLAYLIST_EMPTY -> R.string.error_playlist_empty
    SharedText.ERROR_EMPTY_QUERY -> R.string.error_empty_query
    SharedText.ERROR_INVALID_PLAYLIST -> R.string.error_invalid_playlist
    SharedText.ERROR_INVALID_ARTIST -> R.string.error_invalid_artist
    SharedText.ERROR_INVALID_TRACK -> R.string.error_invalid_track
    SharedText.FALLBACK_FEATURED -> R.string.fallback_featured
    SharedText.MOODS_GENRES_TITLE -> R.string.moods_genres_title
    SharedText.FALLBACK_PLAYLIST -> R.string.fallback_playlist
    SharedText.FALLBACK_ARTIST -> R.string.fallback_artist
    SharedText.SEARCH_FILTER_SONGS -> R.string.search_filter_songs
    SharedText.SEARCH_FILTER_VIDEOS -> R.string.search_videos
    SharedText.SEARCH_FILTER_ARTISTS -> R.string.search_filter_artists
    SharedText.SEARCH_FILTER_ALBUMS -> R.string.search_filter_albums
    SharedText.SEARCH_FILTER_PLAYLISTS -> R.string.search_filter_playlists
    SharedText.MSG_QUEUED_DOWNLOAD -> R.string.msg_queued_download
    SharedText.MSG_ADDED_TO_QUEUE -> R.string.msg_added_to_queue
    SharedText.MSG_IMPORTED_LOCAL -> R.string.msg_imported_local
    SharedText.MSG_FOUND_LOCAL -> R.string.msg_found_local
}

/** Called by the Application: shared code then gets Android's translated strings. */
fun installAndroidSharedTexts() {
    SharedTexts.resolver = { text, args -> AppText.get(text.stringRes(), *args.toTypedArray()) }
}
