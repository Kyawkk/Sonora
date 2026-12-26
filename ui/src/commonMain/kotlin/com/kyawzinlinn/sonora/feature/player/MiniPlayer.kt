package com.kyawzinlinn.sonora.feature.player

import com.kyawzinlinn.sonora.core.designsystem.resources.Res
import com.kyawzinlinn.sonora.core.designsystem.resources.action_like
import com.kyawzinlinn.sonora.core.designsystem.resources.action_unlike
import com.kyawzinlinn.sonora.core.designsystem.resources.player_next
import com.kyawzinlinn.sonora.core.designsystem.resources.player_pause
import com.kyawzinlinn.sonora.core.designsystem.resources.player_play
import com.kyawzinlinn.sonora.core.designsystem.resources.player_previous
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.BoundsTransform
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.unit.Dp
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.chrisbanes.haze.HazeState
import com.kyawzinlinn.sonora.ui.components.SonoraGlassStyle
import com.kyawzinlinn.sonora.ui.components.sonoraFrostedGlass
import com.kyawzinlinn.sonora.core.designsystem.component.ArtworkThumbnail
import com.kyawzinlinn.sonora.core.designsystem.component.PlayingEqualizerBars
import com.kyawzinlinn.sonora.core.designsystem.theme.SonoraMotion
import com.kyawzinlinn.sonora.core.designsystem.theme.SonoraShapes
import com.kyawzinlinn.sonora.core.designsystem.theme.SonoraSpacing
import com.kyawzinlinn.sonora.core.designsystem.theme.SonoraTheme
import com.kyawzinlinn.sonora.core.designsystem.theme.ThemeModeConfig
import com.kyawzinlinn.sonora.playback.model.PlaybackPosition
import com.kyawzinlinn.sonora.playback.model.PlaybackTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * Tracks vertical feed scroll to drive the floating [MiniPlayer]'s MotionLayout-style
 * expand/collapse morph on a critically-damped spring with scroll-direction hysteresis
 * so touch jitter never causes choppy re-layouts.
 */
@Stable
class MiniPlayerScrollState internal constructor(
    private val triggerThresholdPx: Float,
    private val scope: CoroutineScope,
) {
    private val progressAnim = Animatable(0f)
    val progress: Float get() = progressAnim.value

    private var targetCollapsed = false
    private var accumulatedDy = 0f
    private var animJob: Job? = null

    val nestedScrollConnection = object : NestedScrollConnection {
        override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
            val dy = available.y
            if (dy == 0f) return Offset.Zero
            // Reset accumulator when direction flips so reversal feels immediate.
            if ((dy < 0f && accumulatedDy > 0f) || (dy > 0f && accumulatedDy < 0f)) {
                accumulatedDy = 0f
            }
            accumulatedDy += dy
            if (!targetCollapsed && accumulatedDy <= -triggerThresholdPx) {
                accumulatedDy = 0f
                animateTo(collapsed = true)
            } else if (targetCollapsed && accumulatedDy >= triggerThresholdPx * 0.7f) {
                accumulatedDy = 0f
                animateTo(collapsed = false)
            }
            return Offset.Zero
        }
    }

    fun expand() {
        accumulatedDy = 0f
        animateTo(collapsed = false)
    }

    private fun animateTo(collapsed: Boolean) {
        if (targetCollapsed == collapsed && !progressAnim.isRunning) return
        targetCollapsed = collapsed
        val target = if (collapsed) 1f else 0f
        animJob?.cancel()
        animJob = scope.launch {
            progressAnim.animateTo(
                targetValue = target,
                animationSpec = spring(
                    dampingRatio = 0.88f,
                    stiffness = Spring.StiffnessMediumLow,
                ),
            )
        }
    }
}

@Composable
fun rememberMiniPlayerScrollState(): MiniPlayerScrollState {
    val scope = rememberCoroutineScope()
    val thresholdPx = with(LocalDensity.current) { 24.dp.toPx() }
    return remember(scope, thresholdPx) { MiniPlayerScrollState(thresholdPx, scope) }
}

/**
 * Shared animated host for [MiniPlayer] used by both the Android and Desktop/iOS shells.
 */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun ColumnScope.MiniPlayerOverlay(
    visible: Boolean,
    track: PlaybackTrack?,
    isPlaying: Boolean,
    isBuffering: Boolean,
    hasNext: Boolean,
    hasPrevious: Boolean,
    isLiked: Boolean,
    forceDark: Boolean,
    useRail: Boolean,
    showBottomBar: Boolean,
    navRailStartPadding: Dp,
    positionFlow: Flow<PlaybackPosition>,
    scrollState: MiniPlayerScrollState,
    hazeState: HazeState?,
    onClick: () -> Unit,
    onPlayPauseClick: () -> Unit,
    onNextClick: () -> Unit,
    onPreviousClick: () -> Unit,
    onToggleLike: () -> Unit,
    sharedTransitionScope: SharedTransitionScope? = null,
) {
    AnimatedVisibility(
        visible = visible && track != null,
        modifier = Modifier
            .align(Alignment.CenterHorizontally)
            .padding(start = navRailStartPadding)
            .let { if (useRail) it.widthIn(max = 560.dp) else it }
            .let { if (useRail || !showBottomBar) it.navigationBarsPadding() else it },
        enter = slideInVertically(tween(SonoraMotion.FAST_DURATION_MS)) { it } + fadeIn(),
        exit = slideOutVertically(tween(SonoraMotion.FAST_DURATION_MS)) { it } + fadeOut(),
    ) {
        track?.let { current ->
            MiniPlayer(
                track = current,
                isPlaying = isPlaying,
                isBuffering = isBuffering,
                hasNext = hasNext,
                positionFlow = positionFlow,
                onClick = onClick,
                onPlayPauseClick = onPlayPauseClick,
                onNextClick = onNextClick,
                modifier = if (useRail) Modifier.widthIn(max = 560.dp) else Modifier,
                isLiked = isLiked,
                hasPrevious = hasPrevious,
                forceDark = forceDark,
                onToggleLike = onToggleLike,
                onPreviousClick = onPreviousClick,
                collapseProgress = { scrollState.progress },
                hazeState = hazeState,
                sharedTransitionScope = sharedTransitionScope,
                animatedVisibilityScope = this@AnimatedVisibility,
            )
        }
    }
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun MiniPlayer(
    track: PlaybackTrack,
    isPlaying: Boolean,
    isBuffering: Boolean,
    hasNext: Boolean,
    positionFlow: Flow<PlaybackPosition>,
    onClick: () -> Unit,
    onPlayPauseClick: () -> Unit,
    onNextClick: () -> Unit,
    modifier: Modifier = Modifier,
    isLiked: Boolean = false,
    hasPrevious: Boolean = false,
    forceDark: Boolean = false,
    onToggleLike: (() -> Unit)? = null,
    onPreviousClick: (() -> Unit)? = null,
    collapseProgress: () -> Float = { 0f },
    hazeState: HazeState? = null,
    sharedTransitionScope: SharedTransitionScope? = null,
    animatedVisibilityScope: AnimatedVisibilityScope? = null,
) {
    val coroutineScope = rememberCoroutineScope()
    val dragOffsetX = remember { Animatable(0f) }
    val dragOffsetY = remember { Animatable(0f) }
    val density = LocalDensity.current
    val expandThresholdPx = with(density) { 44.dp.toPx() }
    val skipThresholdPx = with(density) { 64.dp.toPx() }
    val haptics = androidx.compose.ui.platform.LocalHapticFeedback.current
    val surfaceColor = MaterialTheme.colorScheme.surface
    val isLight = surfaceColor.luminance() > 0.5f
    val useDarkStyle = forceDark || !isLight
    val rawAccent = rememberArtworkAccentColor(
        imageUrl = track.artworkUrl,
        fallbackColor = MaterialTheme.colorScheme.secondary,
    )
    val accentColor = if (!useDarkStyle && rawAccent.luminance() > 0.52f) {
        lerp(rawAccent, Color.Black, 0.35f)
    } else if (useDarkStyle && rawAccent.luminance() < 0.35f) {
        lerp(rawAccent, Color.White, 0.35f)
    } else {
        rawAccent
    }
    val contentColor = if (useDarkStyle) Color.White else MaterialTheme.colorScheme.onSurface
    val secondaryContentColor = if (useDarkStyle) Color.White.copy(alpha = 0.72f) else MaterialTheme.colorScheme.onSurfaceVariant
    val glassTintColor = if (useDarkStyle) {
        lerp(Color(0xFF101116), rawAccent, 0.18f).copy(alpha = 0.42f)
    } else {
        lerp(surfaceColor, rawAccent, 0.14f).copy(alpha = 0.48f)
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .layout { measurable, constraints ->
                val p = collapseProgress().coerceIn(0f, 1f)
                val eased = p * p * (3f - 2f * p)
                val compactWidthPx = 248.dp.roundToPx().coerceAtMost(constraints.maxWidth)
                val targetMaxWidth = androidx.compose.ui.util.lerp(constraints.maxWidth, compactWidthPx, eased)
                val placeable = measurable.measure(
                    constraints.copy(
                        minWidth = targetMaxWidth.coerceAtMost(constraints.maxWidth),
                        maxWidth = targetMaxWidth,
                    ),
                )
                layout(placeable.width, placeable.height) {
                    placeable.placeRelative(0, 0)
                }
            }
            .padding(horizontal = SonoraSpacing.sm, vertical = SonoraSpacing.xxs)
            .graphicsLayer {
                translationX = dragOffsetX.value
                translationY = dragOffsetY.value
            }
            .clip(SonoraShapes.large)
            .sonoraFrostedGlass(
                hazeState = hazeState,
                style = SonoraGlassStyle.Floating,
                tintColor = glassTintColor,
            )
            .pointerInput(onClick, hasNext, hasPrevious, onNextClick, onPreviousClick) {
                var axis = 0 // 0 = undecided, 1 = horizontal, 2 = vertical
                detectDragGestures(
                    onDragStart = { axis = 0 },
                    onDragEnd = {
                        coroutineScope.launch {
                            when (axis) {
                                2 -> if (dragOffsetY.value <= -expandThresholdPx) {
                                    haptics.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
                                    dragOffsetY.snapTo(0f)
                                    onClick()
                                } else {
                                    dragOffsetY.animateTo(0f, spring(stiffness = Spring.StiffnessMediumLow))
                                }
                                1 -> {
                                    when {
                                        dragOffsetX.value <= -skipThresholdPx && hasNext -> {
                                            haptics.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
                                            onNextClick()
                                        }
                                        dragOffsetX.value >= skipThresholdPx && hasPrevious && onPreviousClick != null -> {
                                            haptics.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
                                            onPreviousClick()
                                        }
                                    }
                                    dragOffsetX.animateTo(0f, spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMediumLow))
                                }
                            }
                        }
                    },
                    onDragCancel = {
                        coroutineScope.launch {
                            dragOffsetX.animateTo(0f, spring(stiffness = Spring.StiffnessMediumLow))
                            dragOffsetY.animateTo(0f, spring(stiffness = Spring.StiffnessMediumLow))
                        }
                    },
                    onDrag = { _, dragAmount ->
                        if (axis == 0) {
                            axis = if (kotlin.math.abs(dragAmount.x) > kotlin.math.abs(dragAmount.y)) 1 else 2
                        }
                        coroutineScope.launch {
                            if (axis == 2) {
                                val next = (dragOffsetY.value + dragAmount.y).coerceIn(-expandThresholdPx * 1.4f, 0f)
                                dragOffsetY.snapTo(next)
                            } else {
                                val minX = if (hasNext) -skipThresholdPx * 1.3f else -24f
                                val maxX = if (hasPrevious && onPreviousClick != null) skipThresholdPx * 1.3f else 24f
                                val next = (dragOffsetX.value + dragAmount.x).coerceIn(minX, maxX)
                                dragOffsetX.snapTo(next)
                            }
                        }
                    },
                )
            },
        shape = SonoraShapes.large,
        color = Color.Transparent,
        border = BorderStroke(
            width = 0.75.dp,
            color = if (useDarkStyle) {
                lerp(Color.White, rawAccent, 0.4f).copy(alpha = if (isPlaying) 0.28f else 0.18f)
            } else if (isPlaying) {
                accentColor.copy(alpha = 0.34f)
            } else {
                rawAccent.copy(alpha = 0.18f)
            },
        ),
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .clip(SonoraShapes.large),
        ) {
            val showFullControls = maxWidth >= 420.dp
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .layout { measurable, constraints ->
                            val p = collapseProgress().coerceIn(0f, 1f)
                            val eased = p * p * (3f - 2f * p)
                            val targetHeight = androidx.compose.ui.util.lerp(62.dp.roundToPx(), 46.dp.roundToPx(), eased)
                            val placeable = measurable.measure(
                                constraints.copy(minHeight = targetHeight, maxHeight = targetHeight),
                            )
                            layout(placeable.width, targetHeight) {
                                placeable.placeRelative(0, 0)
                            }
                        }
                        .clickable(onClick = onClick)
                        .padding(start = SonoraSpacing.xs, end = SonoraSpacing.xxs),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                val morphBoundsTransform = remember {
                    BoundsTransform { _, _ ->
                        spring(
                            dampingRatio = 0.86f,
                            stiffness = Spring.StiffnessMediumLow,
                        )
                    }
                }
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .semantics(mergeDescendants = true) {},
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val artworkModifier = if (sharedTransitionScope != null && animatedVisibilityScope != null) {
                        with(sharedTransitionScope) {
                            Modifier.sharedElement(
                                sharedContentState = rememberSharedContentState(key = "artwork_${track.id}"),
                                animatedVisibilityScope = animatedVisibilityScope,
                                boundsTransform = morphBoundsTransform,
                            )
                        }
                    } else {
                        Modifier
                    }
                    ArtworkThumbnail(
                        imageUrl = track.artworkUrl,
                        contentDescription = null,
                        size = 44.dp,
                        shape = SonoraShapes.medium,
                        modifier = artworkModifier.graphicsLayer {
                            val p = collapseProgress().coerceIn(0f, 1f)
                            val eased = p * p * (3f - 2f * p)
                            val s = androidx.compose.ui.util.lerp(1f, 0.74f, eased)
                            scaleX = s
                            scaleY = s
                        },
                    )
                    Spacer(modifier = Modifier.width(SonoraSpacing.sm))
                    Layout(
                        modifier = Modifier.weight(1f),
                        content = {
                            val titleModifier = if (sharedTransitionScope != null && animatedVisibilityScope != null) {
                                with(sharedTransitionScope) {
                                    Modifier.sharedBounds(
                                        sharedContentState = rememberSharedContentState(key = "title_${track.id}"),
                                        animatedVisibilityScope = animatedVisibilityScope,
                                        boundsTransform = morphBoundsTransform,
                                    )
                                }
                            } else {
                                Modifier
                            }
                            Text(
                                text = track.title,
                                style = MaterialTheme.typography.titleSmall,
                                color = contentColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = titleModifier,
                            )
                            val subtitle = remember(track.artist, track.album, track.title) {
                                if (!track.album.isNullOrBlank() && track.album != track.title) {
                                    "${track.artist} • ${track.album}"
                                } else {
                                    track.artist
                                }
                            }
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = secondaryContentColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.graphicsLayer {
                                    val p = collapseProgress().coerceIn(0f, 1f)
                                    val eased = p * p * (3f - 2f * p)
                                    alpha = (1f - eased * 2.1f).coerceIn(0f, 1f)
                                },
                            )
                        },
                    ) { measurables, constraints ->
                        val p = collapseProgress().coerceIn(0f, 1f)
                        val eased = p * p * (3f - 2f * p)
                        val titlePlaceable = measurables[0].measure(constraints)
                        val artistPlaceable = measurables[1].measure(constraints)
                        val gapPx = 1.dp.roundToPx()
                        val expandedHeight = titlePlaceable.height + gapPx + artistPlaceable.height
                        val layoutHeight = androidx.compose.ui.util.lerp(
                            expandedHeight,
                            titlePlaceable.height,
                            eased,
                        ).coerceAtLeast(titlePlaceable.height)
                        val titleY = androidx.compose.ui.util.lerp(
                            0,
                            (layoutHeight - titlePlaceable.height) / 2,
                            eased,
                        )
                        layout(constraints.maxWidth, layoutHeight) {
                            titlePlaceable.placeRelative(0, titleY)
                            artistPlaceable.placeRelative(0, titlePlaceable.height + gapPx)
                        }
                    }
                }

                if (showFullControls) {
                    MiniPlayerCollapsibleSlot(
                        collapseProgress = collapseProgress,
                        fadeRate = 1.7f,
                    ) {
                        MiniPlayerDurationBadge(
                            isLiveStream = track.isLiveStream,
                            fallbackDurationMs = track.durationMs,
                            positionFlow = positionFlow,
                            accentColor = accentColor,
                            textColor = secondaryContentColor,
                            modifier = Modifier.padding(end = SonoraSpacing.xs),
                        )
                    }
                }

                if (isPlaying && !isBuffering) {
                    MiniPlayerCollapsibleSlot(
                        collapseProgress = collapseProgress,
                        fadeRate = 1.5f,
                    ) {
                        PlayingEqualizerBars(
                            color = accentColor,
                            modifier = Modifier.padding(end = SonoraSpacing.xxs),
                        )
                    }
                }

                if (onToggleLike != null) {
                    MiniPlayerCollapsibleSlot(
                        collapseProgress = collapseProgress,
                        fadeRate = 1.5f,
                    ) {
                        IconButton(
                            onClick = onToggleLike,
                            modifier = Modifier.size(36.dp),
                        ) {
                            Icon(
                                imageVector = if (isLiked) {
                                    com.kyawzinlinn.sonora.core.designsystem.icon.SonoraIcons.HeartFilled
                                } else {
                                    com.kyawzinlinn.sonora.core.designsystem.icon.SonoraIcons.HeartOutlined
                                },
                                contentDescription = stringResource(
                                    if (isLiked) Res.string.action_unlike else Res.string.action_like,
                                ),
                                tint = if (isLiked) accentColor else secondaryContentColor,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }

                if (showFullControls && onPreviousClick != null) {
                    MiniPlayerCollapsibleSlot(
                        collapseProgress = collapseProgress,
                        fadeRate = 1.4f,
                    ) {
                        IconButton(
                            onClick = onPreviousClick,
                            enabled = hasPrevious,
                            modifier = Modifier.size(38.dp),
                        ) {
                            Icon(
                                imageVector = com.kyawzinlinn.sonora.core.designsystem.icon.SonoraIcons.SkipPrevious,
                                contentDescription = stringResource(Res.string.player_previous),
                                tint = if (hasPrevious) {
                                    contentColor
                                } else {
                                    contentColor.copy(alpha = 0.32f)
                                },
                            )
                        }
                    }
                }

                IconButton(onClick = onPlayPauseClick) {
                    if (isBuffering) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                            color = accentColor,
                        )
                    } else {
                        com.kyawzinlinn.sonora.core.designsystem.component.PlayPauseMorphIcon(
                            isPlaying = isPlaying,
                            contentDescription = stringResource(
                                if (isPlaying) Res.string.player_pause else Res.string.player_play,
                            ),
                            tint = contentColor,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                }

                MiniPlayerCollapsibleSlot(
                    collapseProgress = collapseProgress,
                    fadeRate = 1.4f,
                ) {
                    IconButton(
                        onClick = onNextClick,
                        enabled = hasNext,
                    ) {
                        Icon(
                            imageVector = com.kyawzinlinn.sonora.core.designsystem.icon.SonoraIcons.SkipNext,
                            contentDescription = stringResource(Res.string.player_next),
                            tint = if (hasNext) {
                                contentColor
                            } else {
                                contentColor.copy(alpha = 0.32f)
                            },
                        )
                    }
                }
            }
            MiniPlayerProgressBar(
                positionFlow = positionFlow,
                accentColor = accentColor,
                trackColor = contentColor.copy(alpha = 0.14f),
            )
            }
        }
    }
}

@Composable
private fun MiniPlayerCollapsibleSlot(
    collapseProgress: () -> Float,
    fadeRate: Float,
    content: @Composable () -> Unit,
) {
    Box(
        modifier = Modifier
            .layout { measurable, constraints ->
                val p = collapseProgress().coerceIn(0f, 1f)
                val eased = p * p * (3f - 2f * p)
                val keep = (1f - eased * fadeRate).coerceIn(0f, 1f)
                val placeable = measurable.measure(constraints)
                val w = (placeable.width * keep).roundToInt()
                layout(w, placeable.height) {
                    if (w > 0) placeable.placeRelative(0, 0)
                }
            }
            .graphicsLayer {
                val p = collapseProgress().coerceIn(0f, 1f)
                val eased = p * p * (3f - 2f * p)
                val keep = (1f - eased * fadeRate).coerceIn(0f, 1f)
                alpha = keep
                scaleX = 0.85f + 0.15f * keep
                scaleY = 0.85f + 0.15f * keep
            },
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}

@Composable
private fun MiniPlayerDurationBadge(
    isLiveStream: Boolean,
    fallbackDurationMs: Long,
    positionFlow: Flow<PlaybackPosition>,
    accentColor: Color,
    textColor: Color,
    modifier: Modifier = Modifier,
) {
    if (isLiveStream) {
        Surface(
            modifier = modifier,
            shape = SonoraShapes.small,
            color = accentColor.copy(alpha = 0.16f),
        ) {
            Text(
                text = "LIVE",
                style = MaterialTheme.typography.labelSmall,
                color = accentColor,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            )
        }
        return
    }
    val position by positionFlow.collectAsStateWithLifecycle(initialValue = PlaybackPosition())
    val totalMs = position.durationMs.takeIf { it > 0L } ?: fallbackDurationMs
    if (totalMs <= 0L) return
    val currentMs = position.positionMs.coerceIn(0L, totalMs)
    Text(
        text = "${formatDurationMs(currentMs)} / ${formatDurationMs(totalMs)}",
        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
        color = textColor,
        maxLines = 1,
        modifier = modifier,
    )
}

@Composable
private fun MiniPlayerProgressBar(
    positionFlow: Flow<PlaybackPosition>,
    accentColor: Color,
    trackColor: Color,
) {
    val position by positionFlow.collectAsStateWithLifecycle(initialValue = PlaybackPosition())
    val progress = if (position.durationMs > 0L) {
        (position.positionMs.toFloat() / position.durationMs.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(2.dp)
            .background(trackColor),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight()
                .graphicsLayer {
                    scaleX = progress
                    transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0f, 0.5f)
                }
                .background(accentColor),
        )
    }
}
