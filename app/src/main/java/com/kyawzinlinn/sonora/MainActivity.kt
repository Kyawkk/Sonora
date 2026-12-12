package com.kyawzinlinn.sonora

import android.content.Context
import android.content.Intent
import com.kyawzinlinn.sonora.common.AppLocale
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.calculateWindowSizeClass
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kyawzinlinn.sonora.core.designsystem.theme.SonoraTheme
import com.kyawzinlinn.sonora.domain.model.AudioQualityConfig
import com.kyawzinlinn.sonora.feature.player.PlaybackViewModel
import com.kyawzinlinn.sonora.ui.AppViewModel
import com.kyawzinlinn.sonora.ui.SonoraAppShell
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    private val appViewModel: AppViewModel by viewModels()
    private val playbackViewModel: PlaybackViewModel by viewModels()

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(AppLocale.wrap(newBase))
    }

    @OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (savedInstanceState == null) {
            appViewModel.handleIncomingIntent(intent)
        }
        setContent {
            val prefs by appViewModel.appPreferences.collectAsStateWithLifecycle()
            val playbackSnapshot by playbackViewModel.snapshot.collectAsStateWithLifecycle()
            val lyricsState by playbackViewModel.lyricsState.collectAsStateWithLifecycle()
            val isCurrentTrackLiked by playbackViewModel.isCurrentTrackLiked.collectAsStateWithLifecycle()
            val upcomingSongs by playbackViewModel.upcoming.collectAsStateWithLifecycle()
            val pendingPlaylistId by appViewModel.pendingPlaylistRoute.collectAsStateWithLifecycle()
            val pendingArtistId by appViewModel.pendingArtistRoute.collectAsStateWithLifecycle()
            val openNowPlayingRequest by appViewModel.openNowPlayingRequest.collectAsStateWithLifecycle()

            androidx.compose.runtime.LaunchedEffect(prefs.crossfadeSeconds) {
                playbackViewModel.setCrossfadeSeconds(prefs.crossfadeSeconds)
            }
            androidx.compose.runtime.LaunchedEffect(prefs.normalizeVolume) {
                playbackViewModel.setNormalizeVolume(prefs.normalizeVolume)
            }
            val windowSizeClass = calculateWindowSizeClass(this)

            SonoraTheme(
                themeMode = prefs.themeMode,
                useDynamicColor = prefs.useDynamicColor,
                usePureBlack = prefs.usePureBlack,
            ) {
                SonoraAppShell(
                    windowSizeClass = windowSizeClass,
                    isOfflineMode = prefs.offlineMode,
                    audioQualityLabel = if (prefs.showAudioQualityBadge) {
                        when (prefs.audioQuality) {
                            AudioQualityConfig.LOW -> "LOW"
                            AudioQualityConfig.MEDIUM -> "MED"
                            AudioQualityConfig.HIGH -> "HIGH"
                        }
                    } else {
                        null
                    },
                    playbackSnapshot = playbackSnapshot,
                    positionFlow = playbackViewModel.positionFlow,
                    lyricsState = lyricsState,
                    isCurrentTrackLiked = isCurrentTrackLiked,
                    pendingPlaylistId = pendingPlaylistId,
                    onPendingPlaylistConsumed = appViewModel::consumePendingPlaylistRoute,
                    pendingArtistId = pendingArtistId,
                    onPendingArtistConsumed = appViewModel::consumePendingArtistRoute,
                    openNowPlayingRequest = openNowPlayingRequest,
                    onOpenNowPlayingConsumed = appViewModel::consumeOpenNowPlayingRequest,
                    onOpenArtistByName = appViewModel::openArtistByName,
                    onRetryLyrics = playbackViewModel::retryLyrics,
                    onToggleLikeCurrentTrack = playbackViewModel::toggleLikeCurrentTrack,
                    onPlayPauseClick = playbackViewModel::togglePlayPause,
                    onSeekTo = playbackViewModel::seekTo,
                    onNextClick = playbackViewModel::skipToNext,
                    onPreviousClick = playbackViewModel::skipToPrevious,
                    onShuffleClick = playbackViewModel::toggleShuffle,
                    onRepeatClick = playbackViewModel::cycleRepeatMode,
                    onQueueItemClick = playbackViewModel::skipToQueueItem,
                    onRemoveQueueItem = playbackViewModel::removeFromQueue,
                    onMoveQueueItem = playbackViewModel::moveQueueItem,
                    upcomingSongs = upcomingSongs,
                    onUpcomingClick = playbackViewModel::playUpcoming,
                    onRemoveUpcoming = playbackViewModel::removeUpcoming,
                    onMoveUpcoming = playbackViewModel::moveUpcoming,
                    onClearUpNext = playbackViewModel::clearUpNext,
                    onSetSleepTimer = playbackViewModel::setSleepTimer,
                    onSetSleepTimerEndOfSong = playbackViewModel::setSleepTimerEndOfSong,
                    onCancelSleepTimer = playbackViewModel::cancelSleepTimer,
                    onSetPlaybackSpeed = playbackViewModel::setPlaybackSpeed,
                    onClearPlaybackError = playbackViewModel::clearError,
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        appViewModel.handleIncomingIntent(intent)
    }
}
