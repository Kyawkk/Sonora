package com.kyawzinlinn.sonora.playback.service

import android.content.Intent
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
import androidx.media3.datasource.ResolvingDataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.upstream.DefaultLoadErrorHandlingPolicy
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
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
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

    @OptIn(UnstableApi::class)
    override fun onCreate() {
        super.onCreate()
        val audioAttributes = AudioAttributes.Builder()
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .setUsage(C.USAGE_MEDIA)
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
        val mediaSourceFactory = DefaultMediaSourceFactory(this, extractorsFactory)
            .setDataSourceFactory(playbackDataSourceFactory)
            .setLoadErrorHandlingPolicy(DefaultLoadErrorHandlingPolicy(6))

        val player = ExoPlayer.Builder(this)
            .setMediaSourceFactory(mediaSourceFactory)
            .setLoadControl(loadControl)
            .setAudioAttributes(audioAttributes, /* handleAudioFocus = */ true)
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_NETWORK)
            .build()

        audioSessionHolder.updateAudioSessionId(player.audioSessionId)
        player.addListener(
            object : Player.Listener {
                override fun onAudioSessionIdChanged(audioSessionId: Int) {
                    audioSessionHolder.updateAudioSessionId(audioSessionId)
                }

                override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                    currentMediaId.value = mediaItem?.mediaId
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

    private companion object {
        const val ACTION_TOGGLE_LIKE = "com.kyawzinlinn.sonora.TOGGLE_LIKE"
        const val ACTION_TOGGLE_SHUFFLE = "com.kyawzinlinn.sonora.TOGGLE_SHUFFLE"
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
