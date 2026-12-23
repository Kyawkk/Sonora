package com.kyawzinlinn.sonora.domain.repository

import com.kyawzinlinn.sonora.common.SharedText
import com.kyawzinlinn.sonora.domain.model.AccountLibraryData
import com.kyawzinlinn.sonora.domain.model.AccountProfile
import com.kyawzinlinn.sonora.domain.model.AppError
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

enum class SearchFilter(val label: SharedText, val params: String) {
    SONGS(SharedText.SEARCH_FILTER_SONGS, "EgWKAQIIAWoMEAMQBBAJEAoQBRAV"),
    VIDEOS(SharedText.SEARCH_FILTER_VIDEOS, "EgWKAQIQAWoMEAMQBBAJEAoQBRAV"),
    ARTISTS(SharedText.SEARCH_FILTER_ARTISTS, "EgWKAQIgAWoMEAMQBBAJEAoQBRAV"),
    ALBUMS(SharedText.SEARCH_FILTER_ALBUMS, "EgWKAQIYAWoMEAMQBBAJEAoQBRAV"),
    PLAYLISTS(SharedText.SEARCH_FILTER_PLAYLISTS, "EgWKAQIoAWoMEAMQBBAJEAoQBRAV"),
    /** Free, legal music from the Internet Archive; handled by FreeMusicDiscoveryRepository, not YouTube Music. */
    FREE_MUSIC(SharedText.SEARCH_FILTER_FREE_MUSIC, ""),
}

interface MusicDiscoveryRepository {
    suspend fun getHomeFeed(): AppResult<HomeFeed>
    suspend fun getHomeFeedPage(continuation: String): AppResult<HomeFeed> = AppResult.Success(HomeFeed())
    suspend fun resolveTikTokTrack(url: String): AppResult<SongItem> =
        AppResult.Failure(AppError.Unknown("TikTok links are not supported here"))
    suspend fun search(query: String): AppResult<SearchResults>
    suspend fun searchCategory(
        query: String,
        filter: SearchFilter,
        continuation: String? = null,
    ): AppResult<PaginatedSearchResults> = AppResult.Success(PaginatedSearchResults())
    suspend fun getSearchSuggestions(query: String): AppResult<List<String>>
    /** Lyrics YouTube Music has for this exact song; null inside Success when it has none. */
    suspend fun getTrackLyrics(videoId: String): AppResult<YouTubeLyrics?> = AppResult.Success(null)

    /** Remembers the song a shared playlist link starts at, so its page can load the queue. */
    fun rememberPlaylistStart(playlistId: String, videoId: String) {}

    /** Keeps the songs found for a shared playlist so its page can show them. */
    fun rememberPlaylistSongs(playlistId: String, songs: List<SongItem>) {}

    suspend fun getPlaylistDetail(playlistId: String): AppResult<PlaylistDetail>
    suspend fun getArtistDetail(artistId: String): AppResult<ArtistDetail>
    fun rememberTikTokCreatorVideos(artistId: String, videos: List<SongItem>) {}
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

    fun invalidateStream(videoId: String) {}

    suspend fun getAccountProfile(): AppResult<AccountProfile> =
        AppResult.Success(AccountProfile(name = ""))

    suspend fun getAccountLibrary(): AppResult<AccountLibraryData> =
        AppResult.Success(AccountLibraryData())

    suspend fun setSongLikeStatus(videoId: String, liked: Boolean): AppResult<Unit> =
        AppResult.Success(Unit)

    suspend fun setPlaylistSavedStatus(playlistId: String, saved: Boolean): AppResult<Unit> =
        AppResult.Success(Unit)

    suspend fun createRemotePlaylist(title: String, videoIds: List<String> = emptyList()): AppResult<String?> =
        AppResult.Success(null)

    suspend fun addSongsToRemotePlaylist(playlistId: String, videoIds: List<String>): AppResult<Unit> =
        AppResult.Success(Unit)

    suspend fun renameRemotePlaylist(playlistId: String, newTitle: String): AppResult<Unit> =
        AppResult.Success(Unit)
}

interface RadioRepository {
    fun observeStations(): Flow<List<RadioStation>>
    suspend fun toggleLike(stationId: String)
}

