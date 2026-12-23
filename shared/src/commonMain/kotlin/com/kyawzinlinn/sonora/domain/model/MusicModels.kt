package com.kyawzinlinn.sonora.domain.model

import com.kyawzinlinn.sonora.domain.repository.HomeShelf
import com.kyawzinlinn.sonora.playback.model.PlaybackTrack
import kotlinx.serialization.Serializable

enum class AudioQualityConfig {
    LOW,
    MEDIUM,
    HIGH,
}

@Serializable
data class SongItem(
    val id: String,
    val title: String,
    val artist: String,
    val artistId: String? = null,
    val album: String? = null,
    val albumId: String? = null,
    val artworkUrl: String? = null,
    val durationMs: Long = 0L,
    val isLive: Boolean = false,
)

@Serializable
data class PlaylistSummary(
    val id: String,
    val title: String,
    val subtitle: String = "",
    val artworkUrl: String? = null,
    val isAlbum: Boolean = false,
    val trackCount: Int = 0,
    val collageArtworkUrls: List<String> = emptyList(),
)

@Serializable
data class ArtistSummary(
    val id: String,
    val name: String,
    val artworkUrl: String? = null,
    val subscriberCount: String? = null,
)

@Serializable
data class AccountProfile(
    val name: String,
    val handle: String? = null,
    val avatarUrl: String? = null,
    val isPremium: Boolean = false,
)

@Serializable
data class AccountLibraryData(
    val playlists: List<PlaylistSummary> = emptyList(),
    val artists: List<ArtistSummary> = emptyList(),
    val albums: List<PlaylistSummary> = emptyList(),
    val likedSongs: List<SongItem> = emptyList(),
    val historySongs: List<SongItem> = emptyList(),
)

data class PlaylistDetail(
    val id: String,
    val title: String,
    val subtitle: String = "",
    val artworkUrl: String? = null,
    val isAlbum: Boolean = false,
    val songs: List<SongItem> = emptyList(),
    /** Extra shelves from the page, e.g. an album's "Other versions" or "More by". */
    val sections: List<HomeShelf> = emptyList(),
)

data class ArtistDetail(
    val id: String,
    val name: String,
    val artworkUrl: String? = null,
    val topSongs: List<SongItem> = emptyList(),
    val albums: List<PlaylistSummary> = emptyList(),
    val singles: List<PlaylistSummary> = emptyList(),
    /** Every shelf after Top songs, in YouTube Music's order (Albums, Videos, Fans might also like…). */
    val sections: List<HomeShelf> = emptyList(),
    val description: String? = null,
    val subscriberCount: String? = null,
    val monthlyListeners: String? = null,
    val totalViews: String? = null,
    val channelHandle: String? = null,
    /** Playlist with all of the artist's songs (Top songs "See all"). */
    val allSongsPlaylistId: String? = null,
)

data class RadioStation(
    val id: String,
    val name: String,
    val imageUrl: String,
    val streamUrl: String,
    val genre: String,
    val isLiked: Boolean = false,
) {
    fun toPlaybackTrack(): PlaybackTrack = PlaybackTrack(
        id = id,
        title = name,
        artist = genre,
        artworkUrl = imageUrl,
        mediaUri = streamUrl,
        isLiveStream = true,
    )
}

data class SearchResults(
    val songs: List<SongItem> = emptyList(),
    val videos: List<SongItem> = emptyList(),
    val artists: List<ArtistSummary> = emptyList(),
    val albums: List<PlaylistSummary> = emptyList(),
    val playlists: List<PlaylistSummary> = emptyList(),
    /** Free, legal releases (Internet Archive). */
    val freeMusic: List<PlaylistSummary> = emptyList(),
) {
    val isEmpty: Boolean
        get() = songs.isEmpty() && videos.isEmpty() && artists.isEmpty() && albums.isEmpty() &&
            playlists.isEmpty() && freeMusic.isEmpty()
}

private val YT_VIDEO_ID_REGEX = Regex("^[A-Za-z0-9_-]{11}$")

fun SongItem.toPlaybackTrack(resolvedMediaUri: String): PlaybackTrack = PlaybackTrack(
    id = id,
    title = title,
    artist = artist,
    album = album,
    artworkUrl = artworkUrl?.takeIf { it.isNotBlank() }
        ?: if (YT_VIDEO_ID_REGEX.matches(id)) "https://i.ytimg.com/vi/$id/hqdefault.jpg" else null,
    durationMs = durationMs,
    mediaUri = resolvedMediaUri,
    isLiveStream = isLive,
    artistId = artistId,
)
