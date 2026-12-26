package com.kyawzinlinn.sonora.ui.components

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import com.kyawzinlinn.sonora.core.designsystem.component.ArtworkThumbnail

/**
 * Full-screen blurred artwork, done cheaply: a 64 dp copy of the image is blurred and
 * scaled smoothly to cover the screen with 3 counter-drifting layers and a subtle contrast vignette.
 * Animation states are read exclusively inside [graphicsLayer] so motion never triggers recomposition.
 */
@Composable
fun BlurredArtworkBackdrop(
    imageUrl: String?,
    alpha: Float,
    modifier: Modifier = Modifier,
    animated: Boolean = false,
) {
    if (!platformSupportsBlur()) return
    val motionWeightState: State<Float> = animateFloatAsState(
        targetValue = if (animated) 1f else 0f,
        animationSpec = tween(durationMillis = 750, easing = FastOutSlowInEasing),
        label = "backdropMotionWeight",
    )
    val zeroRotation = remember { mutableFloatStateOf(0f) }
    val neutralDrift = remember { mutableFloatStateOf(0.5f) }
    val keepMotionRunning = animated || motionWeightState.value > 0.001f
    val rotationState: State<Float>
    val driftState: State<Float>
    if (keepMotionRunning) {
        val transition = rememberInfiniteTransition(label = "backdropLivingMotion")
        rotationState = transition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 18_000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "backdropRotation",
        )
        driftState = transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 6_800, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "backdropDrift",
        )
    } else {
        rotationState = zeroRotation
        driftState = neutralDrift
    }
    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .clipToBounds(),
    ) {
        val base = 48.dp
        val density = androidx.compose.ui.platform.LocalDensity.current
        val layerBlur = remember(density) {
            with(density) {
                val r = 4.5.dp.toPx()
                BlurEffect(r, r, TileMode.Clamp)
            }
        }
        // Extra bleed so rotated/drifting layers never expose edges.
        val scale = (maxOf(maxWidth, maxHeight) / base) * 1.54f
        Crossfade(
            targetState = imageUrl,
            animationSpec = tween(durationMillis = 600),
            label = "blurredBackdrop",
            modifier = Modifier.fillMaxSize(),
        ) { url ->
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                if (!url.isNullOrBlank()) {
                    ArtworkThumbnail(
                        imageUrl = url,
                        contentDescription = null,
                        size = base,
                        shape = RectangleShape,
                        modifier = Modifier
                            .graphicsLayer {
                                val w = motionWeightState.value
                                val rot = rotationState.value
                                val d = driftState.value
                                val s = scale * (1f + w * 0.18f * d)
                                scaleX = s
                                scaleY = s
                                rotationZ = w * rot
                                translationX = w * (d - 0.5f) * 56.dp.toPx()
                                translationY = w * (0.5f - d) * 32.dp.toPx()
                                this.alpha = alpha * 0.90f
                                renderEffect = layerBlur
                            },
                    )
                    if (keepMotionRunning && !platformPrefersSingleBackdropLayer()) {
                        ArtworkThumbnail(
                            imageUrl = url,
                            contentDescription = null,
                            size = base,
                            shape = RectangleShape,
                            modifier = Modifier.graphicsLayer {
                                val w = motionWeightState.value
                                val rot = rotationState.value
                                val d = driftState.value
                                val s = scale * (1.12f - w * 0.14f * d)
                                scaleX = s
                                scaleY = s
                                rotationZ = -w * rot * 0.85f + 135f
                                translationX = w * (0.5f - d) * 48.dp.toPx()
                                translationY = w * (d - 0.5f) * 52.dp.toPx()
                                this.alpha = alpha * 0.58f * w
                                renderEffect = layerBlur
                            },
                        )
                    }
                }
            }
        }
        // Soft top-and-bottom scrim so white titles, lyrics, and transport controls stay crisp.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to Color.Black.copy(alpha = 0.24f * alpha),
                        0.28f to Color.Transparent,
                        0.68f to Color.Black.copy(alpha = 0.12f * alpha),
                        1.0f to Color.Black.copy(alpha = 0.36f * alpha),
                    ),
                ),
        )
    }
}
