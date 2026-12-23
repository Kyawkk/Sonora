package com.kyawzinlinn.sonora.core.designsystem.component

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.kyawzinlinn.sonora.core.designsystem.theme.SonoraMotion
import kotlinx.coroutines.delay

/**
 * Unified vertical staggered entrance animation wrapper for list and grid items across Sonora.
 * Drives opacity, vertical rise, and subtle scale from a single GPU-composited [Animatable]
 * with [SonoraMotion.EmphasizedDecelerateEasing] so items bloom smoothly in one cohesive wave.
 */
@Composable
fun SonoraAnimatedListItem(
    index: Int,
    modifier: Modifier = Modifier,
    staggerStepMs: Long = 22L,
    maxStaggerIndex: Int = 8,
    slideOffset: Dp = 14.dp,
    content: @Composable () -> Unit,
) {
    // Only stagger-animate the initial visible batch (0..maxStaggerIndex) once; items scrolled into
    // view during fast flings render immediately with zero animation/layer overhead.
    if (index !in 0..maxStaggerIndex) {
        Box(modifier = modifier) { content() }
        return
    }

    var played by rememberSaveable { mutableStateOf(false) }
    val alreadyPlayed = played
    val progress = remember { Animatable(if (alreadyPlayed) 1f else 0f) }
    val offsetPx = with(LocalDensity.current) { slideOffset.toPx() }

    LaunchedEffect(Unit) {
        if (alreadyPlayed) return@LaunchedEffect
        played = true
        val staggerMs = if (index in 1..maxStaggerIndex) {
            val t = index.toFloat() / maxStaggerIndex.toFloat()
            val easedT = 1f - (1f - t) * (1f - t)
            (maxStaggerIndex * staggerStepMs * easedT * 0.8f).toLong()
        } else {
            0L
        }
        if (staggerMs > 0L) delay(staggerMs)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(
                durationMillis = 300,
                easing = SonoraMotion.EmphasizedDecelerateEasing,
            ),
        )
    }

    Box(
        modifier = modifier.graphicsLayer {
            val p = progress.value
            // Reach full opacity ahead of the motion settle so text stays crisp during deceleration.
            alpha = (p / 0.62f).coerceIn(0f, 1f)
            val s = 0.98f + 0.02f * p
            scaleX = s
            scaleY = s
            translationY = (1f - p) * offsetPx
            transformOrigin = BottomCenterPivot
        },
    ) {
        content()
    }
}

private val BottomCenterPivot = TransformOrigin(0.5f, 0.85f)
