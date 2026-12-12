package com.kyawzinlinn.sonora.core.designsystem.component

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.kyawzinlinn.sonora.core.designsystem.theme.SonoraMotion
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Unified staggered entrance animation wrapper for list items across Sonora.
 * Adjust animation timing, distance, and easing centrally from here.
 */
@Composable
fun SonoraAnimatedListItem(
    index: Int,
    modifier: Modifier = Modifier,
    staggerStepMs: Long = 26L,
    maxStaggerIndex: Int = 8,
    slideOffset: Dp = 14.dp,
    content: @Composable () -> Unit,
) {
    val alpha = remember { Animatable(0f) }
    val offsetPx = with(LocalDensity.current) { slideOffset.toPx() }
    val translationY = remember { Animatable(offsetPx) }

    LaunchedEffect(Unit) {
        val staggerMs = index.coerceIn(0, maxStaggerIndex) * staggerStepMs
        if (staggerMs > 0L) delay(staggerMs)
        launch {
            alpha.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
            )
        }
        launch {
            translationY.animateTo(
                targetValue = 0f,
                animationSpec = SonoraMotion.gentleSpring(),
            )
        }
    }

    Box(
        modifier = modifier.graphicsLayer {
            this.alpha = alpha.value
            this.translationY = translationY.value
        },
    ) {
        content()
    }
}
