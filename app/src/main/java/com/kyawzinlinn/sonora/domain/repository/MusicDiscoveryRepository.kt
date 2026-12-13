package com.kyawzinlinn.sonora.domain.repository

import androidx.annotation.StringRes
import com.kyawzinlinn.sonora.R
import com.kyawzinlinn.sonora.domain.model.AppResult
import com.kyawzinlinn.sonora.domain.model.ArtistDetail
import com.kyawzinlinn.sonora.domain.model.ArtistSummary
import com.kyawzinlinn.sonora.domain.model.AudioQualityConfig
import com.kyawzinlinn.sonora.domain.model.PlaylistDetail
import com.kyawzinlinn.sonora.domain.model.PlaylistSummary
import com.kyawzinlinn.sonora.domain.model.RadioStation
import com.kyawzinlinn.sonora.domain.model.SearchResults
import com.kyawzinlinn.sonora.domain.model.SongItem
import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.Serializable

enum class SearchFilter(@StringRes val labelRes: Int, val params: String) {
    SONGS(R.string.search_filter_songs, "EgWKAQIIAWoMEAMQBBAJEAoQBRAV"),
    VIDEOS(R.string.search_videos, "EgWKAQIQAWoMEAMQBBAJEAoQBRAV"),
    ARTISTS(R.string.search_filter_artists, "EgWKAQIgAWoMEAMQBBAJEAoQBRAV"),
    ALBUMS(R.string.search_filter_albums, "EgWKAQIYAWoMEAMQBBAJEAoQBRAV"),
    PLAYLISTS(R.string.search_filter_playlists, "EgWKAQIoAWoMEAMQBBAJEAoQBRAV"),
}

data class PaginatedSearchResults(
    val results: SearchResults = SearchResults(),
    val continuation: String? = null,
)

interface MusicDiscoveryRepository {
    suspend fun getHomeFeed(): AppResult<HomeFeed>
    suspend fun search(query: String): AppResult<SearchResults>
    suspend fun searchCategory(
        query: String,
        filter: SearchFilter,
        continuation: String? = null,
    ): AppResult<PaginatedSearchResults> = AppResult.Success(PaginatedSearchResults())
    suspend fun getSearchSuggestions(query: String): AppResult<List<String>>
    /** Saved playlists, subscribed artists, liked songs and history of the signed-in account. */
    suspend fun getAccountLibrary(): AppResult<com.kyawzinlinn.sonora.domain.model.AccountLibrary> =
        AppResult.Success(com.kyawzinlinn.sonora.domain.model.AccountLibrary())

    /** Name and picture of the signed-in YouTube Music account (null when signed out). */
    suspend fun getAccountProfile(): AppResult<com.kyawzinlinn.sonora.domain.model.AccountProfile?> =
        AppResult.Success(null)

    /** Lyrics YouTube Music has for this exact song; null inside Success when it has none. */
    suspend fun getTrackLyrics(videoId: String): AppResult<YouTubeLyrics?> = AppResult.Success(null)

    /** Remembers the song a shared playlist link starts at, so its page can load the queue. */
    fun rememberPlaylistStart(playlistId: String, videoId: String) {}

    /** Keeps the songs found for a shared playlist so its page can show them. */
    fun rememberPlaylistSongs(playlistId: String, songs: List<SongItem>) {}

    suspend fun getPlaylistDetail(playlistId: String): AppResult<PlaylistDetail>
    suspend fun getArtistDetail(artistId: String): AppResult<ArtistDetail>
    suspend fun getCategoryPage(
        browseId: String?,
        params: String?,
        title: String,
        continuation: String? = null,
    ): AppResult<CategoryPage>
    /** YouTube Music's "Moods & genres" page: sections such as "Moods & moments" and "Genres". */
    suspend fun getMoodsAndGenres(): AppResult<List<BrowseCategorySection>> = AppResult.Success(emptyList())

    /** YouTube Music's endless radio for a song (its "RDAMVM" mix), seed song excluded or first. */
    suspend fun getRadio(videoId: String): AppResult<List<SongItem>> = AppResult.Success(emptyList())

    /**
     * The playable queue of any playlist through the player's "next" endpoint. Works for regular
     * YouTube playlists and mixes that have no YouTube Music page. [videoId] picks the start song.
     */
    suspend fun getPlaylistQueue(playlistId: String, videoId: String? = null): AppResult<List<SongItem>> =
        AppResult.Success(emptyList())
    suspend fun resolveStreamUrl(
        videoId: String,
        quality: AudioQualityConfig = AudioQualityConfig.HIGH,
    ): AppResult<String>
}

@Serializable
data class HomeShelf(
    val id: String,
    val title: String,
    val playlists: List<PlaylistSummary> = emptyList(),
    val songs: List<SongItem> = emptyList(),
    val browseId: String? = null,
    val browseParams: String? = null,
    /** Artist cards, e.g. an artist page's "Fans might also like". */
    val artists: List<ArtistSummary> = emptyList(),
)

data class CategoryPage(
    val title: String,
    val songs: List<SongItem> = emptyList(),
    val playlists: List<PlaylistSummary> = emptyList(),
    val continuation: String? = null,
    /** The page's own titled sections, in page order (e.g. "Featured playlists", "Community playlists"). */
    val sections: List<HomeShelf> = emptyList(),
)

@Serializable
data class HomeFeed(
    val shelves: List<HomeShelf> = emptyList(),
    val suggestedPlaylists: List<PlaylistSummary> = emptyList(),
    val recommendedSongs: List<SongItem> = emptyList(),
    /** Mood chips from the top of YouTube Music's home page (Energize, Relax, Workout…). */
    val moodChips: List<BrowseCategory> = emptyList(),
)

/** A browsable YouTube Music category (a mood chip or a Moods & genres tile). */
@Serializable
data class BrowseCategory(
    val title: String,
    val browseId: String,
    val params: String? = null,
    /** ARGB colour YouTube Music shows for the tile, when it provides one. */
    val colorArgb: Long? = null,
)

@Serializable
data class BrowseCategorySection(
    val title: String,
    val categories: List<BrowseCategory>,
)

interface RadioRepository {
    fun observeStations(): Flow<List<RadioStation>>
    suspend fun toggleLike(stationId: String)
}

/** Lyrics from YouTube Music: [timedLines] (start ms, text) is empty when only plain text exists. */
data class YouTubeLyrics(
    val plainText: String,
    val timedLines: List<Pair<Long, String>>,
    val source: String?,
)
