package com.kyawzinlinn.sonora.data.freemusic

import com.kyawzinlinn.sonora.common.SharedText
import com.kyawzinlinn.sonora.common.SharedTexts
import com.kyawzinlinn.sonora.data.freemusic.InternetArchiveSource.Companion.ID_PREFIX
import com.kyawzinlinn.sonora.domain.model.AppError
import com.kyawzinlinn.sonora.domain.model.AppResult
import com.kyawzinlinn.sonora.domain.model.AudioQualityConfig
import com.kyawzinlinn.sonora.domain.model.PlaylistDetail
import com.kyawzinlinn.sonora.domain.model.PlaylistSummary
import com.kyawzinlinn.sonora.domain.model.SearchResults
import com.kyawzinlinn.sonora.domain.model.SongItem
import com.kyawzinlinn.sonora.domain.repository.HomeFeed
import com.kyawzinlinn.sonora.domain.repository.HomeShelf
import com.kyawzinlinn.sonora.domain.repository.MusicDiscoveryRepository
import com.kyawzinlinn.sonora.domain.repository.PaginatedSearchResults
import com.kyawzinlinn.sonora.domain.repository.SearchFilter
import com.kyawzinlinn.sonora.domain.repository.YouTubeLyrics
import kotlin.concurrent.Volatile
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope

/**
 * Adds free, legally shareable music (Internet Archive netlabels, Creative Commons) next to the
 * wrapped repository: a "Free music" shelf on Home, a "Free music" search filter, and playback of
 * those songs. Everything else is handled by [delegate] unchanged.
 */
class FreeMusicDiscoveryRepository(
    private val delegate: MusicDiscoveryRepository,
    private val source: InternetArchiveSource,
) : MusicDiscoveryRepository by delegate {

    @Volatile private var cachedFeatured: List<PlaylistSummary>? = null

    private suspend fun featured(): List<PlaylistSummary> {
        cachedFeatured?.let { return it }
        val items = try {
            source.featured()
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: Exception) {
            emptyList()
        }
        if (items.isNotEmpty()) cachedFeatured = items
        return items
    }

    private suspend fun freeSearch(query: String, page: Int): InternetArchiveSource.Page = try {
        source.search(query, page)
    } catch (ce: CancellationException) {
        throw ce
    } catch (_: Exception) {
        InternetArchiveSource.Page(emptyList(), null)
    }

    override suspend fun getHomeFeed(): AppResult<HomeFeed> = coroutineScope {
        val free = async { featured() }
        val feed = delegate.getHomeFeed()
        val items = free.await()
        if (feed is AppResult.Success && items.isNotEmpty()) {
            val shelf = HomeShelf(
                id = FREE_MUSIC_SHELF_ID,
                title = SharedTexts.get(SharedText.HOME_FREE_MUSIC),
                playlists = items,
            )
            val shelves = feed.data.shelves.filterNot { it.id == FREE_MUSIC_SHELF_ID }.toMutableList()
            shelves.add(minOf(1, shelves.size), shelf)
            AppResult.Success(feed.data.copy(shelves = shelves))
        } else {
            feed
        }
    }

    override suspend fun search(query: String): AppResult<SearchResults> = coroutineScope {
        val free = async { freeSearch(query, 1) }
        val result = delegate.search(query)
        val items = free.await().items
        when {
            result is AppResult.Success -> AppResult.Success(result.data.copy(freeMusic = items))
            // Still useful if the main source is down.
            items.isNotEmpty() -> AppResult.Success(SearchResults(freeMusic = items))
            else -> result
        }
    }

    override suspend fun searchCategory(
        query: String,
        filter: SearchFilter,
        continuation: String?,
    ): AppResult<PaginatedSearchResults> {
        if (filter != SearchFilter.FREE_MUSIC) return delegate.searchCategory(query, filter, continuation)
        val page = freeSearch(query, continuation?.toIntOrNull() ?: 1)
        return AppResult.Success(
            PaginatedSearchResults(
                results = SearchResults(freeMusic = page.items),
                continuation = page.nextPage?.toString(),
            ),
        )
    }

    override suspend fun getPlaylistDetail(playlistId: String): AppResult<PlaylistDetail> {
        if (!InternetArchiveSource.isFreeMusicId(playlistId)) return delegate.getPlaylistDetail(playlistId)
        return try {
            AppResult.Success(source.getAlbum(playlistId.removePrefix(ID_PREFIX)))
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: Exception) {
            AppResult.Failure(AppError.NetworkFailure())
        }
    }

    override suspend fun getPlaylistQueue(playlistId: String, videoId: String?): AppResult<List<SongItem>> {
        if (!InternetArchiveSource.isFreeMusicId(playlistId)) return delegate.getPlaylistQueue(playlistId, videoId)
        return when (val detail = getPlaylistDetail(playlistId)) {
            is AppResult.Success -> AppResult.Success(detail.data.songs)
            is AppResult.Failure -> detail
        }
    }

    override suspend fun resolveStreamUrl(videoId: String, quality: AudioQualityConfig): AppResult<String> {
        if (!InternetArchiveSource.isFreeMusicId(videoId)) return delegate.resolveStreamUrl(videoId, quality)
        return InternetArchiveSource.streamUrl(videoId)?.let { AppResult.Success(it) }
            ?: AppResult.Failure(AppError.UnavailableSource())
    }

    // These songs aren't on YouTube Music, so there's no radio or lyrics to ask it for.
    override suspend fun getRadio(videoId: String): AppResult<List<SongItem>> =
        if (InternetArchiveSource.isFreeMusicId(videoId)) AppResult.Success(emptyList()) else delegate.getRadio(videoId)

    override suspend fun getTrackLyrics(videoId: String): AppResult<YouTubeLyrics?> =
        if (InternetArchiveSource.isFreeMusicId(videoId)) AppResult.Success(null) else delegate.getTrackLyrics(videoId)

    private companion object {
        const val FREE_MUSIC_SHELF_ID = "free_music"
    }
}
