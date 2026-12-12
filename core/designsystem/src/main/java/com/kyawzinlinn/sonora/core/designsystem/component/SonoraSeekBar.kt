package com.kyawzinlinn.sonora.core.designsystem.component

import androidx.compose.animation.core.animateDpAsState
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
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
) {
    var isDragging by remember { mutableStateOf(false) }
    val haptics = LocalHapticFeedback.current
    val latestOnValueChange by rememberUpdatedState(onValueChange)
    val latestOnFinished by rememberUpdatedState(onValueChangeFinished)

    val trackHeight by animateDpAsState(
        targetValue = if (isDragging) 5.dp else 3.dp,
        animationSpec = tween(SonoraMotion.FAST_DURATION_MS),
        label = "seekTrackHeight",
    )
    val thumbRadius by animateDpAsState(
        targetValue = if (isDragging) 7.dp else 5.dp,
        animationSpec = tween(SonoraMotion.FAST_DURATION_MS),
        label = "seekThumbRadius",
    )

    val activeColor = if (enabled) {
        accentColor ?: MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f)
    }
    val trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
    val bufferedColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.32f)

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(28.dp)
            .semantics {
                progressBarRangeInfo = ProgressBarRangeInfo(value.coerceIn(0f, 1f), 0f..1f)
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
        val strokePx = trackHeight.toPx()
        val width = size.width

        drawLine(
            color = trackColor,
            start = Offset(0f, centerY),
            end = Offset(width, centerY),
            strokeWidth = strokePx,
            cap = StrokeCap.Round,
        )

        val clampedBuffered = bufferedFraction.coerceIn(0f, 1f)
        if (clampedBuffered > 0f) {
            drawLine(
                color = bufferedColor,
                start = Offset(0f, centerY),
                end = Offset(width * clampedBuffered, centerY),
                strokeWidth = strokePx,
                cap = StrokeCap.Round,
            )
        }

        val clampedValue = value.coerceIn(0f, 1f)
        val activeEndX = width * clampedValue
        drawLine(
            color = activeColor,
            start = Offset(0f, centerY),
            end = Offset(activeEndX, centerY),
            strokeWidth = strokePx,
            cap = StrokeCap.Round,
        )

        if (enabled) {
            drawCircle(
                color = activeColor,
                radius = thumbRadius.toPx(),
                center = Offset(activeEndX, centerY),
            )
        }
    }
}
