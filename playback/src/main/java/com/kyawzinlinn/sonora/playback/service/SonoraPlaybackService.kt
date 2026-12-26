package com.kyawzinlinn.sonora.playback.service

import android.content.Context
import android.content.Intent
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.media.audiofx.AudioEffect
import android.os.Build
import android.net.Uri
import android.os.Bundle
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.common.Tracks
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.datasource.HttpDataSource
import androidx.media3.datasource.ResolvingDataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.RenderersFactory
import androidx.media3.exoplayer.audio.DefaultAudioSink
import androidx.media3.exoplayer.audio.MediaCodecAudioRenderer
import androidx.media3.exoplayer.mediacodec.MediaCodecSelector
import androidx.media3.exoplayer.source.ProgressiveMediaSource
import androidx.media3.exoplayer.upstream.DefaultLoadErrorHandlingPolicy
import androidx.media3.exoplayer.upstream.LoadErrorHandlingPolicy
import androidx.media3.session.CommandButton
import androidx.media3.session.LibraryResult
import androidx.media3.session.MediaLibraryService
import androidx.media3.session.MediaSession
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionError
import androidx.media3.session.SessionResult
import com.google.common.collect.ImmutableList
import com.google.common.util.concurrent.ListenableFuture
import com.kyawzinlinn.sonora.playback.AudioSessionHolder
import com.kyawzinlinn.sonora.playback.BrowseMediaNode
import com.kyawzinlinn.sonora.playback.ChunkedRangeDataSource
import com.kyawzinlinn.sonora.playback.MediaLibraryBrowseProvider
import com.kyawzinlinn.sonora.playback.StreamHeadersHolder
import com.kyawzinlinn.sonora.playback.audio.ChannelBalanceAudioProcessor
import com.kyawzinlinn.sonora.playback.mapper.toMediaItem
import com.kyawzinlinn.sonora.playback.model.AudioOutputDeviceUi
import com.kyawzinlinn.sonora.playback.model.AudioOutputHolder
import com.kyawzinlinn.sonora.playback.model.AudioOutputKind
import com.kyawzinlinn.sonora.playback.model.AudioSignalHolder
import com.kyawzinlinn.sonora.playback.model.AudioSignalInfo
import dagger.hilt.android.AndroidEntryPoint
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.concurrent.CompletableFuture
import java.util.concurrent.Executor
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import androidx.media3.session.DefaultMediaNotificationProvider
import com.kyawzinlinn.sonora.playback.R
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged

@AndroidEntryPoint
class SonoraPlaybackService : MediaLibraryService() {

    @Inject
    lateinit var audioSessionHolder: AudioSessionHolder

    @Inject
    lateinit var streamHeadersHolder: StreamHeadersHolder

    @Inject
    lateinit var browseProvider: MediaLibraryBrowseProvider

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var mediaLibrarySession: MediaLibrarySession? = null
    private var tailPlayer: ExoPlayer? = null
    private var audioManagerRef: AudioManager? = null
    private var audioDeviceCallback: AudioDeviceCallback? = null
    private var crossfadeSeconds: Int = 0
    private var userVolume: Float = 1f
    private var preloadedTailMediaId: String? = null
    private var preloadedHandoffPosMs: Long = 0L
    private var crossfadeMonitorJob: Job? = null
    private var crossfadeFadeJob: Job? = null
    private var isCrossfading: Boolean = false

    private var activeControlSessionId: Int = C.AUDIO_SESSION_ID_UNSET

    private fun updateAudioEffectControlSession(newSessionId: Int) {
        if (activeControlSessionId == newSessionId) return
        if (activeControlSessionId != C.AUDIO_SESSION_ID_UNSET && activeControlSessionId > 0) {
            sendBroadcast(
                Intent(AudioEffect.ACTION_CLOSE_AUDIO_EFFECT_CONTROL_SESSION).apply {
                    putExtra(AudioEffect.EXTRA_AUDIO_SESSION, activeControlSessionId)
                    putExtra(AudioEffect.EXTRA_PACKAGE_NAME, packageName)
                },
            )
        }
        if (newSessionId > 0) {
            sendBroadcast(
                Intent(AudioEffect.ACTION_OPEN_AUDIO_EFFECT_CONTROL_SESSION).apply {
                    putExtra(AudioEffect.EXTRA_AUDIO_SESSION, newSessionId)
                    putExtra(AudioEffect.EXTRA_PACKAGE_NAME, packageName)
                    putExtra(AudioEffect.EXTRA_CONTENT_TYPE, AudioEffect.CONTENT_TYPE_MUSIC)
                },
            )
        }
        activeControlSessionId = newSessionId
    }

    @OptIn(UnstableApi::class)
    override fun onCreate() {
        super.onCreate()
        val audioAttributes = AudioAttributes.Builder()
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .setUsage(C.USAGE_MEDIA)
            .setSpatializationBehavior(C.SPATIALIZATION_BEHAVIOR_AUTO)
            .build()

        val httpDataSourceFactory = DefaultHttpDataSource.Factory()
            .setUserAgent(null)
            .setConnectTimeoutMs(15_000)
            .setReadTimeoutMs(15_000)
            .setAllowCrossProtocolRedirects(true)
        val chunkedDataSourceFactory = ChunkedRangeDataSource.Factory(httpDataSourceFactory)
        val resolvingDataSourceFactory = ResolvingDataSource.Factory(chunkedDataSourceFactory) { dataSpec ->
            val extraHeaders = streamHeadersHolder.getHeaders(dataSpec.uri.toString())
            if (extraHeaders.isEmpty()) {
                dataSpec
            } else {
                dataSpec.withAdditionalHeaders(extraHeaders)
            }
        }

        val loadControl = DefaultLoadControl.Builder()
            .setBufferDurationsMs(
                /* minBufferMs = */ 30_000,
                /* maxBufferMs = */ 120_000,
                /* bufferForPlaybackMs = */ 1_500,
                /* bufferForPlaybackAfterRebufferMs = */ 3_000,
            )
            .build()

        // DefaultDataSource routes each URI to the right reader: file:// (downloaded songs) and
        // content:// (device music) are read locally; http(s) goes through the YouTube streaming
        // stack above (headers + chunked ranges). Using the HTTP factory directly made every
        // downloaded and local song fail to play.
        // Optional streaming cache (Settings → Storage). Off by default; only http(s) goes through it.
        val streamCache = com.kyawzinlinn.sonora.playback.StreamCache.get(this)
        val networkDataSourceFactory: androidx.media3.datasource.DataSource.Factory = if (streamCache != null) {
            androidx.media3.datasource.cache.CacheDataSource.Factory()
                .setCache(streamCache)
                .setUpstreamDataSourceFactory(resolvingDataSourceFactory)
                .setCacheKeyFactory { spec -> com.kyawzinlinn.sonora.playback.StreamCache.cacheKey(spec) }
                .setFlags(androidx.media3.datasource.cache.CacheDataSource.FLAG_IGNORE_CACHE_ON_ERROR)
        } else {
            resolvingDataSourceFactory
        }
        val playbackDataSourceFactory = DefaultDataSource.Factory(this, networkDataSourceFactory)

        // Only the container formats the app plays (YouTube audio is MP4/WebM; local files add
        // MP3, FLAC, Ogg/Opus, WAV and AAC). The default factory pulls in every extractor media3 has.
        val extractorsFactory = androidx.media3.extractor.ExtractorsFactory {
            arrayOf(
                androidx.media3.extractor.mp4.Mp4Extractor(),
                androidx.media3.extractor.mp4.FragmentedMp4Extractor(),
                androidx.media3.extractor.mkv.MatroskaExtractor(),
                androidx.media3.extractor.mp3.Mp3Extractor(),
                androidx.media3.extractor.ogg.OggExtractor(),
                androidx.media3.extractor.flac.FlacExtractor(),
                androidx.media3.extractor.wav.WavExtractor(),
                androidx.media3.extractor.ts.AdtsExtractor(),
            )
        }
        val loadErrorHandlingPolicy = object : DefaultLoadErrorHandlingPolicy(6) {
            override fun getRetryDelayMsFor(loadErrorInfo: LoadErrorHandlingPolicy.LoadErrorInfo): Long {
                val httpError = loadErrorInfo.exception as? HttpDataSource.InvalidResponseCodeException
                if (httpError != null && (httpError.responseCode == 401 || httpError.responseCode == 403 || httpError.responseCode == 410)) {
                    return C.TIME_UNSET
                }
                return super.getRetryDelayMsFor(loadErrorInfo)
            }
        }
        val mediaSourceFactory = ProgressiveMediaSource.Factory(playbackDataSourceFactory, extractorsFactory)
            .setLoadErrorHandlingPolicy(loadErrorHandlingPolicy)

        // Audio-only renderers so R8 can strip video, subtitle, image, and camera-motion renderers.
        val renderersFactory = RenderersFactory { eventHandler, _, audioRendererEventListener, _, _ ->
            val audioSink = DefaultAudioSink.Builder(this)
                .setEnableFloatOutput(true)
                .setEnableAudioTrackPlaybackParams(true)
                .setAudioProcessors(arrayOf(ChannelBalanceAudioProcessor()))
                .build()
            arrayOf(
                MediaCodecAudioRenderer(
                    this,
                    MediaCodecSelector.DEFAULT,
                    /* enableDecoderFallback = */ false,
                    eventHandler,
                    audioRendererEventListener,
                    audioSink,
                ),
            )
        }

        val player = ExoPlayer.Builder(this, renderersFactory)
            .setMediaSourceFactory(mediaSourceFactory)
            .setLoadControl(loadControl)
            .setAudioAttributes(audioAttributes, /* handleAudioFocus = */ true)
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_NETWORK)
            .build()

        val secondary = ExoPlayer.Builder(this, renderersFactory)
            .setMediaSourceFactory(mediaSourceFactory)
            .setLoadControl(loadControl)
            .setAudioAttributes(audioAttributes, /* handleAudioFocus = */ false)
            .build()
        tailPlayer = secondary

        fun effectiveCrossfadeMs(): Long = if (crossfadeSeconds > 0) crossfadeSeconds * 1_000L else 0L

        fun equalPowerGain(t: Float): Pair<Float, Float> {
            val clamped = t.coerceIn(0f, 1f)
            val s = clamped * clamped * (3f - 2f * clamped)
            val angle = s * (PI / 2.0)
            return cos(angle).toFloat().coerceIn(0f, 1f) to sin(angle).toFloat().coerceIn(0f, 1f)
        }

        fun stopCrossfadeOverlap() {
            crossfadeFadeJob?.cancel()
            crossfadeFadeJob = null
            isCrossfading = false
            preloadedTailMediaId = null
            preloadedHandoffPosMs = 0L
            secondary.stop()
            secondary.clearMediaItems()
            player.volume = userVolume
        }

        fun ensureCrossfadeMonitor() {
            crossfadeMonitorJob?.cancel()
            if (crossfadeSeconds <= 0) {
                if (!isCrossfading) {
                    preloadedTailMediaId = null
                    preloadedHandoffPosMs = 0L
                }
                return
            }
            crossfadeMonitorJob = serviceScope.launch {
                while (isActive) {
                    var pollDelayMs = 120L
                    val crossfadeMs = effectiveCrossfadeMs()
                    if (crossfadeMs > 0L &&
                        !isCrossfading &&
                        player.isPlaying &&
                        !player.isCurrentMediaItemLive &&
                        player.repeatMode != Player.REPEAT_MODE_ONE &&
                        player.hasNextMediaItem()
                    ) {
                        val duration = player.duration
                        val position = player.currentPosition
                        if (duration > crossfadeMs * 2 && position >= 0L) {
                            val remaining = duration - position
                            if (remaining <= crossfadeMs + 800L) {
                                pollDelayMs = 25L
                            } else if (remaining > crossfadeMs + 12_000L) {
                                pollDelayMs = minOf(2_000L, remaining - crossfadeMs - 10_500L)
                            }
                            val outgoingItem = player.currentMediaItem
                            val handoffPos = (duration - crossfadeMs).coerceAtLeast(0L)
                            if (outgoingItem != null &&
                                remaining in (crossfadeMs + 800L)..(crossfadeMs + 10_000L) &&
                                preloadedTailMediaId != outgoingItem.mediaId
                            ) {
                                preloadedTailMediaId = outgoingItem.mediaId
                                preloadedHandoffPosMs = handoffPos
                                secondary.volume = 0f
                                secondary.setMediaItem(outgoingItem, handoffPos)
                                secondary.prepare()
                                secondary.playWhenReady = false
                            }
                            if (remaining in 1L..crossfadeMs && outgoingItem != null) {
                                isCrossfading = true
                                val speed = player.playbackParameters.speed
                                secondary.setPlaybackSpeed(speed)
                                val preloadedReady = preloadedTailMediaId == outgoingItem.mediaId &&
                                    secondary.playbackState == Player.STATE_READY &&
                                    kotlin.math.abs(position - preloadedHandoffPosMs) <= 350L
                                if (!preloadedReady) {
                                    secondary.setMediaItem(outgoingItem, position)
                                    secondary.prepare()
                                }
                                secondary.volume = userVolume
                                secondary.play()

                                player.volume = 0f
                                player.seekToNextMediaItem()
                                player.play()

                                crossfadeFadeJob?.cancel()
                                crossfadeFadeJob = serviceScope.launch {
                                    // Hold outgoing track at full volume while incoming stream buffers.
                                    var waitedMs = 0L
                                    val maxWaitMs = (crossfadeMs - 400L).coerceIn(300L, 2_500L)
                                    while (isActive && isCrossfading &&
                                        player.playbackState == Player.STATE_BUFFERING &&
                                        waitedMs < maxWaitMs
                                    ) {
                                        delay(40L)
                                        waitedMs += 40L
                                    }
                                    val secRemaining = (secondary.duration - secondary.currentPosition)
                                        .takeIf { secondary.duration > 0L && it > 0L }
                                        ?: (crossfadeMs - waitedMs)
                                    val actualFadeMs = secRemaining.coerceIn(350L, crossfadeMs)
                                    val steps = (actualFadeMs / 16L).toInt().coerceIn(24, 500)
                                    val stepDelay = (actualFadeMs / steps).coerceAtLeast(16L)
                                    for (i in 1..steps) {
                                        if (!player.isPlaying) {
                                            secondary.pause()
                                            while (isActive && !player.isPlaying && isCrossfading) {
                                                delay(80L)
                                            }
                                            if (isCrossfading && player.isPlaying) secondary.play()
                                        }
                                        val (outGain, inGain) = equalPowerGain(i.toFloat() / steps.toFloat())
                                        secondary.volume = (outGain * userVolume).coerceIn(0f, 1f)
                                        player.volume = (inGain * userVolume).coerceIn(0f, 1f)
                                        delay(stepDelay)
                                    }
                                    stopCrossfadeOverlap()
                                }
                            }
                        }
                    } else {
                        pollDelayMs = 500L
                    }
                    delay(pollDelayMs)
                }
            }
        }
        ensureCrossfadeMonitor()

        audioSessionHolder.updateAudioSessionId(player.audioSessionId)
        updateAudioEffectControlSession(player.audioSessionId)
        setupAudioOutputRouting(player, secondary)
        player.addListener(
            object : Player.Listener {
                override fun onAudioSessionIdChanged(audioSessionId: Int) {
                    audioSessionHolder.updateAudioSessionId(audioSessionId)
                    updateAudioEffectControlSession(audioSessionId)
                }

                override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                    currentMediaId.value = mediaItem?.mediaId
                    publishAudioSignal(player)
                    if (reason != Player.MEDIA_ITEM_TRANSITION_REASON_AUTO) {
                        stopCrossfadeOverlap()
                    }
                }

                override fun onTracksChanged(tracks: Tracks) {
                    publishAudioSignal(player)
                }

                override fun onPlaybackStateChanged(playbackState: Int) {
                    if (playbackState == Player.STATE_READY) {
                        publishAudioSignal(player)
                    }
                }

                override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) {
                    shuffleEnabled.value = shuffleModeEnabled
                }
            },
        )

        val callback = object : MediaLibrarySession.Callback {
            override fun onConnect(
                session: MediaSession,
                controller: MediaSession.ControllerInfo,
            ): MediaSession.ConnectionResult {
                val sessionCommands = MediaSession.ConnectionResult.DEFAULT_SESSION_AND_LIBRARY_COMMANDS
                    .buildUpon()
                    .add(SessionCommand(ACTION_TOGGLE_LIKE, Bundle.EMPTY))
                    .add(SessionCommand(ACTION_TOGGLE_SHUFFLE, Bundle.EMPTY))
                    .add(SessionCommand(ACTION_SET_CROSSFADE, Bundle.EMPTY))
                    .add(SessionCommand(ACTION_SET_VOLUME, Bundle.EMPTY))
                    .build()
                return MediaSession.ConnectionResult.AcceptedResultBuilder(session)
                    .setAvailableSessionCommands(sessionCommands)
                    .build()
            }

            override fun onCustomCommand(
                session: MediaSession,
                controller: MediaSession.ControllerInfo,
                customCommand: SessionCommand,
                args: Bundle,
            ): ListenableFuture<SessionResult> {
                if (customCommand.customAction == ACTION_TOGGLE_SHUFFLE) {
                    session.player.shuffleModeEnabled = !session.player.shuffleModeEnabled
                    return immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
                }
                if (customCommand.customAction == ACTION_SET_CROSSFADE) {
                    crossfadeSeconds = args.getInt(EXTRA_CROSSFADE_SECONDS, 0).coerceIn(0, 12)
                    ensureCrossfadeMonitor()
                    return immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
                }
                if (customCommand.customAction == ACTION_SET_VOLUME) {
                    userVolume = args.getFloat(EXTRA_USER_VOLUME, 1f).coerceIn(0f, 1f)
                    if (!isCrossfading) {
                        session.player.volume = userVolume
                    }
                    return immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
                }
                if (customCommand.customAction == ACTION_TOGGLE_LIKE) {
                    val current = session.player.currentMediaItem
                    if (current != null) {
                        val metadata = current.mediaMetadata
                        return suspendToFuture {
                            browseProvider.toggleLikeTrack(
                                trackId = current.mediaId,
                                title = metadata.title?.toString().orEmpty(),
                                artist = metadata.artist?.toString().orEmpty(),
                                artworkUrl = metadata.artworkUri?.toString(),
                            )
                            SessionResult(SessionResult.RESULT_SUCCESS)
                        }
                    }
                }
                return super.onCustomCommand(session, controller, customCommand, args)
            }

            override fun onGetLibraryRoot(
                session: MediaLibrarySession,
                browser: MediaSession.ControllerInfo,
                params: LibraryParams?,
            ): ListenableFuture<LibraryResult<MediaItem>> {
                val rootItem = MediaItem.Builder()
                    .setMediaId(MediaLibraryBrowseProvider.ROOT_ID)
                    .setMediaMetadata(
                        MediaMetadata.Builder()
                            .setTitle("Sonora")
                            .setIsBrowsable(true)
                            .setIsPlayable(false)
                            .build(),
                    )
                    .build()
                return immediateFuture(LibraryResult.ofItem(rootItem, params))
            }

            override fun onGetChildren(
                session: MediaLibrarySession,
                browser: MediaSession.ControllerInfo,
                parentId: String,
                page: Int,
                pageSize: Int,
                params: LibraryParams?,
            ): ListenableFuture<LibraryResult<ImmutableList<MediaItem>>> = suspendToFuture {
                val children = browseProvider.getChildren(parentId).map { it.toBrowseMediaItem() }
                LibraryResult.ofItemList(ImmutableList.copyOf(children), params)
            }

            override fun onGetItem(
                session: MediaLibrarySession,
                browser: MediaSession.ControllerInfo,
                mediaId: String,
            ): ListenableFuture<LibraryResult<MediaItem>> = suspendToFuture {
                val item = browseProvider.getItem(mediaId)?.toBrowseMediaItem()
                if (item != null) {
                    LibraryResult.ofItem(item, null)
                } else {
                    LibraryResult.ofError(SessionError.ERROR_BAD_VALUE)
                }
            }

            override fun onSearch(
                session: MediaLibrarySession,
                browser: MediaSession.ControllerInfo,
                query: String,
                params: LibraryParams?,
            ): ListenableFuture<LibraryResult<Void>> = suspendToFuture {
                val results = browseProvider.search(query)
                session.notifySearchResultChanged(browser, query, results.size, params)
                LibraryResult.ofVoid(params)
            }

            override fun onGetSearchResult(
                session: MediaLibrarySession,
                browser: MediaSession.ControllerInfo,
                query: String,
                page: Int,
                pageSize: Int,
                params: LibraryParams?,
            ): ListenableFuture<LibraryResult<ImmutableList<MediaItem>>> = suspendToFuture {
                val items = browseProvider.search(query).map { it.toBrowseMediaItem() }
                LibraryResult.ofItemList(ImmutableList.copyOf(items), params)
            }

            override fun onAddMediaItems(
                mediaSession: MediaSession,
                controller: MediaSession.ControllerInfo,
                mediaItems: MutableList<MediaItem>,
            ): ListenableFuture<MutableList<MediaItem>> {
                if (mediaItems.all { it.localConfiguration != null }) {
                    return immediateFuture(mediaItems)
                }
                return suspendToFuture {
                    val unresolvedIds = mediaItems
                        .filter { it.localConfiguration == null }
                        .map { it.mediaId }
                    val resolvedById = browseProvider.resolvePlayableTracks(unresolvedIds)
                        .associate { it.id to it.toMediaItem() }
                    mediaItems.mapNotNull { item ->
                        if (item.localConfiguration != null) {
                            item
                        } else {
                            val cleanId = item.mediaId.removePrefix("song:")
                            resolvedById[item.mediaId] ?: resolvedById[cleanId]
                        }
                    }.toMutableList()
                }
            }
        }

        // Sonora's waveform logo instead of Media3's generic play icon in the media controls.
        setMediaNotificationProvider(
            DefaultMediaNotificationProvider.Builder(this).build().apply {
                setSmallIcon(R.drawable.ic_stat_sonora)
            },
        )

        // Tapping the media notification / lock-screen player opens Now Playing in the app.
        val openPlayer = packageManager.getLaunchIntentForPackage(packageName)?.let { launch ->
            launch.putExtra(EXTRA_OPEN_NOW_PLAYING, true)
            launch.addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP)
            android.app.PendingIntent.getActivity(
                this,
                0,
                launch,
                android.app.PendingIntent.FLAG_UPDATE_CURRENT or android.app.PendingIntent.FLAG_IMMUTABLE,
            )
        }

        val session = MediaLibrarySession.Builder(this, player, callback)
            .apply { openPlayer?.let { setSessionActivity(it) } }
            .setMediaButtonPreferences(mediaButtons(isLiked = false, shuffle = player.shuffleModeEnabled))
            .build()
        mediaLibrarySession = session
        currentMediaId.value = player.currentMediaItem?.mediaId
        shuffleEnabled.value = player.shuffleModeEnabled

        // Auto-resume after watching an external video (e.g. YouTube/TikTok/browser) that took
        // permanent AUDIOFOCUS_LOSS: Media3 only auto-resumes transient focus loss, so watch
        // AudioManager.isMusicActive and resume once external playback finishes.
        val audioManager = getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        var externalAudioResumeJob: Job? = null
        player.addListener(object : Player.Listener {
            override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
                if (playWhenReady || reason == Player.PLAY_WHEN_READY_CHANGE_REASON_USER_REQUEST) {
                    externalAudioResumeJob?.cancel()
                    externalAudioResumeJob = null
                    return
                }
                if (reason == Player.PLAY_WHEN_READY_CHANGE_REASON_AUDIO_FOCUS_LOSS && audioManager != null) {
                    externalAudioResumeJob?.cancel()
                    externalAudioResumeJob = serviceScope.launch(Dispatchers.Main) {
                        var silentTicks = 0
                        // Wait briefly for the other app to actually start its audio stream.
                        delay(1_200L)
                        repeat(1_800) { // Up to ~24 minutes
                            if (!isActive || player.playWhenReady) return@launch
                            if (!audioManager.isMusicActive) {
                                silentTicks++
                                if (silentTicks >= 2) {
                                    player.play()
                                    return@launch
                                }
                            } else {
                                silentTicks = 0
                            }
                            delay(800L)
                        }
                    }
                }
            }
        })

        // Keep the heart (and shuffle) in the notification / lock screen in sync — including likes
        // made inside the app.
        serviceScope.launch {
            combine(
                currentMediaId,
                browseProvider.observeLikedTrackIds(),
                shuffleEnabled,
            ) { id, likedIds, shuffle ->
                val clean = id?.removePrefix("song:")
                mediaButtons(isLiked = clean != null && clean in likedIds, shuffle = shuffle)
            }
                .distinctUntilChanged()
                .collect { buttons -> session.setMediaButtonPreferences(buttons) }
        }
    }

    private val currentMediaId = MutableStateFlow<String?>(null)
    private val shuffleEnabled = MutableStateFlow(false)

    /** Like (filled when the current song is liked) and Shuffle, shown in the media controls. */
    private fun mediaButtons(isLiked: Boolean, shuffle: Boolean): ImmutableList<CommandButton> {
        val like = CommandButton.Builder(
            if (isLiked) CommandButton.ICON_HEART_FILLED else CommandButton.ICON_HEART_UNFILLED,
        )
            .setDisplayName(getString(if (isLiked) R.string.playback_unlike else R.string.playback_like))
            .setSessionCommand(SessionCommand(ACTION_TOGGLE_LIKE, Bundle.EMPTY))
            .build()
        val shuffleButton = CommandButton.Builder(
            if (shuffle) CommandButton.ICON_SHUFFLE_ON else CommandButton.ICON_SHUFFLE_OFF,
        )
            .setDisplayName(getString(if (shuffle) R.string.playback_shuffle_on else R.string.playback_shuffle_off))
            .setSessionCommand(SessionCommand(ACTION_TOGGLE_SHUFFLE, Bundle.EMPTY))
            .build()
        return ImmutableList.of(like, shuffleButton)
    }

    companion object {
        private const val ACTION_TOGGLE_LIKE = "com.kyawzinlinn.sonora.TOGGLE_LIKE"
        private const val ACTION_TOGGLE_SHUFFLE = "com.kyawzinlinn.sonora.TOGGLE_SHUFFLE"
        const val ACTION_SET_CROSSFADE = "com.kyawzinlinn.sonora.SET_CROSSFADE"
        const val EXTRA_CROSSFADE_SECONDS = "crossfade_seconds"
        const val ACTION_SET_VOLUME = "com.kyawzinlinn.sonora.SET_VOLUME"
        const val EXTRA_USER_VOLUME = "user_volume"
        /** Same string the app reads in AppViewModel.handleIncomingIntent. */
        const val EXTRA_OPEN_NOW_PLAYING = "com.kyawzinlinn.sonora.OPEN_NOW_PLAYING"
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaLibrarySession? {
        return mediaLibrarySession
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        val player = mediaLibrarySession?.player
        if (player == null || !player.playWhenReady || player.mediaItemCount == 0) {
            stopSelf()
        }
    }

    override fun onDestroy() {
        audioDeviceCallback?.let { cb -> audioManagerRef?.unregisterAudioDeviceCallback(cb) }
        audioDeviceCallback = null
        AudioOutputHolder.onRefreshDevices = null
        AudioOutputHolder.onSelectDevice = null
        updateAudioEffectControlSession(C.AUDIO_SESSION_ID_UNSET)
        crossfadeMonitorJob?.cancel()
        crossfadeFadeJob?.cancel()
        tailPlayer?.release()
        tailPlayer = null
        serviceScope.cancel()
        mediaLibrarySession?.run {
            player.release()
            release()
            mediaLibrarySession = null
        }
        super.onDestroy()
    }

    private fun BrowseMediaNode.toBrowseMediaItem(): MediaItem {
        val metadata = MediaMetadata.Builder()
            .setTitle(title)
            .setArtist(subtitle)
            .setArtworkUri(artworkUrl?.let(Uri::parse))
            .setIsBrowsable(isBrowsable)
            .setIsPlayable(isPlayable)
            .build()
        return MediaItem.Builder()
            .setMediaId(id)
            .setMediaMetadata(metadata)
            .build()
    }

    private fun setupAudioOutputRouting(primary: ExoPlayer, secondary: ExoPlayer) {
        val am = getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
        audioManagerRef = am

        fun refresh() {
            val raw = am.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
            val mapped = raw.mapNotNull { info -> info.toOutputDeviceUi() }
                .distinctBy { it.kind to it.name }
            AudioOutputHolder.updateDevices(mapped)
        }

        AudioOutputHolder.onRefreshDevices = { refresh() }
        AudioOutputHolder.onSelectDevice = { deviceId ->
            val target = deviceId?.let { id ->
                am.getDevices(AudioManager.GET_DEVICES_OUTPUTS).firstOrNull { it.id == id }
            }
            primary.setPreferredAudioDevice(target)
            secondary.setPreferredAudioDevice(target)
            AudioOutputHolder.updateSelectedDevice(target?.id)
        }
        val cb = object : AudioDeviceCallback() {
            override fun onAudioDevicesAdded(addedDevices: Array<out AudioDeviceInfo>?) = refresh()
            override fun onAudioDevicesRemoved(removedDevices: Array<out AudioDeviceInfo>?) {
                val activeId = AudioOutputHolder.selectedDeviceId.value
                if (activeId != null) {
                    val stillPresent = am.getDevices(AudioManager.GET_DEVICES_OUTPUTS).any { it.id == activeId }
                    if (!stillPresent) {
                        primary.setPreferredAudioDevice(null)
                        secondary.setPreferredAudioDevice(null)
                        AudioOutputHolder.updateSelectedDevice(null)
                    }
                }
                refresh()
            }
        }
        audioDeviceCallback = cb
        am.registerAudioDeviceCallback(cb, null)
        refresh()
    }

    private fun AudioDeviceInfo.toOutputDeviceUi(): AudioOutputDeviceUi? {
        val (kind, typeLabel) = when (type) {
            AudioDeviceInfo.TYPE_BUILTIN_SPEAKER -> AudioOutputKind.SPEAKER to "Built-in Speaker"
            AudioDeviceInfo.TYPE_WIRED_HEADSET,
            AudioDeviceInfo.TYPE_WIRED_HEADPHONES,
            -> AudioOutputKind.WIRED to "Wired Headphones"
            AudioDeviceInfo.TYPE_USB_DEVICE,
            AudioDeviceInfo.TYPE_USB_HEADSET,
            -> AudioOutputKind.USB_DAC to "USB Audio / DAC"
            AudioDeviceInfo.TYPE_BLUETOOTH_A2DP -> AudioOutputKind.BLUETOOTH to "Bluetooth Audio"
            AudioDeviceInfo.TYPE_HDMI,
            AudioDeviceInfo.TYPE_HDMI_ARC,
            -> AudioOutputKind.HDMI to "HDMI Output"
            else -> if (Build.VERSION.SDK_INT >= 31 && (type == AudioDeviceInfo.TYPE_BLE_HEADSET || type == AudioDeviceInfo.TYPE_BLE_SPEAKER)) {
                AudioOutputKind.BLUETOOTH to "LE Audio"
            } else {
                return null
            }
        }
        val rawName = productName?.toString()?.trim().orEmpty()
        val displayName = if (rawName.isNotBlank() && !rawName.equals("Android", ignoreCase = true)) {
            rawName
        } else {
            typeLabel
        }
        return AudioOutputDeviceUi(
            id = id,
            name = displayName,
            typeLabel = typeLabel,
            kind = kind,
            sampleRatesHz = sampleRates.toList(),
        )
    }

    @OptIn(UnstableApi::class)
    private fun publishAudioSignal(player: ExoPlayer) {
        val fmt = player.audioFormat
        if (fmt == null) {
            AudioSignalHolder.update(null)
            return
        }
        AudioSignalHolder.update(
            AudioSignalInfo(
                codec = formatCodecLabel(fmt.sampleMimeType, fmt.codecs),
                bitrateKbps = fmt.bitrate.takeIf { it > 0 }?.let { it / 1000 },
                sampleRateHz = fmt.sampleRate.takeIf { it > 0 },
                channelCount = fmt.channelCount.takeIf { it > 0 },
                outputFormat = "32-bit Float PCM",
            ),
        )
    }

    private fun formatCodecLabel(mimeType: String?, codecs: String?): String? {
        val m = mimeType?.lowercase().orEmpty()
        val c = codecs?.lowercase().orEmpty()
        return when {
            m.contains("opus") || c.contains("opus") -> "Opus"
            m.contains("flac") || c.contains("flac") -> "FLAC"
            m.contains("mp4a") || c.startsWith("mp4a") || m.contains("aac") -> "AAC"
            m.contains("mpeg") || m.contains("mp3") -> "MP3"
            m.contains("vorbis") -> "Vorbis"
            m.contains("wav") || m.contains("raw") -> "PCM"
            else -> mimeType?.substringAfter('/')?.uppercase()
        }
    }

    private fun <T> immediateFuture(value: T): ListenableFuture<T> =
        CompletableFutureListenableFuture(CompletableFuture.completedFuture(value))

    private fun <T> suspendToFuture(block: suspend () -> T): ListenableFuture<T> {
        val completable = CompletableFuture<T>()
        serviceScope.launch {
            try {
                completable.complete(block())
            } catch (t: Throwable) {
                completable.completeExceptionally(t)
            }
        }
        return CompletableFutureListenableFuture(completable)
    }

    private class CompletableFutureListenableFuture<T>(
        private val delegate: CompletableFuture<T>,
    ) : ListenableFuture<T> {
        override fun addListener(listener: Runnable, executor: Executor) {
            delegate.whenComplete { _, _ -> executor.execute(listener) }
        }
        override fun cancel(mayInterruptIfRunning: Boolean): Boolean = delegate.cancel(mayInterruptIfRunning)
        override fun isCancelled(): Boolean = delegate.isCancelled
        override fun isDone(): Boolean = delegate.isDone
        override fun get(): T = delegate.get()
        override fun get(timeout: Long, unit: TimeUnit): T = delegate.get(timeout, unit)
    }
}
