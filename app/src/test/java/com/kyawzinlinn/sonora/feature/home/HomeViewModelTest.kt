package com.kyawzinlinn.sonora.feature.home

import com.kyawzinlinn.sonora.domain.model.AppError
import com.kyawzinlinn.sonora.domain.model.AppResult
import com.kyawzinlinn.sonora.domain.model.ArtistDetail
import com.kyawzinlinn.sonora.domain.model.AudioQualityConfig
import com.kyawzinlinn.sonora.domain.model.PlaylistDetail
import com.kyawzinlinn.sonora.domain.model.PlaylistSummary
import com.kyawzinlinn.sonora.domain.model.SearchResults
import com.kyawzinlinn.sonora.domain.model.SongItem
import com.kyawzinlinn.sonora.domain.playback.TrackPlaybackLauncher
import com.kyawzinlinn.sonora.domain.repository.CategoryPage
import com.kyawzinlinn.sonora.domain.repository.HomeFeed
import com.kyawzinlinn.sonora.domain.repository.MusicDiscoveryRepository
import com.kyawzinlinn.sonora.playback.PlaybackController
import com.kyawzinlinn.sonora.playback.model.PlaybackPosition
import com.kyawzinlinn.sonora.playback.model.PlaybackSnapshot
import com.kyawzinlinn.sonora.playback.model.PlaybackTrack
import com.kyawzinlinn.sonora.playback.model.RepeatModeConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `home loads feed into Content state and recovers from Error on refresh`() = runTest {
        val repo = FakeDiscoveryRepository(shouldFail = true)
        val launcher = TrackPlaybackLauncher(repo, NoOpPlaybackController)
        val vm = HomeViewModel(repo, launcher)

        advanceUntilIdle()
        assertTrue(vm.uiState.value is HomeUiState.Error)

        repo.shouldFail = false
        vm.refresh()
        advanceUntilIdle()

        val content = vm.uiState.value as HomeUiState.Content
        assertEquals(1, content.feed.suggestedPlaylists.size)
        assertEquals(1, content.feed.recommendedSongs.size)
    }

    private class FakeDiscoveryRepository(var shouldFail: Boolean) : MusicDiscoveryRepository {
        override suspend fun getHomeFeed(): AppResult<HomeFeed> = if (shouldFail) {
            AppResult.Failure(AppError.NetworkFailure("Offline"))
        } else {
            AppResult.Success(
                HomeFeed(
                    suggestedPlaylists = listOf(PlaylistSummary(id = "p1", title = "Chill")),
                    recommendedSongs = listOf(SongItem(id = "s1", title = "Track", artist = "Artist")),
                ),
            )
        }

        override suspend fun search(query: String) = AppResult.Success(SearchResults())
        override suspend fun getSearchSuggestions(query: String) = AppResult.Success(emptyList<String>())
        override suspend fun getPlaylistDetail(playlistId: String) = AppResult.Success(PlaylistDetail(playlistId, "P"))
        override suspend fun getArtistDetail(artistId: String) = AppResult.Success(ArtistDetail(artistId, "A"))
        override suspend fun getCategoryPage(
            browseId: String?,
            params: String?,
            title: String,
            continuation: String?,
        ) = AppResult.Success(CategoryPage(title = title))
        override suspend fun resolveStreamUrl(videoId: String, quality: AudioQualityConfig) =
            AppResult.Success("https://example.com/$videoId.m4a")
    }

    private object NoOpPlaybackController : PlaybackController {
        override val snapshot: StateFlow<PlaybackSnapshot> = MutableStateFlow(PlaybackSnapshot())
        override val positionFlow: Flow<PlaybackPosition> = MutableStateFlow(PlaybackPosition())
        override fun playTrack(track: PlaybackTrack) {}
        override fun playQueue(tracks: List<PlaybackTrack>, startIndex: Int) {}
        override fun restoreQueue(tracks: List<PlaybackTrack>, startIndex: Int, positionMs: Long) {}
        override fun replaceCurrentTrackUri(mediaUri: String, positionMs: Long, autoPlay: Boolean) {}
        override fun addToQueue(track: PlaybackTrack) {}
        override fun playNext(track: PlaybackTrack) {}
        override fun removeFromQueue(index: Int) {}
        override fun moveQueueItem(fromIndex: Int, toIndex: Int) {}
        override fun skipToQueueItem(index: Int) {}
        override fun togglePlayPause() {}
        override fun play() {}
        override fun pause() {}
        override fun seekTo(positionMs: Long) {}
        override fun skipToNext() {}
        override fun skipToPrevious() {}
        override fun toggleShuffle() {}
        override fun cycleRepeatMode() {}
        override fun setRepeatMode(mode: RepeatModeConfig) {}
        override fun setSleepTimer(durationMs: Long) {}
        override fun setSleepTimerEndOfSong() {}
        override fun cancelSleepTimer() {}
        override fun setCrossfadeSeconds(seconds: Int) {}
        override fun setPlaybackSpeed(speed: Float) {}
        override fun clearError() {}
        override fun stop() {}
    }
}
