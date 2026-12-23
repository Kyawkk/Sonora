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
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import com.kyawzinlinn.sonora.core.designsystem.component.ArtworkThumbnail

/**
 * Full-screen blurred artwork, done cheaply: a tiny (40 dp) copy of the image is blurred and
 * then scaled up to cover the screen. Blurring a full-resolution, full-screen layer every frame
 * (what Modifier.blur(80.dp) on a fillMaxSize image does) is what made transitions stutter; this
 * looks the same at a fraction of the GPU cost and decodes a tiny bitmap.
 *
 * When [animated] is true, two counter-drifting layers glide smoothly behind the player.
 * Android 12+ / iOS / Desktop (RenderEffect); older Android devices show the colour wash behind it.
 */
@Composable
fun BlurredArtworkBackdrop(
    imageUrl: String?,
    alpha: Float,
    modifier: Modifier = Modifier,
    animated: Boolean = false,
) {
    if (!platformSupportsBlur()) return
    val motionWeight by animateFloatAsState(
        targetValue = if (animated) 1f else 0f,
        animationSpec = tween(durationMillis = 700),
        label = "backdropMotionWeight",
    )
    var rotation = 0f
    var drift = 0.5f
    if (animated || motionWeight > 0.01f) {
        val transition = rememberInfiniteTransition(label = "backdropLivingMotion")
        rotation = transition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 26_000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "backdropRotation",
        ).value
        drift = transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 9_000, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "backdropDrift",
        ).value
    }
    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .clipToBounds(),
    ) {
        val base = 40.dp
        // Extra bleed so rotated/drifting layers never expose edges.
        val scale = (maxOf(maxWidth, maxHeight) / base) * 1.45f
        Crossfade(
            targetState = imageUrl,
            animationSpec = tween(durationMillis = 550),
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
                        modifier = Modifier.graphicsLayer {
                            renderEffect = BlurEffect(3.dp.toPx(), 3.dp.toPx(), TileMode.Clamp)
                            val s = scale * (1f + motionWeight * 0.14f * drift)
                            scaleX = s
                            scaleY = s
                            rotationZ = motionWeight * rotation
                            translationX = motionWeight * (drift - 0.5f) * 32.dp.toPx()
                            this.alpha = alpha * 0.85f
                        },
                    )
                    if (motionWeight > 0.01f) {
                        ArtworkThumbnail(
                            imageUrl = url,
                            contentDescription = null,
                            size = base,
                            shape = RectangleShape,
                            modifier = Modifier.graphicsLayer {
                                renderEffect = BlurEffect(3.5.dp.toPx(), 3.5.dp.toPx(), TileMode.Clamp)
                                val s = scale * (1.08f - motionWeight * 0.10f * drift)
                                scaleX = s
                                scaleY = s
                                rotationZ = -motionWeight * rotation * 0.7f + 120f
                                translationY = motionWeight * (0.5f - drift) * 36.dp.toPx()
                                this.alpha = alpha * 0.5f * motionWeight
                            },
                        )
                    }
                }
            }
        }
    }
}
