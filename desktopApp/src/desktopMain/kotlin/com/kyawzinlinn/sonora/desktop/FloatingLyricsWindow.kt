package com.kyawzinlinn.sonora.desktop

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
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
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import org.koin.mp.KoinPlatform
import kotlin.math.roundToInt

/**
 * Floating lyrics for Desktop: a compact black pill at the top of the screen with the current line,
 * opening up to show the next line on hover. The line fills with light as it is sung, new lines
 * rise in as the old one lifts away, and the pill grows or shrinks to fit the text. It shows while
 * a song with timed lyrics plays, the "Floating lyrics" setting is on, and Sonora itself isn't the
 * focused window. Drag it anywhere.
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
    var progress by remember { mutableFloatStateOf(0f) }
    val activeLines = lines
    LaunchedEffect(activeLines) {
        if (activeLines.isNullOrEmpty()) return@LaunchedEffect
        player.positionFlow.collect { position ->
            val now = position.positionMs + LEAD_MS
            val i = LrcParser.activeLineIndex(activeLines, now)
            val start = activeLines.getOrNull(i)?.timestampMs ?: 0L
            val end = activeLines.getOrNull(i + 1)?.timestampMs ?: (start + DEFAULT_LINE_MS)
            index = i
            progress = ((now - start).toFloat() / (end - start).coerceAtLeast(1L)).coerceIn(0f, 1f)
        }
    }

    val wanted = enabled && !appFocused && snapshot.isPlaying && !activeLines.isNullOrEmpty()
    // Keep the window alive for a moment after it should go, so it can fade out instead of vanishing.
    var present by remember { mutableStateOf(false) }
    LaunchedEffect(wanted) {
        if (wanted) {
            present = true
        } else {
            delay(EXIT_MS)
            present = false
        }
    }
    if (!present || activeLines == null) return

    Window(
        onCloseRequest = {},
        state = rememberWindowState(size = DpSize(660.dp, 110.dp), position = WindowPosition(Alignment.TopCenter)),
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

        // Drops in from above when it appears and lifts away when it goes.
        var appeared by remember { mutableStateOf(false) }
        LaunchedEffect(Unit) { appeared = true }
        val presence by animateFloatAsState(
            targetValue = if (appeared && wanted) 1f else 0f,
            animationSpec = spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMediumLow),
            label = "presence",
        )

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
                    .padding(top = 8.dp)
                    .graphicsLayer {
                        alpha = presence.coerceIn(0f, 1f)
                        translationY = (1f - presence) * -24.dp.toPx()
                        val s = 0.92f + 0.08f * presence
                        scaleX = s
                        scaleY = s
                    }
                    // The pill follows its text: it grows for a long line and when the next line opens.
                    .animateContentSize(spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMedium))
                    .widthIn(min = 220.dp, max = if (hovered) 620.dp else 460.dp)
                    .background(Color.Black, RoundedCornerShape(percent = 50))
                    .border(1.dp, Color(0x26FFFFFF), RoundedCornerShape(percent = 50))
                    .padding(horizontal = 26.dp, vertical = if (hovered) 14.dp else 12.dp)
                    .clipToBounds(),
                contentAlignment = Alignment.Center,
            ) {
                AnimatedContent(
                    targetState = index,
                    transitionSpec = {
                        // Forward in the song: the old line lifts and fades, the new one rises in.
                        val forward = targetState >= initialState
                        val offset: (Int) -> Int = { h -> if (forward) h / 2 else -h / 2 }
                        ContentTransform(
                            targetContentEnter = slideInVertically(tween(340)) { offset(it) } + fadeIn(tween(260, delayMillis = 60)),
                            initialContentExit = slideOutVertically(tween(220)) { -offset(it) } + fadeOut(tween(150)),
                            sizeTransform = SizeTransform(clip = false),
                        )
                    },
                    label = "floatingLyric",
                ) { i ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        val text = activeLines.getOrNull(i)?.text?.takeIf { it.isNotBlank() } ?: "♪"
                        // Only the line that is current fills; a line on its way out stays fully lit.
                        val target = if (i == index) progress else 1f
                        val fill by animateFloatAsState(target, tween(220, easing = LinearEasing), label = "fill")
                        KaraokeLine(text = text, fill = if (hovered) 1f else fill, large = hovered)
                        // The preview line fades in under it while hovering.
                        androidx.compose.animation.AnimatedVisibility(
                            visible = hovered,
                            enter = fadeIn(tween(220, delayMillis = 80)),
                            exit = fadeOut(tween(120)),
                        ) {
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

/** A line that lights up from left to right as it is sung (a dim copy with a bright copy clipped on top). */
@Composable
private fun KaraokeLine(text: String, fill: Float, large: Boolean) {
    val fontSize = if (large) 19.sp else 15.sp
    val maxLines = if (large) 2 else 1
    Box {
        BasicText(
            text = text,
            maxLines = maxLines,
            overflow = TextOverflow.Ellipsis,
            style = TextStyle(color = Color(0x73FFFFFF), fontSize = fontSize, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center),
        )
        BasicText(
            text = text,
            maxLines = maxLines,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.drawWithContent {
                clipRect(right = size.width * fill.coerceIn(0f, 1f)) { this@drawWithContent.drawContent() }
            },
            style = TextStyle(color = Color.White, fontSize = fontSize, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center),
        )
    }
}

/** Show the next line a hair early so the window leads the voice. */
private const val LEAD_MS = 150L

/** How long a line lasts when the lyrics give no end time (the last line). */
private const val DEFAULT_LINE_MS = 4_000L

/** Time the window stays after it should go, for the fade-out. */
private const val EXIT_MS = 320L
