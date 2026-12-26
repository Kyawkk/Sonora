package com.kyawzinlinn.sonora.core.designsystem.component

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

private const val FADE_ANIM_MS = 180

/**
 * Unified iOS-style vertical alpha edge fade that dissolves list items smoothly into any
 * background (solid, gradient, or blurred artwork) without drawing a mismatched color band.
 */
@Composable
fun Modifier.verticalFadingEdge(
    listState: LazyListState,
    topEdgeLength: Dp = 36.dp,
    bottomEdgeLength: Dp = 36.dp,
): Modifier {
    val topAlpha = animateFloatAsState(
        targetValue = if (listState.canScrollBackward) 1f else 0f,
        animationSpec = tween(durationMillis = FADE_ANIM_MS),
        label = "verticalTopEdgeFade",
    )
    val bottomAlpha = animateFloatAsState(
        targetValue = if (listState.canScrollForward) 1f else 0f,
        animationSpec = tween(durationMillis = FADE_ANIM_MS),
        label = "verticalBottomEdgeFade",
    )
    return verticalFadingEdge(
        topEdgeLength = topEdgeLength,
        bottomEdgeLength = bottomEdgeLength,
        topFadeStrength = { topAlpha.value },
        bottomFadeStrength = { bottomAlpha.value },
    )
}

/**
 * Overload for [ScrollState]-backed vertical containers.
 */
@Composable
fun Modifier.verticalFadingEdge(
    scrollState: ScrollState,
    topEdgeLength: Dp = 36.dp,
    bottomEdgeLength: Dp = 36.dp,
): Modifier {
    val topAlpha = animateFloatAsState(
        targetValue = if (scrollState.canScrollBackward) 1f else 0f,
        animationSpec = tween(durationMillis = FADE_ANIM_MS),
        label = "verticalScrollTopEdgeFade",
    )
    val bottomAlpha = animateFloatAsState(
        targetValue = if (scrollState.canScrollForward) 1f else 0f,
        animationSpec = tween(durationMillis = FADE_ANIM_MS),
        label = "verticalScrollBottomEdgeFade",
    )
    return verticalFadingEdge(
        topEdgeLength = topEdgeLength,
        bottomEdgeLength = bottomEdgeLength,
        topFadeStrength = { topAlpha.value },
        bottomFadeStrength = { bottomAlpha.value },
    )
}

/**
 * Fixed-Dp vertical edge fade (useful for custom scroll containers or static masks).
 * Reads fade strengths in the draw phase so animations never recompose the list.
 */
fun Modifier.verticalFadingEdge(
    topEdgeLength: Dp = 36.dp,
    bottomEdgeLength: Dp = 36.dp,
    topFadeStrength: () -> Float = { 1f },
    bottomFadeStrength: () -> Float = { 1f },
): Modifier = this
    .graphicsLayer {
        val topS = topFadeStrength().coerceIn(0f, 1f)
        val bottomS = bottomFadeStrength().coerceIn(0f, 1f)
        compositingStrategy = if (topS > 0.001f || bottomS > 0.001f) {
            CompositingStrategy.Offscreen
        } else {
            CompositingStrategy.Auto
        }
    }
    .drawWithContent {
        drawContent()
        val height = size.height
        if (height <= 0f) return@drawWithContent
        val topS = topFadeStrength().coerceIn(0f, 1f)
        val bottomS = bottomFadeStrength().coerceIn(0f, 1f)
        if (topS <= 0.001f && bottomS <= 0.001f) return@drawWithContent
        val topStop = (topEdgeLength.toPx() / height).coerceIn(0f, 0.45f)
        val bottomStop = (1f - (bottomEdgeLength.toPx() / height)).coerceIn(0.55f, 1f)
        val topMid = topStop * 0.45f
        val bottomMid = 1f - ((1f - bottomStop) * 0.45f)
        val topColor = Color.Black.copy(alpha = 1f - topS)
        val topMidColor = Color.Black.copy(alpha = 1f - topS * 0.45f)
        val bottomMidColor = Color.Black.copy(alpha = 1f - bottomS * 0.45f)
        val bottomColor = Color.Black.copy(alpha = 1f - bottomS)
        drawRect(
            brush = Brush.verticalGradient(
                0f to topColor,
                topMid to topMidColor,
                topStop to Color.Black,
                bottomStop to Color.Black,
                bottomMid to bottomMidColor,
                1f to bottomColor,
            ),
            blendMode = BlendMode.DstIn,
        )
    }

/**
 * Proportional vertical edge fade (e.g. lyrics viewports).
 */
fun Modifier.verticalFadingEdge(
    topFraction: Float,
    bottomFraction: Float,
): Modifier = this
    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
    .drawWithContent {
        drawContent()
        val topStop = topFraction.coerceIn(0f, 0.45f)
        val bottomStop = (1f - bottomFraction).coerceIn(0.55f, 1f)
        drawRect(
            brush = Brush.verticalGradient(
                0f to Color.Transparent,
                topStop to Color.Black,
                bottomStop to Color.Black,
                1f to Color.Transparent,
            ),
            blendMode = BlendMode.DstIn,
        )
    }

/**
 * Unified horizontal edge fade for carousels and horizontal lists.
 */
@Composable
fun Modifier.horizontalFadingEdge(
    listState: LazyListState,
    startEdgeLength: Dp = 24.dp,
    endEdgeLength: Dp = 24.dp,
): Modifier = horizontalFadingEdge(
    canScrollBackward = listState.canScrollBackward,
    canScrollForward = listState.canScrollForward,
    startEdgeLength = startEdgeLength,
    endEdgeLength = endEdgeLength,
)

/**
 * Unified horizontal edge fade for horizontal grids.
 */
@Composable
fun Modifier.horizontalFadingEdge(
    gridState: LazyGridState,
    startEdgeLength: Dp = 24.dp,
    endEdgeLength: Dp = 24.dp,
): Modifier = horizontalFadingEdge(
    canScrollBackward = gridState.canScrollBackward,
    canScrollForward = gridState.canScrollForward,
    startEdgeLength = startEdgeLength,
    endEdgeLength = endEdgeLength,
)

@Composable
private fun Modifier.horizontalFadingEdge(
    canScrollBackward: Boolean,
    canScrollForward: Boolean,
    startEdgeLength: Dp,
    endEdgeLength: Dp,
): Modifier {
    val startAlpha by animateFloatAsState(
        targetValue = if (canScrollBackward) 1f else 0f,
        animationSpec = tween(durationMillis = FADE_ANIM_MS),
        label = "horizontalStartEdgeFade",
    )
    val endAlpha by animateFloatAsState(
        targetValue = if (canScrollForward) 1f else 0f,
        animationSpec = tween(durationMillis = FADE_ANIM_MS),
        label = "horizontalEndEdgeFade",
    )
    val needsFade = startAlpha > 0f || endAlpha > 0f
    return this
        .graphicsLayer {
            compositingStrategy = if (needsFade) CompositingStrategy.Offscreen else CompositingStrategy.Auto
        }
        .drawWithContent {
            drawContent()
            if (!needsFade) return@drawWithContent
            val width = size.width
            if (width <= 0f) return@drawWithContent
            val startStop = (startEdgeLength.toPx() / width).coerceIn(0f, 0.45f)
            val endStop = (1f - (endEdgeLength.toPx() / width)).coerceIn(0.55f, 1f)
            val startColor = Color.Black.copy(alpha = 1f - startAlpha)
            val endColor = Color.Black.copy(alpha = 1f - endAlpha)
            drawRect(
                brush = Brush.horizontalGradient(
                    0f to startColor,
                    startStop to Color.Black,
                    endStop to Color.Black,
                    1f to endColor,
                ),
                blendMode = BlendMode.DstIn,
            )
        }
}
