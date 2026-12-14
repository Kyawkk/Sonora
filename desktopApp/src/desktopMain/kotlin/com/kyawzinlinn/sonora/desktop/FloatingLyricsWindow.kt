package com.kyawzinlinn.sonora.desktop

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Alignment
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import kotlin.math.roundToInt
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.WindowPosition
import androidx.compose.ui.window.rememberWindowState
import com.kyawzinlinn.sonora.data.lyrics.LrcParser
import com.kyawzinlinn.sonora.data.lyrics.LyricsLine
import com.kyawzinlinn.sonora.data.lyrics.LyricsRepository
import com.kyawzinlinn.sonora.data.preferences.UserPreferencesRepository
import com.kyawzinlinn.sonora.domain.model.AppResult
import com.kyawzinlinn.sonora.playback.PlaybackController
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import org.koin.mp.KoinPlatform

/**
 * Floating lyrics for Desktop, like the floating bar on Android: a small always-on-top window with
 * the current line (and a preview of the next) that follows the song. It shows while a song with
 * timed lyrics plays, the "Floating lyrics" setting is on, and Sonora itself isn't the focused
 * window. Drag it anywhere.
 */
@Composable
fun FloatingLyricsWindow(appFocused: Boolean) {
    val koin = remember { KoinPlatform.getKoin() }
    val player = remember { koin.getOrNull<PlaybackController>() } ?: return
    val lyricsRepository = remember { koin.getOrNull<LyricsRepository>() } ?: return
    val preferences = remember { koin.getOrNull<UserPreferencesRepository>() } ?: return

    val enabled by remember { preferences.preferences.map { it.lyricsOverlayEnabled }.distinctUntilChanged() }
        .collectAsState(false)
    val snapshot by player.snapshot.collectAsState()
    val track = snapshot.currentTrack

    var lines by remember { mutableStateOf<List<LyricsLine>?>(null) }
    LaunchedEffect(track?.id) {
        lines = null
        if (track != null && !track.isLiveStream) {
            val result = lyricsRepository.fetchLyrics(track.title, track.artist, track.durationMs, track.id)
            lines = (result as? AppResult.Success)?.data?.takeIf { it.isSynced }?.syncedLines
        }
    }

    var index by remember { mutableIntStateOf(-1) }
    val activeLines = lines
    LaunchedEffect(activeLines) {
        if (activeLines.isNullOrEmpty()) return@LaunchedEffect
        player.positionFlow.collect { index = LrcParser.activeLineIndex(activeLines, it.positionMs + LEAD_MS) }
    }

    val visible = enabled && !appFocused && snapshot.isPlaying && !activeLines.isNullOrEmpty()
    if (!visible || activeLines == null) return

    Window(
        onCloseRequest = {},
        state = rememberWindowState(size = DpSize(640.dp, 112.dp), position = WindowPosition(Alignment.TopCenter)),
        title = "Sonora lyrics",
        undecorated = true,
        transparent = true,
        resizable = false,
        alwaysOnTop = true,
        focusable = false,
    ) {
        val density = LocalDensity.current.density
        Box(Modifier.fillMaxSize()) {
            // Drag anywhere on the bar to move the window (AWT positions are in dp-like points).
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) {
                        detectDragGestures { change, drag ->
                            change.consume()
                            window.setLocation(
                                window.x + (drag.x / density).roundToInt(),
                                window.y + (drag.y / density).roundToInt(),
                            )
                        }
                    }
                    .fillMaxSize()
                    .padding(8.dp)
                    .background(
                        Brush.horizontalGradient(listOf(Color(0xF2201836), Color(0xF2121216))),
                        RoundedCornerShape(24.dp),
                    )
                    .border(1.dp, Color(0x2EFFFFFF), RoundedCornerShape(24.dp))
                    .padding(horizontal = 22.dp, vertical = 12.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                AnimatedContent(
                    targetState = index,
                    transitionSpec = {
                        (slideInVertically(tween(320)) { it / 2 } + fadeIn(tween(320))) togetherWith
                            (slideOutVertically(tween(160)) { -it / 2 } + fadeOut(tween(130)))
                    },
                    label = "floatingLyric",
                ) { i ->
                    Column {
                        BasicText(
                            text = activeLines.getOrNull(i)?.text?.takeIf { it.isNotBlank() } ?: "♪",
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            style = TextStyle(color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold),
                        )
                        BasicText(
                            text = activeLines.getOrNull(i + 1)?.text.orEmpty(),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(top = 4.dp),
                            style = TextStyle(color = Color(0x99FFFFFF), fontSize = 15.sp, fontWeight = FontWeight.Medium),
                        )
                    }
                }
            }
        }
    }
}

/** Show the next line a hair early so the window leads the voice. */
private const val LEAD_MS = 150L
