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
    SharedText.SEARCH_FILTER_FREE_MUSIC -> R.string.search_filter_free_music
    SharedText.HOME_FREE_MUSIC -> R.string.home_free_music
    SharedText.MSG_QUEUED_DOWNLOAD -> R.string.msg_queued_download
    SharedText.MSG_ADDED_TO_QUEUE -> R.string.msg_added_to_queue
    SharedText.MSG_IMPORTED_LOCAL -> R.string.msg_imported_local
    SharedText.MSG_FOUND_LOCAL -> R.string.msg_found_local
    SharedText.MOOD_CHILL -> R.string.mood_chill
    SharedText.MOOD_FOCUS -> R.string.mood_focus
    SharedText.MOOD_HIP_HOP -> R.string.mood_hip_hop
    SharedText.MOOD_JAZZ -> R.string.mood_jazz
    SharedText.MOOD_LOFI -> R.string.mood_lofi
    SharedText.MOOD_PARTY -> R.string.mood_party
    SharedText.MOOD_POP -> R.string.mood_pop
    SharedText.MOOD_RNB -> R.string.mood_rnb
    SharedText.MOOD_ROCK -> R.string.mood_rock
    SharedText.MOOD_ROMANCE -> R.string.mood_romance
    SharedText.MOOD_SLEEP -> R.string.mood_sleep
    SharedText.MOOD_THROWBACK -> R.string.mood_throwback
    SharedText.MOOD_WORKOUT -> R.string.mood_workout
    SharedText.ERROR_CSV_NO_ROWS -> R.string.error_csv_no_rows
    SharedText.ERROR_PLAYLIST_NAME_REQUIRED -> R.string.error_playlist_name_required
    SharedText.MSG_ALL_DOWNLOADED -> R.string.msg_all_downloaded
    SharedText.MSG_COULDNT_REFRESH -> R.string.msg_couldnt_refresh
    SharedText.MSG_IMPORTED_TRACKS -> R.string.msg_imported_tracks
    SharedText.MSG_PLAYING_ARTIST_RADIO -> R.string.msg_playing_artist_radio
    SharedText.MSG_PLAYING_RADIO -> R.string.msg_playing_radio
    SharedText.MSG_QUEUED_N_DOWNLOADS -> R.string.msg_queued_n_downloads
    SharedText.MSG_RENAMED_PLAYLIST -> R.string.msg_renamed_playlist
    SharedText.SMART_MIX_LIKED_SUBTITLE -> R.string.smart_mix_liked_subtitle
    SharedText.SMART_MIX_MOST_PLAYED -> R.string.smart_mix_most_played
    SharedText.SMART_MIX_OFFLINE_READY -> R.string.smart_mix_offline_ready
    SharedText.SMART_MIX_OFFLINE_SUBTITLE -> R.string.smart_mix_offline_subtitle
    SharedText.SMART_MIX_RECENTLY_ADDED -> R.string.smart_mix_recently_added
    SharedText.SMART_MIX_TRACKS_SUBTITLE -> R.string.smart_mix_tracks_subtitle
    SharedText.SORT_ARTIST -> R.string.sort_artist
    SharedText.SORT_DEFAULT -> R.string.sort_default
    SharedText.SORT_DURATION -> R.string.sort_duration
    SharedText.SORT_TITLE -> R.string.sort_title
}

/** Called by the Application: shared code then gets Android's translated strings. */
fun installAndroidSharedTexts() {
    SharedTexts.resolver = { text, args -> AppText.get(text.stringRes(), *args.toTypedArray()) }
}
