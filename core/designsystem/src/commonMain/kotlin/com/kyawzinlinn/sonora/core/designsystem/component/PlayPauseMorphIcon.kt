package com.kyawzinlinn.sonora.core.designsystem.component

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.util.lerp

/**
 * Zero-recomposition vector morph between a rounded Play triangle (`isPlaying = false`)
 * and two rounded Pause bars (`isPlaying = true`), running entirely in the draw phase.
 */
@Composable
fun PlayPauseMorphIcon(
    isPlaying: Boolean,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    tint: Color = LocalContentColor.current,
) {
    val progressState = animateFloatAsState(
        targetValue = if (isPlaying) 1f else 0f,
        animationSpec = spring(
            dampingRatio = 0.78f,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "playPauseMorphProgress",
    )
    val leftPath = remember { Path() }
    val rightPath = remember { Path() }

    Canvas(
        modifier = modifier.semantics {
            if (contentDescription != null) {
                this.contentDescription = contentDescription
            }
            role = Role.Image
        },
    ) {
        val p = progressState.value.coerceIn(0f, 1f)
        val w = size.width
        val h = size.height

        // Left half: Play trapezoid -> Pause left bar
        val lLeft = lerp(0.25f, 0.21f, p) * w
        val lRight = lerp(0.555f, 0.39f, p) * w
        val lTopLeft = lerp(0.15f, 0.17f, p) * h
        val lBottomLeft = lerp(0.85f, 0.83f, p) * h
        val lTopRight = lerp(0.325f, 0.17f, p) * h
        val lBottomRight = lerp(0.675f, 0.83f, p) * h

        leftPath.reset()
        leftPath.moveTo(lLeft, lTopLeft)
        leftPath.lineTo(lRight, lTopRight)
        leftPath.lineTo(lRight, lBottomRight)
        leftPath.lineTo(lLeft, lBottomLeft)
        leftPath.close()

        // Right half: Play tip triangle -> Pause right bar
        val rLeft = lerp(0.545f, 0.61f, p) * w
        val rRight = lerp(0.86f, 0.79f, p) * w
        val rTopLeft = lerp(0.325f, 0.17f, p) * h
        val rBottomLeft = lerp(0.675f, 0.83f, p) * h
        val rTopRight = lerp(0.50f, 0.17f, p) * h
        val rBottomRight = lerp(0.50f, 0.83f, p) * h

        rightPath.reset()
        rightPath.moveTo(rLeft, rTopLeft)
        rightPath.lineTo(rRight, rTopRight)
        rightPath.lineTo(rRight, rBottomRight)
        rightPath.lineTo(rLeft, rBottomLeft)
        rightPath.close()

        val cornerRadius = (w * 0.06f).coerceAtLeast(1.5f)
        val strokeJoin = Stroke(
            width = cornerRadius,
            cap = StrokeCap.Round,
            pathEffect = PathEffect.cornerPathEffect(cornerRadius),
        )

        drawPath(path = leftPath, color = tint, style = Fill)
        drawPath(path = leftPath, color = tint, style = strokeJoin)
        drawPath(path = rightPath, color = tint, style = Fill)
        drawPath(path = rightPath, color = tint, style = strokeJoin)
    }
}
