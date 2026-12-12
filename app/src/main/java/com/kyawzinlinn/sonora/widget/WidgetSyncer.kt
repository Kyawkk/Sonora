package com.kyawzinlinn.sonora.widget

import android.content.Context
import com.kyawzinlinn.sonora.domain.repository.LibraryRepository
import com.kyawzinlinn.sonora.playback.PlaybackController
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Keeps the home-screen widget in step with playback for as long as the app process lives, not
 * only while a screen is open. Without this the widget never changes after a tap (play/pause,
 * like, next) once the app is in the background.
 */
@Singleton
class WidgetSyncer @Inject constructor(
    @ApplicationContext private val context: Context,
    private val playbackController: PlaybackController,
    private val libraryRepository: LibraryRepository,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var started = false
    private var startedAt = 0L

    fun start() {
        if (started) return
        started = true
        startedAt = android.os.SystemClock.elapsedRealtime()
        scope.launch {
            combine(
                playbackController.snapshot,
                libraryRepository.observeLikedSongIds(),
            ) { snapshot, likedIds ->
                snapshot to (snapshot.currentTrack?.id?.let { it in likedIds } == true)
            }
                .distinctUntilChanged { a, b ->
                    a.first.currentTrack?.id == b.first.currentTrack?.id &&
                        a.first.currentTrack?.artworkUrl == b.first.currentTrack?.artworkUrl &&
                        a.first.isPlaying == b.first.isPlaying &&
                        a.second == b.second
                }
                .collect { (snapshot, liked) ->
                    // Right after the process starts the player has not connected yet and the
                    // snapshot is empty; don't wipe the widget's last song with that.
                    val settling = android.os.SystemClock.elapsedRealtime() - startedAt < STARTUP_GRACE_MS
                    if (snapshot.currentTrack == null && settling) return@collect
                    SonoraWidgetStateStore.sync(context, snapshot, liked)
                }
        }
    }

    private companion object {
        const val STARTUP_GRACE_MS = 5_000L
    }
}
