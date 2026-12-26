package com.kyawzinlinn.sonora

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import com.kyawzinlinn.sonora.common.AppLocale
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import org.koin.androidx.viewmodel.ext.android.viewModel
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.calculateWindowSizeClass
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.graphicsLayer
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
    private val playbackViewModel: PlaybackViewModel by viewModel()

    @Volatile
    private var firstFrameReady = false

    private val localNetworkPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { _ -> }

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(AppLocale.wrap(newBase))
    }

    @OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        // The launch splash stays until the first screen has been composed, then fades into the app.
        val splash = installSplashScreen()
        splash.setKeepOnScreenCondition { !firstFrameReady }
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (savedInstanceState == null) {
            appViewModel.handleIncomingIntent(intent)
        }
        if (Build.VERSION.SDK_INT >= 37 &&
            ContextCompat.checkSelfPermission(this, "android.permission.ACCESS_LOCAL_NETWORK") !=
            PackageManager.PERMISSION_GRANTED
        ) {
            localNetworkPermissionLauncher.launch("android.permission.ACCESS_LOCAL_NETWORK")
        }
        setContent {
            androidx.compose.runtime.LaunchedEffect(Unit) { firstFrameReady = true }
            val prefs by appViewModel.appPreferences.collectAsStateWithLifecycle()
            val playbackSnapshot by playbackViewModel.snapshot.collectAsStateWithLifecycle()
            val lyricsState by playbackViewModel.lyricsState.collectAsStateWithLifecycle()
            val isCurrentTrackLiked by playbackViewModel.isCurrentTrackLiked.collectAsStateWithLifecycle()
            val currentDownload by playbackViewModel.currentDownload.collectAsStateWithLifecycle()
            val upcomingSongs by playbackViewModel.upcoming.collectAsStateWithLifecycle()
            val liveBitrateKbps by playbackViewModel.currentStreamBitrateKbps.collectAsStateWithLifecycle()
            val availableAudioQualities by playbackViewModel.availableAudioQualities.collectAsStateWithLifecycle()
            val pendingPlaylistId by appViewModel.pendingPlaylistRoute.collectAsStateWithLifecycle()
            val pendingArtistId by appViewModel.pendingArtistRoute.collectAsStateWithLifecycle()
            val pendingCategoryTitle by appViewModel.pendingCategoryRoute.collectAsStateWithLifecycle()
            val openNowPlayingRequest by appViewModel.openNowPlayingRequest.collectAsStateWithLifecycle()
            val updatePrompt by appViewModel.updatePrompt.collectAsStateWithLifecycle()
            val sharedSong by appViewModel.sharedSong.collectAsStateWithLifecycle()
            val apkState by appViewModel.apkState.collectAsStateWithLifecycle()

            androidx.compose.runtime.LaunchedEffect(prefs.crossfadeSeconds) {
                playbackViewModel.setCrossfadeSeconds(prefs.crossfadeSeconds)
            }
            androidx.compose.runtime.LaunchedEffect(prefs.normalizeVolume) {
                playbackViewModel.setNormalizeVolume(prefs.normalizeVolume)
            }
            val windowSizeClass = calculateWindowSizeClass(this)

            // Status / navigation bar icons follow the app theme (Settings → Appearance), not the
            // device theme: with the app in Light on a dark device they were white on white.
            val systemDark = androidx.compose.foundation.isSystemInDarkTheme()
            val darkTheme = when (prefs.themeMode) {
                com.kyawzinlinn.sonora.core.designsystem.theme.ThemeModeConfig.LIGHT -> false
                com.kyawzinlinn.sonora.core.designsystem.theme.ThemeModeConfig.DARK -> true
                else -> systemDark
            }
            androidx.compose.runtime.DisposableEffect(darkTheme) {
                enableEdgeToEdge(
                    statusBarStyle = androidx.activity.SystemBarStyle.auto(
                        android.graphics.Color.TRANSPARENT,
                        android.graphics.Color.TRANSPARENT,
                    ) { darkTheme },
                    navigationBarStyle = androidx.activity.SystemBarStyle.auto(
                        android.graphics.Color.TRANSPARENT,
                        android.graphics.Color.TRANSPARENT,
                    ) { darkTheme },
                )
                onDispose { }
            }

            // Language switches no longer recreate the Activity (Android 13+): text swaps in place
            // and the whole UI eases back in so the change feels like one soft transition.
            val localeTag = androidx.compose.ui.platform.LocalConfiguration.current.locales[0].toLanguageTag()
            val languageFade = androidx.compose.runtime.remember { androidx.compose.animation.core.Animatable(1f) }
            var lastLocale by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(localeTag) }
            androidx.compose.runtime.LaunchedEffect(localeTag) {
                if (localeTag != lastLocale) {
                    lastLocale = localeTag
                    languageFade.snapTo(0.35f)
                    languageFade.animateTo(
                        1f,
                        androidx.compose.animation.core.tween(
                            durationMillis = 520,
                            easing = androidx.compose.animation.core.FastOutSlowInEasing,
                        ),
                    )
                }
            }

            SonoraTheme(
                themeMode = prefs.themeMode,
                useDynamicColor = prefs.useDynamicColor,
                usePureBlack = prefs.usePureBlack,
            ) {
                androidx.compose.runtime.CompositionLocalProvider(
                    com.kyawzinlinn.sonora.feature.player.LocalLyricsTextScale provides (prefs.lyricsTextPercent / 100f),
                    com.kyawzinlinn.sonora.ui.components.LocalToaster provides androidx.compose.runtime.remember<(String) -> Unit> {
                        { message -> android.widget.Toast.makeText(applicationContext, message, android.widget.Toast.LENGTH_SHORT).show() }
                    },
                    com.kyawzinlinn.sonora.feature.player.LocalPlayerPlatformActions provides androidx.compose.runtime.remember {
                        com.kyawzinlinn.sonora.feature.player.PlayerPlatformActions(
                            castSupported = true,
                            equalizerSupported = true,
                            openCastSettings = {
                                val intent = android.content.Intent(android.provider.Settings.ACTION_CAST_SETTINGS)
                                    .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                                runCatching { startActivity(intent) }
                            },
                            shareTrack = { id, title, artist ->
                                com.kyawzinlinn.sonora.feature.player.ShareUtils.shareTrack(this@MainActivity, id, title, artist)
                            },
                            trackLink = { id ->
                                com.kyawzinlinn.sonora.navigation.ShareLink.urlFor(id) ?: "https://music.youtube.com/watch?v=$id"
                            },
                        )
                    },
                    com.kyawzinlinn.sonora.feature.player.LocalShareLyricCardSheet provides com.kyawzinlinn.sonora.feature.player.AndroidShareLyricCardSheetSlot,
                    com.kyawzinlinn.sonora.feature.player.LocalLyricsOffsetStore provides androidx.compose.runtime.remember(prefs.lyricsOffsets) {
                        com.kyawzinlinn.sonora.feature.player.LyricsOffsetStore(
                            offsetFor = { id -> prefs.lyricsOffsets[id] ?: 0L },
                            saveOffset = playbackViewModel::setLyricsOffset,
                        )
                    },
                    com.kyawzinlinn.sonora.feature.player.LocalVolumeController provides
                        com.kyawzinlinn.sonora.feature.player.rememberSystemVolumeController(),
                    com.kyawzinlinn.sonora.feature.player.LocalLyricsSourceController provides androidx.compose.runtime.remember(playbackViewModel) {
                        com.kyawzinlinn.sonora.feature.player.LyricsSourceController(
                            selectedSource = playbackViewModel.selectedLyricsSource,
                            selectSource = playbackViewModel::selectLyricsSource,
                            onSaveCustomLrc = playbackViewModel::saveCustomLrc,
                            onClearCustomLrc = playbackViewModel::clearCustomLrc,
                        )
                    },
                ) {
                androidx.compose.foundation.layout.Box(
                    modifier = androidx.compose.ui.Modifier.graphicsLayer { alpha = languageFade.value },
                ) {
                SonoraAppShell(
                    windowSizeClass = windowSizeClass,
                    isOfflineMode = prefs.offlineMode,
                    audioQualityLabel = if (prefs.showAudioQualityBadge) {
                        liveBitrateKbps?.let { "$it kbps" } ?: when (prefs.audioQuality) {
                            AudioQualityConfig.LOW -> "48 kbps"
                            AudioQualityConfig.MEDIUM -> "128 kbps"
                            AudioQualityConfig.HIGH -> "256 kbps"
                        }
                    } else {
                        null
                    },
                    audioQuality = prefs.audioQuality,
                    liveBitrateKbps = liveBitrateKbps,
                    availableAudioQualities = availableAudioQualities,
                    onSetAudioQuality = playbackViewModel::setAudioQuality,
                    playbackSnapshot = playbackSnapshot,
                    enrichedArtworkUrl = playbackViewModel.enrichedArtwork.collectAsStateWithLifecycle().value
                        ?.takeIf { it.first == playbackSnapshot.currentTrack?.id }
                        ?.second,
                    positionFlow = playbackViewModel.positionFlow,
                    lyricsState = lyricsState,
                    isCurrentTrackLiked = isCurrentTrackLiked,
                    currentDownload = currentDownload,
                    onDownloadCurrentTrack = playbackViewModel::downloadCurrentTrack,
                    onBuildHandoffOffer = {
                        val model = android.os.Build.MODEL?.takeIf { it.isNotBlank() } ?: "Android"
                        playbackViewModel.buildHandoffOffer(model)
                    },
                    onHandoffAccepted = playbackViewModel::pauseForHandoff,
                    overlay = {
                        com.kyawzinlinn.sonora.feature.importspotify.IncomingNearbyPlaylistHandler(
                            onShowMessage = { msg ->
                                android.widget.Toast.makeText(this@MainActivity, msg, android.widget.Toast.LENGTH_SHORT).show()
                            },
                        )
                        com.kyawzinlinn.sonora.feature.player.IncomingPlaybackHandoffHandler(
                            onAcceptOffer = { offer ->
                                appViewModel.requestOpenNowPlaying()
                                playbackViewModel.acceptPlaybackHandoff(offer) { err ->
                                    android.widget.Toast.makeText(this@MainActivity, err.userMessage, android.widget.Toast.LENGTH_SHORT).show()
                                }
                            },
                        )
                        com.kyawzinlinn.sonora.feature.auth.IncomingAuthSyncHandler(
                            authManager = org.koin.compose.koinInject(),
                            onSignedIn = {
                                android.widget.Toast.makeText(this@MainActivity, "Google account synced", android.widget.Toast.LENGTH_SHORT).show()
                            },
                        )
                        if (!prefs.disclaimerAccepted) {
                            com.kyawzinlinn.sonora.ui.components.DisclaimerDialog(
                                onConfirm = appViewModel::acceptDisclaimer,
                                showDelayMs = 700L,
                            )
                        }
                        sharedSong?.let { shared ->
                            com.kyawzinlinn.sonora.ui.components.SharedSongSheet(
                                song = shared.song,
                                onPlay = appViewModel::playSharedSong,
                                onAddToQueue = appViewModel::queueSharedSong,
                                onDismiss = appViewModel::dismissSharedSong,
                            )
                        }
                        updatePrompt?.let { prompt ->
                            com.kyawzinlinn.sonora.ui.components.UpdatePromptSheet(
                                prompt = prompt,
                                apkState = apkState,
                                onDownload = { appViewModel.downloadUpdate(prompt.release) },
                                onCancelDownload = appViewModel::cancelUpdateDownload,
                                onInstall = {
                                    appViewModel.installUpdateIntent()?.let { runCatching { startActivity(it) } }
                                },
                                onLater = appViewModel::dismissUpdatePrompt,
                                onSkip = appViewModel::skipUpdatePrompt,
                            )
                        }
                    },
                    pendingPlaylistId = pendingPlaylistId,
                    onPendingPlaylistConsumed = appViewModel::consumePendingPlaylistRoute,
                    pendingArtistId = pendingArtistId,
                    onPendingArtistConsumed = appViewModel::consumePendingArtistRoute,
                    pendingCategoryTitle = pendingCategoryTitle,
                    onPendingCategoryConsumed = appViewModel::consumePendingCategoryRoute,
                    openNowPlayingRequest = openNowPlayingRequest,
                    onOpenNowPlayingConsumed = appViewModel::consumeOpenNowPlayingRequest,
                    onOpenArtistForTrack = appViewModel::openArtistForTrack,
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
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        appViewModel.handleIncomingIntent(intent)
    }
}
