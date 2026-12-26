package com.kyawzinlinn.sonora.feature.player

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import com.kyawzinlinn.sonora.core.designsystem.component.verticalFadingEdge
import com.kyawzinlinn.sonora.ui.components.SonoraGlassEdgeBox
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameMillis
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.zIndex
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.ResolvedTextDirection
import androidx.compose.ui.unit.dp
import com.kyawzinlinn.sonora.core.designsystem.resources.Res
import com.kyawzinlinn.sonora.core.designsystem.resources.action_share
import com.kyawzinlinn.sonora.core.designsystem.resources.lyrics_sync
import com.kyawzinlinn.sonora.core.designsystem.theme.SonoraShapes
import com.kyawzinlinn.sonora.core.designsystem.theme.SonoraSpacing
import com.kyawzinlinn.sonora.data.lyrics.LrcParser
import com.kyawzinlinn.sonora.data.lyrics.LyricsLine
import com.kyawzinlinn.sonora.playback.model.PlaybackPosition
import com.kyawzinlinn.sonora.ui.components.platformSupportsLineBlur
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withTimeoutOrNull
import org.jetbrains.compose.resources.stringResource
import kotlin.concurrent.Volatile
import kotlin.math.abs
import kotlin.time.TimeSource

/** Gaps at least this long show the breathing "instrumental" dots. */
private const val INSTRUMENTAL_GAP_MS = 5_000L
/** Fallback length for the last line, which has no next timestamp. */
private const val LAST_LINE_MS = 5_000L
/** Hand scrolling pauses auto-follow; it resumes after this long without touching. */
private const val RESUME_FOLLOW_MS = 4_000L
/** The player reports position every ~300 ms; frames in between are extrapolated up to this. */
private const val MAX_EXTRAPOLATION_MS = 450L
/** Start the fill a touch early so it leads the voice instead of trailing it. */
private const val FILL_LEAD_MS = 120L
/** Shift active-line highlight slightly ahead so the scroll & scale land on the vocal downbeat. */
private const val ACTIVE_LINE_LEAD_MS = 65L
private const val GLIDE_MS = 500
private val AppleEaseOut = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)

/** 0..1 entrance of a line [rank] steps from the current one, given the list-wide [reveal] 0..1. */
private fun revealProgress(reveal: Float, rank: Int): Float {
    if (reveal >= 1f) return 1f
    val t = (reveal * 1.9f - rank.coerceAtMost(8) * 0.1f).coerceIn(0f, 1f)
    return t * t * (3f - 2f * t)
}

/**
 * Playback clock shared by the lyrics: the player's ~300 ms position updates, extrapolated to the
 * current frame. Plain fields (not Compose state), so reading it never triggers recomposition; the
 * few things that animate (the active line, the instrumental dots) request frames themselves.
 */
private class LyricsClock {
    @Volatile private var anchorPos = 0L
    @Volatile private var anchorAt = 0L
    @Volatile private var lastNow = 0L
    /** Media ms per wall-clock ms, learned from consecutive updates so 0.5x / 2x playback stays smooth. */
    @Volatile private var rate = 1f
    @Volatile var advancing = false
        private set
    val seekEvents = Channel<Unit>(Channel.CONFLATED)

    fun update(positionMs: Long) {
        val nowWall = uptimeMillis()
        val delta = positionMs - anchorPos
        val wall = nowWall - anchorAt
        val isSeek = delta < -100L || delta > 1_200L
        if (isSeek) {
            // Keep advancing state on seeks while playing so lyrics don't stall for 300 ms.
            anchorPos = positionMs
            anchorAt = nowWall
            lastNow = positionMs
            seekEvents.trySend(Unit)
            return
        }
        advancing = delta in 1L..1_200L
        if (advancing && wall in 60L..1_500L) {
            val sample = (delta.toFloat() / wall).coerceIn(0.4f, 2.6f)
            rate = rate * 0.6f + sample * 0.4f
        }
        anchorPos = positionMs
        anchorAt = nowWall
        if (!advancing) {
            lastNow = positionMs
            if (delta != 0L) seekEvents.trySend(Unit)
        }
    }

    fun notifySeek(targetMs: Long) {
        anchorPos = targetMs
        anchorAt = uptimeMillis()
        lastNow = targetMs
        seekEvents.trySend(Unit)
    }

    fun now(): Long {
        val value = if (advancing) {
            anchorPos + ((uptimeMillis() - anchorAt).coerceIn(0L, MAX_EXTRAPOLATION_MS) * rate).toLong()
        } else {
            anchorPos
        }
        // While playing, never step backwards by a few ms when a real update lands slightly behind.
        val result = if (advancing && value < lastNow && lastNow - value < 400L) lastNow else value
        lastNow = result
        return result
    }
}

/**
 * How long each line is actually sung. LRC only gives start times, and the gap to the next line
 * includes breaths and instrumental tails, so filling over the whole gap lags the voice. The song's
 * own singing pace (ms per character, from its tighter lines) estimates the sung length instead.
 */
private fun estimateSungDurations(lines: List<LyricsLine>): LongArray {
    fun weight(text: String) = text.count { !it.isWhitespace() }.coerceAtLeast(1)
    val rates = lines.indices.mapNotNull { i ->
        val text = lines[i].text
        val next = lines.getOrNull(i + 1)?.timestampMs ?: return@mapNotNull null
        val gap = next - lines[i].timestampMs
        if (text.isBlank() || gap !in 800L..8_000L) null else gap.toFloat() / weight(text)
    }.sorted()
    // Lower quartile: the lines sung most continuously, i.e. with the least pause after them.
    val msPerChar = rates.getOrNull(rates.size / 4) ?: 180f
    return LongArray(lines.size) { i ->
        val line = lines[i]
        val gap = (lines.getOrNull(i + 1)?.timestampMs ?: (line.timestampMs + LAST_LINE_MS)) - line.timestampMs
        val estimate = (weight(line.text) * msPerChar * 1.15f).toLong().coerceAtLeast(700L)
        minOf(gap, estimate).coerceAtLeast(1L)
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SyncedLyricsView(
    lines: List<LyricsLine>,
    source: String,
    positionFlow: Flow<PlaybackPosition>,
    onSeekTo: (Long) -> Unit,
    modifier: Modifier = Modifier,
    onShareLyric: ((List<String>, Int) -> Unit)? = null,
    fullScreen: Boolean = false,
    offsetMs: Long = 0L,
    @Suppress("UNUSED_PARAMETER") accentColor: Color = Color.Unspecified,
) {
    val clock = remember { LyricsClock() }
    LaunchedEffect(positionFlow) { positionFlow.collect { clock.update(it.positionMs) } }

    // Active line: woken at the exact next timestamp or immediately on any seek.
    var activeIndex by remember(lines) { mutableIntStateOf(-1) }
    LaunchedEffect(lines, offsetMs) {
        while (isActive) {
            val now = clock.now() + offsetMs
            val index = LrcParser.activeLineIndex(lines, now + ACTIVE_LINE_LEAD_MS)
            if (index != activeIndex) activeIndex = index
            val next = lines.getOrNull(index + 1)?.timestampMs
            val waitMs = if (next != null && clock.advancing) {
                (next - ACTIVE_LINE_LEAD_MS - now).coerceIn(16L, 250L)
            } else {
                250L
            }
            withTimeoutOrNull(waitMs) { clock.seekEvents.receive() }
        }
    }

    val sungDurations = remember(lines) { estimateSungDurations(lines) }
    val hasPrelude = remember(lines) { lines.isNotEmpty() && lines.first().timestampMs >= INSTRUMENTAL_GAP_MS }
    val itemOffset = if (hasPrelude) 1 else 0
    val allTextLines = remember(lines) { lines.map { it.text } }
    // High-contrast fill: full text colour over a dim version of itself, so it reads on any
    // artwork background (the accent colour often matches the background too closely).
    val textColor = MaterialTheme.colorScheme.onSurface
    val haptics = LocalHapticFeedback.current
    val anchorFraction = if (fullScreen) 0.33f else 0.40f
    val blurSupported = platformSupportsLineBlur()

    val listState = rememberLazyListState()
    val isDragged by listState.interactionSource.collectIsDraggedAsState()
    var followPaused by remember { mutableStateOf(false) }
    var positioned by remember(lines) { mutableStateOf(false) }
    // Lines fade and rise in one after another, from the current line outward, once the list has
    // jumped to it. One value for the whole list, read only inside graphicsLayer.
    val reveal = remember(lines) { androidx.compose.animation.core.Animatable(0f) }
    LaunchedEffect(positioned, lines) {
        if (positioned) reveal.animateTo(1f, tween(950, easing = FastOutSlowInEasing))
    }

    LaunchedEffect(activeIndex, followPaused, lines) {
        if (followPaused) return@LaunchedEffect
        val target = if (activeIndex < 0) 0 else activeIndex + itemOffset
        listState.glideToItem(target, anchorFraction, animate = positioned)
        positioned = true
    }
    LaunchedEffect(isDragged) {
        if (isDragged) followPaused = true
    }
    LaunchedEffect(followPaused, listState.isScrollInProgress) {
        if (followPaused && !listState.isScrollInProgress) {
            delay(RESUME_FOLLOW_MS)
            followPaused = false
        }
    }

    SonoraGlassEdgeBox(
        modifier = modifier.fillMaxSize(),
        topEdgeLength = 56.dp,
        bottomEdgeLength = 56.dp,
    ) { edgeSourceModifier ->
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val topPadding = maxHeight * anchorFraction
        androidx.compose.animation.AnimatedVisibility(
            visible = followPaused && activeIndex >= 0,
            enter = androidx.compose.animation.fadeIn(tween(200)),
            exit = androidx.compose.animation.fadeOut(tween(150)),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = SonoraSpacing.sm)
                .zIndex(1f),
        ) {
            androidx.compose.material3.Surface(
                onClick = { followPaused = false },
                shape = androidx.compose.foundation.shape.CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.85f),
            ) {
                Text(
                    text = "Jump to current",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = accentColor.takeIf { it != Color.Unspecified } ?: MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                )
            }
        }
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .then(edgeSourceModifier)
                .verticalFadingEdge(topFraction = 0.12f, bottomFraction = 0.14f),
            contentPadding = PaddingValues(
                start = if (fullScreen) SonoraSpacing.lg else SonoraSpacing.md,
                end = if (fullScreen) SonoraSpacing.lg else SonoraSpacing.md,
                top = topPadding,
                bottom = maxHeight - topPadding,
            ),
        ) {
            if (hasPrelude) {
                item(key = "prelude", contentType = "instrumental") {
                    InstrumentalItem(
                        active = activeIndex < 0,
                        startMs = 0L,
                        endMs = lines.first().timestampMs,
                        clock = clock,
                        color = textColor,
                        fullScreen = fullScreen,
                    )
                }
            }
            itemsIndexed(
                items = lines,
                key = { index, line -> "${index}_${line.timestampMs}" },
                contentType = { _, line -> if (line.text.isBlank()) "instrumental" else "line" },
            ) { index, line ->
                if (line.text.isBlank()) {
                    val endMs = lines.getOrNull(index + 1)?.timestampMs ?: (line.timestampMs + LAST_LINE_MS)
                    InstrumentalItem(
                        active = index == activeIndex && endMs - line.timestampMs >= INSTRUMENTAL_GAP_MS,
                        startMs = line.timestampMs,
                        endMs = endMs,
                        clock = clock,
                        color = textColor,
                        fullScreen = fullScreen,
                    )
                } else {
                    val signedDistance = if (activeIndex >= 0) index - activeIndex else index + 1
                    val distance = abs(signedDistance)
                    LyricLineItem(
                        text = line.text,
                        isActive = index == activeIndex,
                        signedDistance = signedDistance,
                        distance = distance,
                        startMs = line.timestampMs,
                        sungMs = sungDurations[index],
                        clock = clock,
                        textColor = textColor,
                        // Past and coming lines sit behind a soft blur; it clears while you browse.
                        blur = blurSupported && !followPaused,
                        fullScreen = fullScreen,
                        reveal = { reveal.value },
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            followPaused = false
                            val targetPositionMs = (line.timestampMs - offsetMs).coerceAtLeast(0L)
                            clock.notifySeek(targetPositionMs)
                            onSeekTo(targetPositionMs)
                        },
                        onLongClick = onShareLyric?.let { share -> { share(allTextLines, index) } },
                        onShare = if (onShareLyric != null) {
                            { onShareLyric(allTextLines, index) }
                        } else {
                            null
                        },
                    )
                }
            }
            item(key = "source", contentType = "source") {
                Text(
                    text = source,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = SonoraSpacing.xs, vertical = SonoraSpacing.md),
                )
            }
        }

        AnimatedVisibility(
            visible = followPaused,
            enter = fadeIn(tween(220)) + scaleIn(tween(220), initialScale = 0.85f),
            exit = fadeOut(tween(180)) + scaleOut(tween(180), targetScale = 0.85f),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = SonoraSpacing.md),
        ) {
            Surface(
                onClick = { followPaused = false },
                shape = CircleShape,
                color = MaterialTheme.colorScheme.inverseSurface.copy(alpha = 0.92f),
                contentColor = MaterialTheme.colorScheme.inverseOnSurface,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = SonoraSpacing.md, vertical = SonoraSpacing.xs),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(SonoraSpacing.xs),
                ) {
                    Icon(Icons.Rounded.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text(stringResource(Res.string.lyrics_sync), style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun LyricLineItem(
    text: String,
    isActive: Boolean,
    signedDistance: Int,
    distance: Int,
    startMs: Long,
    sungMs: Long,
    clock: LyricsClock,
    textColor: Color,
    blur: Boolean,
    fullScreen: Boolean,
    reveal: () -> Float,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)?,
    onShare: (() -> Unit)?,
) {
    // Depth by distance from the current line. Held as State<Float> and read strictly inside
    // graphicsLayer so animating them only redraws the layer, never recomposes the row.
    val alphaState = animateFloatAsState(
        targetValue = when {
            isActive -> 1f
            signedDistance == 1 -> 0.56f
            signedDistance == -1 -> 0.38f
            distance == 2 -> 0.26f
            else -> 0.16f
        },
        animationSpec = tween(GLIDE_MS, easing = AppleEaseOut),
        label = "lyricAlpha",
    )
    val scaleState = animateFloatAsState(
        targetValue = when {
            isActive -> 1.03f
            distance == 1 -> 0.965f
            distance == 2 -> 0.945f
            else -> 0.93f
        },
        animationSpec = spring(dampingRatio = 0.9f, stiffness = 240f),
        label = "lyricScale",
    )
    val activeLiftDpState = animateFloatAsState(
        targetValue = if (isActive) -2f else 0f,
        animationSpec = spring(dampingRatio = 0.9f, stiffness = 240f),
        label = "lyricLift",
    )
    val blurDpState = animateFloatAsState(
        targetValue = when {
            !blur || isActive -> 0f
            distance == 1 -> 1.1f
            distance == 2 -> 2.3f
            else -> 3.6f
        },
        animationSpec = tween(GLIDE_MS, easing = AppleEaseOut),
        label = "lyricBlur",
    )
    val shareAlphaState = animateFloatAsState(
        targetValue = if (isActive && onShare != null) 1f else 0f,
        animationSpec = tween(220),
        label = "lyricShareAlpha",
    )
    val density = LocalDensity.current
    val blurEffects = remember(density) {
        with(density) {
            listOf(
                null,
                BlurEffect(1.1.dp.toPx(), 1.1.dp.toPx(), TileMode.Decal),
                BlurEffect(2.3.dp.toPx(), 2.3.dp.toPx(), TileMode.Decal),
                BlurEffect(3.6.dp.toPx(), 3.6.dp.toPx(), TileMode.Decal),
            )
        }
    }

    // The active line asks for frames only while it is filling and the song is playing.
    var frameTick by remember { mutableLongStateOf(0L) }
    if (isActive) {
        LaunchedEffect(startMs, sungMs) {
            while (true) {
                val finished = clock.now() + FILL_LEAD_MS >= startMs + sungMs
                when {
                    // Keep ticking (slowly) so a seek back into this line, or a pause, still redraws.
                    finished -> { frameTick++; delay(200) }
                    clock.advancing -> withFrameMillis { frameTick = it }
                    else -> { frameTick++; delay(180) }
                }
            }
        }
    }

    var layout by remember { mutableStateOf<TextLayoutResult?>(null) }
    val textScale = LocalLyricsTextScale.current
    val base = if (fullScreen) MaterialTheme.typography.headlineLarge else MaterialTheme.typography.headlineSmall
    // Same weight for every line, so becoming active never re-wraps the text.
    val style = base.copy(
        fontWeight = FontWeight.Bold,
        fontSize = base.fontSize * textScale,
        lineHeight = base.lineHeight * textScale,
    )
    val unfilled = textColor.copy(alpha = 0.40f)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = if (fullScreen) SonoraSpacing.xs else SonoraSpacing.xxs)
            .clip(SonoraShapes.medium)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .graphicsLayer {
                val entrance = revealProgress(reveal(), distance)
                val s = scaleState.value
                scaleX = s
                scaleY = s
                this.alpha = alphaState.value * entrance
                translationY = (1f - entrance) * 22.dp.toPx() + activeLiftDpState.value.dp.toPx()
                transformOrigin = TransformOrigin(0f, 0.5f)
                val b = blurDpState.value
                renderEffect = if (b > 0.05f && platformSupportsLineBlur()) {
                    when {
                        b < 1.7f -> blurEffects[1]
                        b < 2.95f -> blurEffects[2]
                        else -> blurEffects[3]
                    }
                } else {
                    null
                }
            }
            // Inner padding gives the blur room inside the layer so its edges don't clip.
            .padding(vertical = 6.dp, horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = text,
            style = style,
            color = textColor,
            onTextLayout = { layout = it },
            modifier = Modifier
                .weight(1f)
                .graphicsLayer {
                    compositingStrategy = if (isActive) CompositingStrategy.Offscreen else CompositingStrategy.Auto
                }
                .drawWithContent {
                    drawContent()
                    if (isActive) {
                        if (frameTick < 0L) return@drawWithContent // read so each requested frame redraws
                        val result = layout ?: return@drawWithContent
                        val progress = ((clock.now() + FILL_LEAD_MS - startMs).toFloat() / sungMs).coerceIn(0f, 1f)
                        drawLyricFill(result, progress, textColor, unfilled, softEdgePx = 38.dp.toPx())
                    }
                },
        )
        if (onShare != null) {
            IconButton(
                onClick = { if (isActive) onShare() },
                enabled = isActive,
                modifier = Modifier
                    .size(32.dp)
                    .graphicsLayer { alpha = shareAlphaState.value },
            ) {
                Icon(
                    imageVector = Icons.Rounded.Share,
                    contentDescription = if (isActive) stringResource(Res.string.action_share) else null,
                    tint = textColor,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

/**
 * Paints the glyphs (SrcIn, so only text pixels change): [filled] up to [progress] of the
 * characters in reading order, a soft edge, then [unfilled]. Progress is mapped through character
 * positions rather than pixel width, so wide and narrow glyphs fill at the pace they are sung, and
 * right-to-left lines fill from the right.
 */
private fun DrawScope.drawLyricFill(
    layout: TextLayoutResult,
    progress: Float,
    filled: Color,
    unfilled: Color,
    softEdgePx: Float,
) {
    val length = layout.layoutInput.text.length
    if (length == 0) return
    val filledChars = progress * length
    for (line in 0 until layout.lineCount) {
        val start = layout.getLineStart(line)
        val end = layout.getLineEnd(line, visibleEnd = true)
        val left = layout.getLineLeft(line)
        val right = layout.getLineRight(line)
        val top = layout.getLineTop(line)
        val bottom = layout.getLineBottom(line)
        val width = right - left
        if (width <= 0f || end <= start) continue
        val rtl = layout.getParagraphDirection(start) == ResolvedTextDirection.Rtl
        val brush: Brush = when {
            filledChars <= start -> SolidColor(unfilled)
            filledChars >= end -> SolidColor(filled)
            else -> {
                val index = filledChars.toInt().coerceIn(start, end - 1)
                val frac = filledChars - index
                val x0 = layout.getHorizontalPosition(index, usePrimaryDirection = true)
                val x1 = layout.getHorizontalPosition(index + 1, usePrimaryDirection = true)
                val edgeX = (x0 + (x1 - x0) * frac).coerceIn(left, right)
                if (!rtl) {
                    val edgeEnd = (edgeX - left) / width
                    val edgeStart = ((edgeX - softEdgePx - left) / width).coerceAtLeast(0f)
                    Brush.horizontalGradient(
                        0f to filled, edgeStart to filled, edgeEnd to unfilled, 1f to unfilled,
                        startX = left, endX = right,
                    )
                } else {
                    val edgeStart = (edgeX - left) / width
                    val edgeEnd = ((edgeX + softEdgePx - left) / width).coerceAtMost(1f)
                    Brush.horizontalGradient(
                        0f to unfilled, edgeStart to unfilled, edgeEnd to filled, 1f to filled,
                        startX = left, endX = right,
                    )
                }
            }
        }
        drawRect(brush = brush, topLeft = Offset(left, top), size = Size(width, bottom - top), blendMode = BlendMode.SrcIn)
    }
}

/** Three dots that breathe and fill up during an instrumental break; collapses when inactive. */
@Composable
private fun InstrumentalItem(
    active: Boolean,
    startMs: Long,
    endMs: Long,
    clock: LyricsClock,
    color: Color,
    fullScreen: Boolean,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize(spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow))
            .padding(horizontal = SonoraSpacing.sm),
    ) {
        if (active) {
            val breath by rememberInfiniteTransition(label = "instrumental").animateFloat(
                initialValue = 0.88f,
                targetValue = 1.12f,
                animationSpec = infiniteRepeatable(tween(1_400, easing = FastOutSlowInEasing), RepeatMode.Reverse),
                label = "breath",
            )
            val dot = if (fullScreen) 14.dp else 10.dp
            Row(
                modifier = Modifier
                    .padding(vertical = SonoraSpacing.sm)
                    .graphicsLayer {
                        scaleX = breath
                        scaleY = breath
                        transformOrigin = TransformOrigin(0f, 0.5f)
                    },
                horizontalArrangement = Arrangement.spacedBy(dot * 0.8f),
            ) {
                repeat(3) { i ->
                    Box(
                        modifier = Modifier
                            .size(dot)
                            .drawBehind {
                                // The breathing transition already redraws every frame.
                                if (breath < 0f) return@drawBehind
                                val span = (endMs - startMs).coerceAtLeast(1L).toFloat()
                                val progress = ((clock.now() - startMs) / span).coerceIn(0f, 1f)
                                val fill = (progress * 3f - i).coerceIn(0f, 1f)
                                drawCircle(color.copy(alpha = 0.25f + 0.75f * fill))
                            },
                    )
                }
            }
        }
    }
}

/** Fades the top and bottom edges of the lyrics list into the background. */
/** Moves list item [target] so its centre sits at [anchorFraction] of the viewport height. */
private suspend fun LazyListState.glideToItem(target: Int, anchorFraction: Float, animate: Boolean) {
    if (layoutInfo.viewportSize.height == 0) {
        snapshotFlow { layoutInfo.viewportSize.height }.first { it > 0 }
    }
    if (layoutInfo.visibleItemsInfo.none { it.index == target }) {
        if (animate) {
            // Jump one item shy of the target so it stays inside small viewports while still gliding in.
            val firstVisible = layoutInfo.visibleItemsInfo.firstOrNull()?.index ?: target
            val approach = if (target > firstVisible) (target - 1).coerceAtLeast(0) else target + 1
            scrollToItem(approach)
            withFrameMillis { }
        }
        if (layoutInfo.visibleItemsInfo.none { it.index == target }) {
            scrollToItem(target)
            withFrameMillis { }
        }
    }
    fun remainingDelta(): Float? {
        val info = layoutInfo
        val item = info.visibleItemsInfo.firstOrNull { it.index == target } ?: return null
        val anchor = info.viewportSize.height * anchorFraction
        val itemCentre = (item.offset - info.viewportStartOffset) + item.size / 2f
        return itemCentre - anchor
    }
    val first = remainingDelta() ?: return
    if (abs(first) < 1f) return
    if (!animate) {
        scrollBy(first)
        return
    }
    // Re-measure remainingDelta every frame so collapsing items above never cause jerks.
    scroll {
        var startNanos = -1L
        var previous = 0f
        while (true) {
            val nanos = withFrameNanos { it }
            if (startNanos < 0L) startNanos = nanos
            val t = ((nanos - startNanos) / 1_000_000f / GLIDE_MS).coerceIn(0f, 1f)
            val eased = AppleEaseOut.transform(t)
            val remaining = remainingDelta() ?: break
            val step = if (eased >= 1f || previous >= 1f) {
                remaining
            } else {
                remaining * (eased - previous) / (1f - previous)
            }
            scrollBy(step)
            previous = eased
            if (t >= 1f) break
        }
    }
}

private val clockOrigin = TimeSource.Monotonic.markNow()

private fun uptimeMillis(): Long = clockOrigin.elapsedNow().inWholeMilliseconds
