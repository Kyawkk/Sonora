package com.kyawzinlinn.sonora.desktop

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.background
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.size
import androidx.compose.ui.text.style.TextAlign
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
 * Floating lyrics for Desktop: a compact black pill at the top of the screen with the current line,
 * opening up to show the next line on hover. It follows the song. It shows while a song with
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
        state = rememberWindowState(size = DpSize(640.dp, 104.dp), position = WindowPosition(Alignment.TopCenter)),
        title = "Sonora lyrics",
        undecorated = true,
        transparent = true,
        resizable = false,
        alwaysOnTop = true,
        focusable = false,
    ) {
        val density = LocalDensity.current.density
        val hover = remember { MutableInteractionSource() }
        val hovered by hover.collectIsHoveredAsState()
        // A compact black pill that opens up to show the next line while the pointer is over it.
        val pillWidth by animateDpAsState(if (hovered) 600.dp else 340.dp, tween(280), label = "pillWidth")
        val pillHeight by animateDpAsState(if (hovered) 92.dp else 46.dp, tween(280), label = "pillHeight")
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
                .hoverable(hover),
            contentAlignment = Alignment.TopCenter,
        ) {
            Box(
                modifier = Modifier
                    .padding(top = 6.dp)
                    .size(pillWidth, pillHeight)
                    .background(Color.Black, RoundedCornerShape(percent = 50))
                    .border(1.dp, Color(0x26FFFFFF), RoundedCornerShape(percent = 50))
                    .padding(horizontal = 24.dp),
                contentAlignment = Alignment.Center,
            ) {
                AnimatedContent(
                    targetState = index,
                    transitionSpec = {
                        (slideInVertically(tween(300)) { it / 2 } + fadeIn(tween(300))) togetherWith
                            (slideOutVertically(tween(150)) { -it / 2 } + fadeOut(tween(120)))
                    },
                    label = "floatingLyric",
                ) { i ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        BasicText(
                            text = activeLines.getOrNull(i)?.text?.takeIf { it.isNotBlank() } ?: "♪",
                            maxLines = if (hovered) 2 else 1,
                            overflow = TextOverflow.Ellipsis,
                            style = TextStyle(
                                color = Color.White,
                                fontSize = if (hovered) 19.sp else 15.sp,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center,
                            ),
                        )
                        if (hovered) {
                            BasicText(
                                text = activeLines.getOrNull(i + 1)?.text.orEmpty(),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(top = 4.dp),
                                style = TextStyle(
                                    color = Color(0x99FFFFFF),
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium,
                                    textAlign = TextAlign.Center,
                                ),
                            )
                        }
                    }
                }
            }
        }
    }
}

/** Show the next line a hair early so the window leads the voice. */
private const val LEAD_MS = 150L
