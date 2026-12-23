package com.kyawzinlinn.sonora.playback.service

import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.media.audiofx.AudioEffect
import android.net.Uri
import android.os.Bundle
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.datasource.HttpDataSource
import androidx.media3.datasource.ResolvingDataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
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
import com.kyawzinlinn.sonora.playback.mapper.toMediaItem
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
    private var crossfadeSeconds: Int = 0
    private var userVolume: Float = 1f
    private var preloadedTailMediaId: String? = null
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
        val mediaSourceFactory = DefaultMediaSourceFactory(this, extractorsFactory)
            .setDataSourceFactory(playbackDataSourceFactory)
            .setLoadErrorHandlingPolicy(loadErrorHandlingPolicy)

        val player = ExoPlayer.Builder(this)
            .setMediaSourceFactory(mediaSourceFactory)
            .setLoadControl(loadControl)
            .setAudioAttributes(audioAttributes, /* handleAudioFocus = */ true)
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_NETWORK)
            .build()

        val secondary = ExoPlayer.Builder(this)
            .setMediaSourceFactory(mediaSourceFactory)
            .setLoadControl(loadControl)
            .setAudioAttributes(audioAttributes, /* handleAudioFocus = */ false)
            .build()
        tailPlayer = secondary

        fun effectiveCrossfadeMs(): Long = if (crossfadeSeconds > 0) crossfadeSeconds * 1_000L else 2_200L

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
            secondary.stop()
            secondary.clearMediaItems()
            player.volume = userVolume
        }

        fun ensureCrossfadeMonitor() {
            crossfadeMonitorJob?.cancel()
            crossfadeMonitorJob = serviceScope.launch {
                while (isActive) {
                    if (!isCrossfading && player.isPlaying && !player.isCurrentMediaItemLive && player.hasNextMediaItem()) {
                        val duration = player.duration
                        val position = player.currentPosition
                        val crossfadeMs = effectiveCrossfadeMs()
                        if (duration > crossfadeMs * 2 && position >= 0L) {
                            val remaining = duration - position
                            val outgoingItem = player.currentMediaItem
                            if (outgoingItem != null &&
                                remaining in (crossfadeMs + 1L)..(crossfadeMs + 9_000L) &&
                                preloadedTailMediaId != outgoingItem.mediaId
                            ) {
                                val preloadPos = (duration - crossfadeMs - 250L).coerceAtLeast(0L)
                                preloadedTailMediaId = outgoingItem.mediaId
                                secondary.volume = 0f
                                secondary.setMediaItem(outgoingItem, preloadPos)
                                secondary.prepare()
                                secondary.playWhenReady = false
                            }
                            if (remaining in 1L..crossfadeMs && outgoingItem != null) {
                                isCrossfading = true
                                val speed = player.playbackParameters.speed
                                secondary.setPlaybackSpeed(speed)
                                secondary.volume = userVolume
                                if (preloadedTailMediaId == outgoingItem.mediaId) {
                                    secondary.seekTo(position)
                                } else {
                                    secondary.setMediaItem(outgoingItem, position)
                                    secondary.prepare()
                                }
                                secondary.play()

                                player.volume = 0f
                                player.seekToNextMediaItem()
                                player.play()

                                crossfadeFadeJob?.cancel()
                                crossfadeFadeJob = serviceScope.launch {
                                    val steps = (crossfadeMs / 30L).toInt().coerceIn(40, 280)
                                    val stepDelay = (crossfadeMs / steps).coerceAtLeast(16L)
                                    for (i in 1..steps) {
                                        if (!player.isPlaying) {
                                            secondary.pause()
                                            while (isActive && !player.isPlaying && isCrossfading) {
                                                delay(100L)
                                            }
                                            if (isCrossfading && player.isPlaying) secondary.play()
                                        }
                                        // Hold outgoing track at full volume briefly if incoming is still buffering.
                                        if (i <= 6 && player.playbackState == Player.STATE_BUFFERING) {
                                            var waitCount = 0
                                            while (isActive && isCrossfading && player.playbackState == Player.STATE_BUFFERING && waitCount < 30) {
                                                delay(50L)
                                                waitCount++
                                            }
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
                    }
                    delay(100L)
                }
            }
        }
        ensureCrossfadeMonitor()

        audioSessionHolder.updateAudioSessionId(player.audioSessionId)
        updateAudioEffectControlSession(player.audioSessionId)
        player.addListener(
            object : Player.Listener {
                override fun onAudioSessionIdChanged(audioSessionId: Int) {
                    audioSessionHolder.updateAudioSessionId(audioSessionId)
                    updateAudioEffectControlSession(audioSessionId)
                }

                override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                    currentMediaId.value = mediaItem?.mediaId
                    if (reason != Player.MEDIA_ITEM_TRANSITION_REASON_AUTO && !isCrossfading) {
                        preloadedTailMediaId = null
                        player.volume = userVolume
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
