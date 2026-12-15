package com.kyawzinlinn.sonora.desktop

import com.kyawzinlinn.sonora.playback.PlaybackController
import dev.nucleusframework.media.control.MediaControlEvent
import dev.nucleusframework.media.control.MediaControlService
import dev.nucleusframework.media.control.MediaMetadata
import dev.nucleusframework.media.control.MediaPlaybackState
import dev.nucleusframework.media.control.MediaPlaybackStatus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import org.koin.mp.KoinPlatform
import kotlin.math.abs

/**
 * Puts Sonora in the system's media controls: Now Playing / Control Center and media keys on macOS,
 * the media flyout and keys on Windows, MPRIS (GNOME, KDE, playerctl) on Linux. Shows the song's
 * title, artist and artwork, and lets the system play, pause, skip and seek.
 */
class DesktopMediaSession private constructor(private val scope: CoroutineScope?) {

    fun stop() {
        scope?.cancel()
        runCatching { MediaControlService.detach() }
    }

    companion object {
        fun start(): DesktopMediaSession {
            val player = KoinPlatform.getKoinOrNull()?.getOrNull<PlaybackController>()
                ?: return DesktopMediaSession(null)
            val available = runCatching { MediaControlService.isAvailable() }.getOrDefault(false)
            if (!available) return DesktopMediaSession(null)
            runCatching { MediaControlService.configure() }.onFailure { return DesktopMediaSession(null) }

            MediaControlService.attach { event ->
                when (event) {
                    is MediaControlEvent.Play -> player.play()
                    is MediaControlEvent.Pause -> player.pause()
                    is MediaControlEvent.Toggle -> player.togglePlayPause()
                    is MediaControlEvent.Next -> player.skipToNext()
                    is MediaControlEvent.Previous -> player.skipToPrevious()
                    is MediaControlEvent.Stop -> player.pause()
                    is MediaControlEvent.SeekBy ->
                        player.seekTo((currentPositionMs + event.offsetMs).coerceAtLeast(0L))
                    is MediaControlEvent.SetPosition -> player.seekTo(event.positionMs.coerceAtLeast(0L))
                    else -> Unit
                }
            }

            val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
            // Song and play/pause changes.
            scope.launch {
                player.snapshot
                    .map { Triple(it.currentTrack?.id, it.isPlaying, it.currentTrack) }
                    .distinctUntilChanged { a, b -> a.first == b.first && a.second == b.second }
                    .collect { (_, playing, track) ->
                        runCatching {
                            if (track == null) {
                                MediaControlService.setPlaybackState(MediaPlaybackState(MediaPlaybackStatus.STOPPED, 0L))
                            } else {
                                MediaControlService.setMetadata(
                                    MediaMetadata(
                                        title = track.title,
                                        artist = track.artist,
                                        coverUrl = track.artworkUrl,
                                        duration = track.durationMs.takeIf { it > 0L },
                                    ),
                                )
                                MediaControlService.setPlaybackState(
                                    MediaPlaybackState(
                                        if (playing) MediaPlaybackStatus.PLAYING else MediaPlaybackStatus.PAUSED,
                                        currentPositionMs,
                                    ),
                                )
                            }
                        }
                    }
            }
            // Keep the system's position right after seeks: the system extrapolates while playing, so
            // only a jump away from that needs to be sent.
            scope.launch {
                var lastPos = 0L
                var lastAt = 0L
                player.positionFlow.collect { p ->
                    currentPositionMs = p.positionMs
                    val now = System.currentTimeMillis()
                    val expected = lastPos + if (player.snapshot.value.isPlaying) now - lastAt else 0L
                    if (abs(p.positionMs - expected) > 2_500L) {
                        runCatching {
                            MediaControlService.setPlaybackState(
                                MediaPlaybackState(
                                    if (player.snapshot.value.isPlaying) MediaPlaybackStatus.PLAYING else MediaPlaybackStatus.PAUSED,
                                    p.positionMs,
                                ),
                            )
                        }
                    }
                    lastPos = p.positionMs
                    lastAt = now
                }
            }
            return DesktopMediaSession(scope)
        }

        @Volatile
        private var currentPositionMs: Long = 0L
    }
}
