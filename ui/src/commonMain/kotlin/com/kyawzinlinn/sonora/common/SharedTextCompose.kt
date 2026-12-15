package com.kyawzinlinn.sonora.common

import com.kyawzinlinn.sonora.core.designsystem.resources.Res
import com.kyawzinlinn.sonora.core.designsystem.resources.error_offline
import com.kyawzinlinn.sonora.core.designsystem.resources.error_network
import com.kyawzinlinn.sonora.core.designsystem.resources.error_unavailable
import com.kyawzinlinn.sonora.core.designsystem.resources.error_youtube_blocked
import com.kyawzinlinn.sonora.core.designsystem.resources.error_rate_limited
import com.kyawzinlinn.sonora.core.designsystem.resources.error_invalid
import com.kyawzinlinn.sonora.core.designsystem.resources.error_unknown
import com.kyawzinlinn.sonora.core.designsystem.resources.error_playlist_empty
import com.kyawzinlinn.sonora.core.designsystem.resources.error_empty_query
import com.kyawzinlinn.sonora.core.designsystem.resources.error_invalid_playlist
import com.kyawzinlinn.sonora.core.designsystem.resources.error_invalid_artist
import com.kyawzinlinn.sonora.core.designsystem.resources.error_invalid_track
import com.kyawzinlinn.sonora.core.designsystem.resources.fallback_featured
import com.kyawzinlinn.sonora.core.designsystem.resources.moods_genres_title
import com.kyawzinlinn.sonora.core.designsystem.resources.fallback_playlist
import com.kyawzinlinn.sonora.core.designsystem.resources.fallback_artist
import com.kyawzinlinn.sonora.core.designsystem.resources.search_filter_songs
import com.kyawzinlinn.sonora.core.designsystem.resources.search_videos
import com.kyawzinlinn.sonora.core.designsystem.resources.search_filter_artists
import com.kyawzinlinn.sonora.core.designsystem.resources.search_filter_albums
import com.kyawzinlinn.sonora.core.designsystem.resources.search_filter_playlists
import com.kyawzinlinn.sonora.core.designsystem.resources.search_filter_free_music
import com.kyawzinlinn.sonora.core.designsystem.resources.home_free_music
import com.kyawzinlinn.sonora.core.designsystem.resources.msg_queued_download
import com.kyawzinlinn.sonora.core.designsystem.resources.msg_added_to_queue
import com.kyawzinlinn.sonora.core.designsystem.resources.msg_imported_local
import com.kyawzinlinn.sonora.core.designsystem.resources.msg_found_local
import com.kyawzinlinn.sonora.core.designsystem.resources.mood_chill
import com.kyawzinlinn.sonora.core.designsystem.resources.mood_focus
import com.kyawzinlinn.sonora.core.designsystem.resources.mood_hip_hop
import com.kyawzinlinn.sonora.core.designsystem.resources.mood_jazz
import com.kyawzinlinn.sonora.core.designsystem.resources.mood_lofi
import com.kyawzinlinn.sonora.core.designsystem.resources.mood_party
import com.kyawzinlinn.sonora.core.designsystem.resources.mood_pop
import com.kyawzinlinn.sonora.core.designsystem.resources.mood_rnb
import com.kyawzinlinn.sonora.core.designsystem.resources.mood_rock
import com.kyawzinlinn.sonora.core.designsystem.resources.mood_romance
import com.kyawzinlinn.sonora.core.designsystem.resources.mood_sleep
import com.kyawzinlinn.sonora.core.designsystem.resources.mood_throwback
import com.kyawzinlinn.sonora.core.designsystem.resources.mood_workout
import com.kyawzinlinn.sonora.core.designsystem.resources.error_csv_no_rows
import com.kyawzinlinn.sonora.core.designsystem.resources.error_playlist_name_required
import com.kyawzinlinn.sonora.core.designsystem.resources.msg_all_downloaded
import com.kyawzinlinn.sonora.core.designsystem.resources.msg_couldnt_refresh
import com.kyawzinlinn.sonora.core.designsystem.resources.msg_imported_tracks
import com.kyawzinlinn.sonora.core.designsystem.resources.msg_playing_artist_radio
import com.kyawzinlinn.sonora.core.designsystem.resources.msg_playing_radio
import com.kyawzinlinn.sonora.core.designsystem.resources.msg_queued_n_downloads
import com.kyawzinlinn.sonora.core.designsystem.resources.msg_renamed_playlist
import com.kyawzinlinn.sonora.core.designsystem.resources.smart_mix_liked_subtitle
import com.kyawzinlinn.sonora.core.designsystem.resources.smart_mix_most_played
import com.kyawzinlinn.sonora.core.designsystem.resources.smart_mix_offline_ready
import com.kyawzinlinn.sonora.core.designsystem.resources.smart_mix_offline_subtitle
import com.kyawzinlinn.sonora.core.designsystem.resources.smart_mix_recently_added
import com.kyawzinlinn.sonora.core.designsystem.resources.smart_mix_tracks_subtitle
import com.kyawzinlinn.sonora.core.designsystem.resources.sort_artist
import com.kyawzinlinn.sonora.core.designsystem.resources.sort_default
import com.kyawzinlinn.sonora.core.designsystem.resources.sort_duration
import com.kyawzinlinn.sonora.core.designsystem.resources.sort_title
import org.jetbrains.compose.resources.StringResource

/** The shared string resource (all 8 languages) for each shared text, for Compose screens. */
fun SharedText.composeString(): StringResource = when (this) {
    SharedText.ERROR_OFFLINE -> Res.string.error_offline
    SharedText.ERROR_NETWORK -> Res.string.error_network
    SharedText.ERROR_UNAVAILABLE -> Res.string.error_unavailable
    SharedText.ERROR_YOUTUBE_BLOCKED -> Res.string.error_youtube_blocked
    SharedText.ERROR_RATE_LIMITED -> Res.string.error_rate_limited
    SharedText.ERROR_INVALID -> Res.string.error_invalid
    SharedText.ERROR_UNKNOWN -> Res.string.error_unknown
    SharedText.ERROR_PLAYLIST_EMPTY -> Res.string.error_playlist_empty
    SharedText.ERROR_EMPTY_QUERY -> Res.string.error_empty_query
    SharedText.ERROR_INVALID_PLAYLIST -> Res.string.error_invalid_playlist
    SharedText.ERROR_INVALID_ARTIST -> Res.string.error_invalid_artist
    SharedText.ERROR_INVALID_TRACK -> Res.string.error_invalid_track
    SharedText.FALLBACK_FEATURED -> Res.string.fallback_featured
    SharedText.MOODS_GENRES_TITLE -> Res.string.moods_genres_title
    SharedText.FALLBACK_PLAYLIST -> Res.string.fallback_playlist
    SharedText.FALLBACK_ARTIST -> Res.string.fallback_artist
    SharedText.SEARCH_FILTER_SONGS -> Res.string.search_filter_songs
    SharedText.SEARCH_FILTER_VIDEOS -> Res.string.search_videos
    SharedText.SEARCH_FILTER_ARTISTS -> Res.string.search_filter_artists
    SharedText.SEARCH_FILTER_ALBUMS -> Res.string.search_filter_albums
    SharedText.SEARCH_FILTER_PLAYLISTS -> Res.string.search_filter_playlists
    SharedText.SEARCH_FILTER_FREE_MUSIC -> Res.string.search_filter_free_music
    SharedText.HOME_FREE_MUSIC -> Res.string.home_free_music
    SharedText.MSG_QUEUED_DOWNLOAD -> Res.string.msg_queued_download
    SharedText.MSG_ADDED_TO_QUEUE -> Res.string.msg_added_to_queue
    SharedText.MSG_IMPORTED_LOCAL -> Res.string.msg_imported_local
    SharedText.MSG_FOUND_LOCAL -> Res.string.msg_found_local
    SharedText.MOOD_CHILL -> Res.string.mood_chill
    SharedText.MOOD_FOCUS -> Res.string.mood_focus
    SharedText.MOOD_HIP_HOP -> Res.string.mood_hip_hop
    SharedText.MOOD_JAZZ -> Res.string.mood_jazz
    SharedText.MOOD_LOFI -> Res.string.mood_lofi
    SharedText.MOOD_PARTY -> Res.string.mood_party
    SharedText.MOOD_POP -> Res.string.mood_pop
    SharedText.MOOD_RNB -> Res.string.mood_rnb
    SharedText.MOOD_ROCK -> Res.string.mood_rock
    SharedText.MOOD_ROMANCE -> Res.string.mood_romance
    SharedText.MOOD_SLEEP -> Res.string.mood_sleep
    SharedText.MOOD_THROWBACK -> Res.string.mood_throwback
    SharedText.MOOD_WORKOUT -> Res.string.mood_workout
    SharedText.ERROR_CSV_NO_ROWS -> Res.string.error_csv_no_rows
    SharedText.ERROR_PLAYLIST_NAME_REQUIRED -> Res.string.error_playlist_name_required
    SharedText.MSG_ALL_DOWNLOADED -> Res.string.msg_all_downloaded
    SharedText.MSG_COULDNT_REFRESH -> Res.string.msg_couldnt_refresh
    SharedText.MSG_IMPORTED_TRACKS -> Res.string.msg_imported_tracks
    SharedText.MSG_PLAYING_ARTIST_RADIO -> Res.string.msg_playing_artist_radio
    SharedText.MSG_PLAYING_RADIO -> Res.string.msg_playing_radio
    SharedText.MSG_QUEUED_N_DOWNLOADS -> Res.string.msg_queued_n_downloads
    SharedText.MSG_RENAMED_PLAYLIST -> Res.string.msg_renamed_playlist
    SharedText.SMART_MIX_LIKED_SUBTITLE -> Res.string.smart_mix_liked_subtitle
    SharedText.SMART_MIX_MOST_PLAYED -> Res.string.smart_mix_most_played
    SharedText.SMART_MIX_OFFLINE_READY -> Res.string.smart_mix_offline_ready
    SharedText.SMART_MIX_OFFLINE_SUBTITLE -> Res.string.smart_mix_offline_subtitle
    SharedText.SMART_MIX_RECENTLY_ADDED -> Res.string.smart_mix_recently_added
    SharedText.SMART_MIX_TRACKS_SUBTITLE -> Res.string.smart_mix_tracks_subtitle
    SharedText.SORT_ARTIST -> Res.string.sort_artist
    SharedText.SORT_DEFAULT -> Res.string.sort_default
    SharedText.SORT_DURATION -> Res.string.sort_duration
    SharedText.SORT_TITLE -> Res.string.sort_title
}
