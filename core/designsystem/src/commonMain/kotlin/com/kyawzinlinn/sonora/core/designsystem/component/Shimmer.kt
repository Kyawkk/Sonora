package com.kyawzinlinn.sonora.core.designsystem.component

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import com.kyawzinlinn.sonora.core.designsystem.theme.SonoraIconSize
import com.kyawzinlinn.sonora.core.designsystem.theme.SonoraShapes
import com.kyawzinlinn.sonora.core.designsystem.theme.SonoraSpacing

@Composable
fun rememberShimmerProgress(): () -> Float {
    val transition = rememberInfiniteTransition(label = "sonoraShimmer")
    val progressState = transition.animateFloat(
        initialValue = -0.5f,
        targetValue = 1.5f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1150, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "shimmerOffset",
    )
    return remember(progressState) { { progressState.value } }
}

@Composable
fun ShimmerBox(
    progress: () -> Float,
    modifier: Modifier = Modifier,
    shape: Shape = SonoraShapes.small,
    translucent: Boolean = false,
) {
    val baseColor = if (translucent) {
        Color.White.copy(alpha = 0.10f)
    } else {
        MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val highlightColor = if (translucent) {
        Color.White.copy(alpha = 0.24f)
    } else {
        MaterialTheme.colorScheme.surfaceContainerHighest
    }
    val colors = remember(baseColor, highlightColor) {
        listOf(baseColor, highlightColor, baseColor)
    }

    Box(
        modifier = modifier
            .clip(shape)
            .drawBehind {
                val p = progress()
                val width = size.width.coerceAtLeast(1f)
                val height = size.height.coerceAtLeast(1f)
                val startX = width * p - width * 0.4f
                val endX = width * p + width * 0.4f
                drawRect(
                    brush = Brush.linearGradient(
                        colors = colors,
                        start = Offset(startX, 0f),
                        end = Offset(endX, height),
                    ),
                )
            },
    )
}

@Composable
fun HomeLoadingSkeleton(
    modifier: Modifier = Modifier,
) {
    val progress = rememberShimmerProgress()
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(vertical = SonoraSpacing.md),
    ) {
        ShimmerBox(
            progress = progress,
            shape = SonoraShapes.small,
            modifier = Modifier
                .padding(horizontal = SonoraSpacing.md)
                .width(120.dp)
                .height(34.dp),
        )
        Spacer(modifier = Modifier.height(SonoraSpacing.md))

        ShimmerBox(
            progress = progress,
            shape = SonoraShapes.large,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = SonoraSpacing.md)
                .height(68.dp),
        )
        Spacer(modifier = Modifier.height(SonoraSpacing.lg))

        ShimmerBox(
            progress = progress,
            modifier = Modifier
                .padding(horizontal = SonoraSpacing.md)
                .width(160.dp)
                .height(22.dp),
        )
        Spacer(modifier = Modifier.height(SonoraSpacing.sm))
        Row(
            modifier = Modifier.padding(horizontal = SonoraSpacing.md),
            horizontalArrangement = Arrangement.spacedBy(SonoraSpacing.sm),
        ) {
            repeat(4) {
                Column(modifier = Modifier.width(SonoraIconSize.artworkLarge)) {
                    ShimmerBox(
                        progress = progress,
                        shape = SonoraShapes.medium,
                        modifier = Modifier.size(SonoraIconSize.artworkLarge),
                    )
                    Spacer(modifier = Modifier.height(SonoraSpacing.xs))
                    ShimmerBox(
                        progress = progress,
                        modifier = Modifier
                            .fillMaxWidth(0.85f)
                            .height(14.dp),
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(SonoraSpacing.lg))

        ShimmerBox(
            progress = progress,
            modifier = Modifier
                .padding(horizontal = SonoraSpacing.md)
                .width(140.dp)
                .height(22.dp),
        )
        Spacer(modifier = Modifier.height(SonoraSpacing.sm))
        repeat(4) {
            SkeletonTrackRow(progress = progress)
        }
    }
}

@Composable
fun DetailLoadingSkeleton(
    modifier: Modifier = Modifier,
    circularArtwork: Boolean = false,
) {
    val progress = rememberShimmerProgress()
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(vertical = SonoraSpacing.md),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        ShimmerBox(
            progress = progress,
            shape = if (circularArtwork) CircleShape else SonoraShapes.large,
            modifier = Modifier.size(180.dp),
        )
        Spacer(modifier = Modifier.height(SonoraSpacing.md))
        ShimmerBox(
            progress = progress,
            modifier = Modifier
                .width(200.dp)
                .height(24.dp),
        )
        Spacer(modifier = Modifier.height(SonoraSpacing.xs))
        ShimmerBox(
            progress = progress,
            modifier = Modifier
                .width(120.dp)
                .height(16.dp),
        )
        Spacer(modifier = Modifier.height(SonoraSpacing.md))
        Row(horizontalArrangement = Arrangement.spacedBy(SonoraSpacing.sm)) {
            ShimmerBox(
                progress = progress,
                shape = CircleShape,
                modifier = Modifier
                    .width(110.dp)
                    .height(40.dp),
            )
            ShimmerBox(
                progress = progress,
                shape = CircleShape,
                modifier = Modifier
                    .width(110.dp)
                    .height(40.dp),
            )
        }
        Spacer(modifier = Modifier.height(SonoraSpacing.lg))
        Column(modifier = Modifier.widthIn(max = SonoraSpacing.contentMaxWidth)) {
            repeat(6) {
                SkeletonTrackRow(progress = progress)
            }
        }
    }
}

@Composable
fun TrackListLoadingSkeleton(
    modifier: Modifier = Modifier,
    rowCount: Int = 8,
) {
    val progress = rememberShimmerProgress()
    Column(modifier = modifier.fillMaxSize()) {
        repeat(rowCount) {
            SkeletonTrackRow(progress = progress)
        }
    }
}

@Composable
fun SkeletonTrackRow(
    progress: () -> Float,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = SonoraSpacing.md, vertical = SonoraSpacing.xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ShimmerBox(
            progress = progress,
            shape = SonoraShapes.medium,
            modifier = Modifier.size(SonoraIconSize.artworkSmall),
        )
        Spacer(modifier = Modifier.width(SonoraSpacing.sm))
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            ShimmerBox(
                progress = progress,
                modifier = Modifier
                    .fillMaxWidth(0.65f)
                    .height(14.dp),
            )
            ShimmerBox(
                progress = progress,
                modifier = Modifier
                    .fillMaxWidth(0.4f)
                    .height(12.dp),
            )
        }
    }
}
