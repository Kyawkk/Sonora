package com.kyawzinlinn.sonora.ui.components

import android.os.Build
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
 * Android 12+ only (RenderEffect); older devices simply show the colour wash behind it.
 */
@Composable
fun BlurredArtworkBackdrop(
    imageUrl: String?,
    alpha: Float,
    modifier: Modifier = Modifier,
) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val base = 40.dp
        // Cover the longer side (artwork is square), with a little bleed past the edges.
        val scale = (maxOf(maxWidth, maxHeight) / base) * 1.25f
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
                            // The blur runs on the small layer, then the layer is scaled up:
                            // 3 dp here ≈ 90 dp of blur on screen.
                            renderEffect = BlurEffect(3.dp.toPx(), 3.dp.toPx(), TileMode.Clamp)
                            scaleX = scale
                            scaleY = scale
                            this.alpha = alpha
                        },
                    )
                }
            }
        }
    }
}
