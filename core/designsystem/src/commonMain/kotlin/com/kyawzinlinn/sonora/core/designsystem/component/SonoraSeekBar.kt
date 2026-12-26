package com.kyawzinlinn.sonora.core.designsystem.component

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.unit.dp
import com.kyawzinlinn.sonora.core.designsystem.theme.SonoraMotion

@Composable
fun SonoraSeekBar(
    value: Float,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: () -> Unit,
    modifier: Modifier = Modifier,
    bufferedFraction: Float = 0f,
    enabled: Boolean = true,
    accentColor: Color? = null,
    pillStyle: Boolean = false,
) {
    var isDragging by remember { mutableStateOf(false) }
    val haptics = LocalHapticFeedback.current
    val latestOnValueChange by rememberUpdatedState(onValueChange)
    val latestOnFinished by rememberUpdatedState(onValueChangeFinished)

    val trackHeight by animateDpAsState(
        targetValue = when {
            pillStyle && isDragging -> 11.dp
            pillStyle -> 7.dp
            isDragging -> 7.dp
            else -> 4.dp
        },
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium),
        label = "seekTrackHeight",
    )
    val thumbRadius by animateDpAsState(
        targetValue = if (isDragging) 7.5.dp else 5.dp,
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium),
        label = "seekThumbRadius",
    )
    val glowAlpha by animateFloatAsState(
        targetValue = if (isDragging) 0.28f else 0f,
        animationSpec = tween(SonoraMotion.FAST_DURATION_MS),
        label = "seekGlowAlpha",
    )

    val activeColor = if (enabled) {
        accentColor ?: MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f)
    }
    val onSurface = MaterialTheme.colorScheme.onSurface
    val trackColor = if (pillStyle) {
        onSurface.copy(alpha = 0.14f)
    } else {
        MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.78f)
    }
    val borderColor = onSurface.copy(alpha = 0.10f)
    val bufferedColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.32f)

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(28.dp)
            .semantics {
                progressBarRangeInfo = ProgressBarRangeInfo(value.coerceIn(0f, 1f), 0f..1f)
                if (enabled) {
                    setProgress { targetValue ->
                        val clamped = targetValue.coerceIn(0f, 1f)
                        latestOnValueChange(clamped)
                        latestOnFinished()
                        true
                    }
                }
            }
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                detectTapGestures { offset ->
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    val fraction = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                    latestOnValueChange(fraction)
                    latestOnFinished()
                }
            }
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                detectHorizontalDragGestures(
                    onDragStart = { offset ->
                        isDragging = true
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        val fraction = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                        latestOnValueChange(fraction)
                    },
                    onDragEnd = {
                        isDragging = false
                        latestOnFinished()
                    },
                    onDragCancel = {
                        isDragging = false
                        latestOnFinished()
                    },
                    onHorizontalDrag = { change, _ ->
                        change.consume()
                        val fraction = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                        latestOnValueChange(fraction)
                    },
                )
            },
    ) {
        val centerY = size.height / 2f
        val trackPx = trackHeight.toPx()
        val width = size.width
        val clampedValue = value.coerceIn(0f, 1f)

        if (pillStyle) {
            val topY = centerY - trackPx / 2f
            val corner = CornerRadius(trackPx / 2f, trackPx / 2f)
            drawRoundRect(
                color = trackColor,
                topLeft = Offset(0f, topY),
                size = Size(width, trackPx),
                cornerRadius = corner,
            )
            drawRoundRect(
                color = borderColor,
                topLeft = Offset(0f, topY),
                size = Size(width, trackPx),
                cornerRadius = corner,
                style = Stroke(width = 0.75.dp.toPx()),
            )
            val fillWidth = (width * clampedValue).coerceAtLeast(if (clampedValue > 0.005f) trackPx else 0f).coerceAtMost(width)
            if (fillWidth > 0f) {
                if (glowAlpha > 0f) {
                    drawRoundRect(
                        color = activeColor.copy(alpha = glowAlpha),
                        topLeft = Offset(0f, topY - 2.dp.toPx()),
                        size = Size(fillWidth, trackPx + 4.dp.toPx()),
                        cornerRadius = CornerRadius((trackPx + 4.dp.toPx()) / 2f),
                    )
                }
                drawRoundRect(
                    brush = Brush.horizontalGradient(
                        colors = listOf(activeColor.copy(alpha = 0.86f), activeColor),
                        startX = 0f,
                        endX = fillWidth,
                    ),
                    topLeft = Offset(0f, topY),
                    size = Size(fillWidth, trackPx),
                    cornerRadius = corner,
                )
            }
            return@Canvas
        }

        drawLine(
            color = trackColor,
            start = Offset(0f, centerY),
            end = Offset(width, centerY),
            strokeWidth = trackPx,
            cap = StrokeCap.Round,
        )

        val clampedBuffered = bufferedFraction.coerceIn(0f, 1f)
        if (clampedBuffered > 0f) {
            drawLine(
                color = bufferedColor,
                start = Offset(0f, centerY),
                end = Offset(width * clampedBuffered, centerY),
                strokeWidth = trackPx,
                cap = StrokeCap.Round,
            )
        }

        val activeEndX = width * clampedValue
        drawLine(
            brush = Brush.horizontalGradient(
                colors = listOf(activeColor.copy(alpha = 0.82f), activeColor),
                startX = 0f,
                endX = activeEndX.coerceAtLeast(1f),
            ),
            start = Offset(0f, centerY),
            end = Offset(activeEndX, centerY),
            strokeWidth = trackPx,
            cap = StrokeCap.Round,
        )

        if (enabled) {
            val radiusPx = thumbRadius.toPx()
            if (glowAlpha > 0f) {
                drawCircle(
                    color = activeColor.copy(alpha = glowAlpha),
                    radius = radiusPx + 5.dp.toPx(),
                    center = Offset(activeEndX, centerY),
                )
            }
            drawCircle(
                color = activeColor,
                radius = radiusPx,
                center = Offset(activeEndX, centerY),
            )
            drawCircle(
                color = Color.White.copy(alpha = if (isDragging) 0.9f else 0.7f),
                radius = radiusPx * 0.42f,
                center = Offset(activeEndX, centerY),
            )
        }
    }
}
