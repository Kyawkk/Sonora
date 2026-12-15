package com.kyawzinlinn.sonora.feature.player

import kotlin.concurrent.Volatile
import com.kyawzinlinn.sonora.ui.components.platformSupportsLineBlur
import kotlin.time.TimeSource
import com.kyawzinlinn.sonora.core.designsystem.resources.Res
import com.kyawzinlinn.sonora.core.designsystem.resources.action_retry
import com.kyawzinlinn.sonora.core.designsystem.resources.action_share
import com.kyawzinlinn.sonora.core.designsystem.resources.lyrics_full_screen
import com.kyawzinlinn.sonora.core.designsystem.resources.lyrics_not_synced
import com.kyawzinlinn.sonora.core.designsystem.resources.lyrics_search_web
import com.kyawzinlinn.sonora.core.designsystem.resources.lyrics_share_card
import com.kyawzinlinn.sonora.core.designsystem.resources.lyrics_sync
import com.kyawzinlinn.sonora.core.designsystem.resources.lyrics_title
import com.kyawzinlinn.sonora.core.designsystem.resources.lyrics_unavailable
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.text.style.ResolvedTextDirection
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.togetherWith
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameMillis
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextLayoutResult
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.kyawzinlinn.sonora.core.designsystem.component.EmptyState
import com.kyawzinlinn.sonora.core.designsystem.component.ErrorState
import com.kyawzinlinn.sonora.core.designsystem.theme.SonoraShapes
import com.kyawzinlinn.sonora.core.designsystem.theme.SonoraSpacing
import com.kyawzinlinn.sonora.core.designsystem.theme.SonoraTheme
import com.kyawzinlinn.sonora.data.lyrics.LrcParser
import com.kyawzinlinn.sonora.data.lyrics.LyricsLine
import com.kyawzinlinn.sonora.data.lyrics.TrackLyrics
import com.kyawzinlinn.sonora.playback.model.PlaybackPosition
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlin.math.abs
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.rounded.OpenInFull

@Composable
fun LyricsPane(
    uiState: LyricsUiState,
    positionFlow: Flow<PlaybackPosition>,
    onSeekTo: (Long) -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    onShareLyric: ((List<String>, Int) -> Unit)? = null,
    /** Large, centred lyrics for the full-screen mode. */
    fullScreen: Boolean = false,
    /** Shows an expand button that opens full-screen lyrics. */
    onExpand: (() -> Unit)? = null,
    /** Highlight colour for the current line (the artwork accent); defaults to the theme primary. */
    accentColor: Color = Color.Unspecified,
    /** Web search text ("title artist lyrics") offered when no lyrics were found. */
    searchQuery: String? = null,
) {
    val uriHandler = androidx.compose.ui.platform.LocalUriHandler.current
    // Loading, empty and content cross-fade into each other instead of switching abruptly. The key is
    // the kind of state, so a state of the same kind never replays the transition.
    AnimatedContent(
        targetState = uiState,
        modifier = modifier,
        contentKey = { it::class },
        transitionSpec = {
            fadeIn(tween(380, delayMillis = 120)) togetherWith fadeOut(tween(160))
        },
        label = "lyricsState",
    ) { state ->
    when (state) {
        LyricsUiState.Loading -> LyricsSkeleton(modifier = Modifier.fillMaxSize())
        LyricsUiState.Empty -> EmptyState(
            title = stringResource(Res.string.lyrics_title),
            subtitle = stringResource(Res.string.lyrics_unavailable),
            icon = Icons.Rounded.Lyrics,
            actionLabel = searchQuery?.let { stringResource(Res.string.lyrics_search_web) },
            onAction = searchQuery?.let { q ->
                {
                    runCatching {
                        uriHandler.openUri("https://www.google.com/search?q=" + encodeUrlComponent(q))
                    }
                }
            },
            modifier = Modifier.fillMaxSize(),
        )
        is LyricsUiState.Error -> ErrorState(
            title = stringResource(Res.string.lyrics_title),
            message = state.message,
            retryLabel = stringResource(Res.string.action_retry),
            onRetry = onRetry,
            modifier = Modifier.fillMaxSize(),
        )
        is LyricsUiState.Content -> Box(modifier = Modifier.fillMaxSize()) {
            if (state.lyrics.isSynced) {
                SyncedLyricsView(
                    lines = state.lyrics.syncedLines,
                    source = state.lyrics.source,
                    positionFlow = positionFlow,
                    onSeekTo = onSeekTo,
                    onShareLyric = onShareLyric,
                    fullScreen = fullScreen,
                    accentColor = accentColor,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                PlainLyricsView(
                    text = state.lyrics.plainText,
                    source = state.lyrics.source,
                    onShareLyric = onShareLyric,
                    fullScreen = fullScreen,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            if (onExpand != null) {
                IconButton(
                    onClick = onExpand,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(SonoraSpacing.sm)
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.85f)),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.OpenInFull,
                        contentDescription = stringResource(Res.string.lyrics_full_screen),
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
    }
    }
}

/**
 * Placeholder lines shown while lyrics load: soft bars that breathe together. One animated value
 * drives every bar, read inside graphicsLayer, so the animation only redraws, never recomposes.
 */
@Composable
private fun LyricsSkeleton(modifier: Modifier = Modifier) {
    val pulse by rememberInfiniteTransition(label = "lyricsSkeleton").animateFloat(
        initialValue = 0.55f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(900, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "lyricsSkeletonPulse",
    )
    val widths = listOf(0.62f, 0.86f, 0.74f, 0.92f, 0.58f, 0.8f, 0.66f)
    val barColor = MaterialTheme.colorScheme.onSurface
    Column(
        modifier = modifier.padding(horizontal = SonoraSpacing.lg),
        verticalArrangement = Arrangement.spacedBy(20.dp, Alignment.CenterVertically),
    ) {
        widths.forEachIndexed { index, width ->
            // Brightest in the middle, like the line that would be active.
            val depth = 1f - abs(index - widths.size / 2) * 0.22f
            Box(
                modifier = Modifier
                    .fillMaxWidth(width)
                    .height(22.dp)
                    .graphicsLayer { alpha = pulse * depth.coerceAtLeast(0.25f) }
                    .clip(RoundedCornerShape(12.dp))
                    .background(barColor.copy(alpha = 0.16f)),
            )
        }
    }
}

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
private const val GLIDE_MS = 650

/** 0..1 entrance of a line [rank] steps from the current one, given the list-wide [reveal] 0..1. */
private fun revealProgress(reveal: Float, rank: Int): Float {
    if (reveal >= 1f) return 1f
    val t = (reveal * 1.9f - rank.coerceAtMost(8) * 0.1f).coerceIn(0f, 1f)
    return t * t * (3f - 2f * t)
}
private val GlideEasing = CubicBezierEasing(0.2f, 0f, 0f, 1f)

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

    fun update(positionMs: Long) {
        val nowWall = uptimeMillis()
        val delta = positionMs - anchorPos
        val wall = nowWall - anchorAt
        advancing = delta in 1L..2_500L
        if (advancing && wall in 60L..1_500L) {
            val sample = (delta.toFloat() / wall).coerceIn(0.4f, 2.6f)
            rate = rate * 0.6f + sample * 0.4f
        }
        anchorPos = positionMs
        anchorAt = nowWall
        if (!advancing) lastNow = positionMs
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
    @Suppress("UNUSED_PARAMETER") accentColor: Color = Color.Unspecified,
) {
    val clock = remember { LyricsClock() }
    LaunchedEffect(positionFlow) { positionFlow.collect { clock.update(it.positionMs) } }

    // Active line: woken exactly at the next line's timestamp (or every 250 ms to catch seeks),
    // instead of re-checking every frame.
    var activeIndex by remember(lines) { mutableIntStateOf(-1) }
    LaunchedEffect(lines) {
        while (isActive) {
            val now = clock.now()
            val index = LrcParser.activeLineIndex(lines, now)
            if (index != activeIndex) activeIndex = index
            val next = lines.getOrNull(index + 1)?.timestampMs
            delay(if (next != null && clock.advancing) (next - now).coerceIn(16L, 250L) else 250L)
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

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val topPadding = maxHeight * anchorFraction
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .lyricsEdgeFade(),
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
                    val distance = if (activeIndex >= 0) abs(index - activeIndex) else index + 1
                    LyricLineItem(
                        text = line.text,
                        isActive = index == activeIndex,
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
                            onSeekTo(line.timestampMs)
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

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun LyricLineItem(
    text: String,
    isActive: Boolean,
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
    // Depth by distance from the current line. All read inside graphicsLayer: animating them only
    // redraws the layer, never recomposes.
    val alpha by animateFloatAsState(
        targetValue = when {
            isActive -> 1f
            distance == 1 -> 0.42f
            distance == 2 -> 0.3f
            else -> 0.2f
        },
        animationSpec = tween(450),
        label = "lyricAlpha",
    )
    val scale by animateFloatAsState(
        targetValue = if (isActive) 1f else 0.955f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessLow),
        label = "lyricScale",
    )
    val blurDp by animateFloatAsState(
        targetValue = when {
            !blur || isActive -> 0f
            distance == 1 -> 1.5f
            distance == 2 -> 2.5f
            else -> 3.5f
        },
        animationSpec = tween(450),
        label = "lyricBlur",
    )

    // The active line asks for frames only while it is filling and the song is playing.
    var frameTick by remember { mutableLongStateOf(0L) }
    if (isActive) {
        LaunchedEffect(startMs, sungMs) {
            while (true) {
                val finished = clock.now() + FILL_LEAD_MS >= startMs + sungMs
                when {
                    // Keep ticking (slowly) so a seek back into this line, or a pause, still redraws.
                    finished -> { frameTick++; delay(120) }
                    clock.advancing -> withFrameMillis { frameTick = it }
                    else -> { frameTick++; delay(100) }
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
    val unfilled = textColor.copy(alpha = 0.55f)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = if (fullScreen) SonoraSpacing.xs else SonoraSpacing.xxs)
            .clip(SonoraShapes.medium)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .graphicsLayer {
                val entrance = revealProgress(reveal(), distance)
                scaleX = scale
                scaleY = scale
                this.alpha = alpha * entrance
                translationY = (1f - entrance) * 22.dp.toPx()
                transformOrigin = TransformOrigin(0f, 0.5f)
                renderEffect = if (blurDp > 0.05f && platformSupportsLineBlur()) {
                    val radius = blurDp.dp.toPx()
                    BlurEffect(radius, radius, TileMode.Decal)
                } else {
                    null
                }
            }
            // Inner padding gives the blur room inside the layer so its edges don't clip.
            .padding(vertical = SonoraSpacing.xs, horizontal = SonoraSpacing.xs),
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
                        drawLyricFill(result, progress, textColor, unfilled, softEdgePx = 22.dp.toPx())
                    }
                },
        )
        AnimatedVisibility(visible = isActive && onShare != null, enter = fadeIn(), exit = fadeOut()) {
            IconButton(onClick = { onShare?.invoke() }, modifier = Modifier.size(32.dp)) {
                Icon(
                    imageVector = Icons.Rounded.Share,
                    contentDescription = stringResource(Res.string.action_share),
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
private fun Modifier.lyricsEdgeFade(): Modifier = this
    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
    .drawWithContent {
        drawContent()
        drawRect(
            brush = Brush.verticalGradient(
                0f to Color.Transparent,
                0.12f to Color.Black,
                0.86f to Color.Black,
                1f to Color.Transparent,
            ),
            blendMode = BlendMode.DstIn,
        )
    }

/** Moves list item [target] so its centre sits at [anchorFraction] of the viewport height. */
private suspend fun LazyListState.glideToItem(target: Int, anchorFraction: Float, animate: Boolean) {
    if (layoutInfo.viewportSize.height == 0) {
        snapshotFlow { layoutInfo.viewportSize.height }.first { it > 0 }
    }
    if (layoutInfo.visibleItemsInfo.none { it.index == target }) {
        scrollToItem(target)
        withFrameMillis { }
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
    // Re-measure the distance every frame: rows above (like the collapsing instrumental dots) change
    // height while we glide, and a fixed distance would overshoot or jerk at the end.
    scroll {
        var startNanos = -1L
        var previous = 0f
        while (true) {
            val nanos = withFrameNanos { it }
            if (startNanos < 0) startNanos = nanos
            val t = ((nanos - startNanos) / 1_000_000f / GLIDE_MS).coerceIn(0f, 1f)
            val eased = GlideEasing.transform(t)
            val remaining = remainingDelta() ?: break
            val step = if (eased >= 1f || previous >= 1f) remaining else remaining * (eased - previous) / (1f - previous)
            scrollBy(step)
            previous = eased
            if (t >= 1f) break
        }
    }
}

@Composable
fun PlainLyricsView(
    text: String,
    source: String,
    modifier: Modifier = Modifier,
    onShareLyric: ((List<String>, Int) -> Unit)? = null,
    fullScreen: Boolean = false,
) {
    val plainLines = androidx.compose.runtime.remember(text) {
        text.lines().map { it.trim() }.filter { it.isNotEmpty() }
    }
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(SonoraSpacing.md),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Plain lyrics are the fallback when no timed version exists.
            Text(
                text = stringResource(Res.string.lyrics_not_synced),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
                    .padding(horizontal = SonoraSpacing.sm, vertical = SonoraSpacing.xxs),
            )
            Spacer(modifier = Modifier.weight(1f))
            if (onShareLyric != null && plainLines.isNotEmpty()) {
                IconButton(onClick = { onShareLyric(plainLines, 0) }) {
                    Icon(
                        imageVector = Icons.Rounded.Share,
                        contentDescription = stringResource(Res.string.lyrics_share_card),
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(SonoraSpacing.sm))
        Text(
            text = text,
            style = if (fullScreen) {
                MaterialTheme.typography.headlineSmall.copy(lineHeight = 40.sp, fontWeight = FontWeight.SemiBold)
            } else {
                MaterialTheme.typography.titleMedium.copy(lineHeight = 30.sp)
            },
            color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(modifier = Modifier.height(SonoraSpacing.md))
        Text(
            text = source,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

private val clockOrigin = TimeSource.Monotonic.markNow()

private fun uptimeMillis(): Long = clockOrigin.elapsedNow().inWholeMilliseconds

private fun encodeUrlComponent(text: String): String = buildString {
    for (byte in text.encodeToByteArray()) {
        val b = byte.toInt() and 0xFF
        val c = b.toChar()
        if (c in 'a'..'z' || c in 'A'..'Z' || c in '0'..'9' || c == '-' || c == '_' || c == '.' || c == '~') {
            append(c)
        } else {
            append('%')
            append("0123456789ABCDEF"[b shr 4])
            append("0123456789ABCDEF"[b and 15])
        }
    }
}
