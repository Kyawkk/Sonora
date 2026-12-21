package com.kyawzinlinn.sonora.core.designsystem.component

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Celebration
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.LocalCafe
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Nightlife
import androidx.compose.material.icons.rounded.Piano
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyawzinlinn.sonora.core.designsystem.theme.SonoraSpacing

data class GenreCategory(
    val title: String,
    val startColor: Color,
    val endColor: Color,
)

/** Single source of truth for genre / mood categories shown on Home and Search. */
val SonoraGenreCategories: List<GenreCategory> = listOf(
    GenreCategory("Pop", Color(0xFF880E4F), Color(0xFFE91E63)),
    GenreCategory("Hip-Hop", Color(0xFF2C3E50), Color(0xFF6C5CE7)),
    GenreCategory("R&B", Color(0xFF4A235A), Color(0xFF9B59B6)),
    GenreCategory("Rock", Color(0xFF3E2723), Color(0xFFD84315)),
    GenreCategory("Latin", Color(0xFF8E2C0E), Color(0xFFF39C12)),
    GenreCategory("K-Pop", Color(0xFF6A1B9A), Color(0xFFEC407A)),
    GenreCategory("Electronic", Color(0xFF0D47A1), Color(0xFF00E5FF)),
    GenreCategory("Indie", Color(0xFF1B5E20), Color(0xFF9CCC65)),
    GenreCategory("Jazz", Color(0xFF263238), Color(0xFF8D6E63)),
    GenreCategory("Country", Color(0xFF6D4C41), Color(0xFFFFB74D)),
    GenreCategory("Classical", Color(0xFF37474F), Color(0xFF90A4AE)),
    GenreCategory("Lo-Fi", Color(0xFF145A32), Color(0xFF27AE60)),
    GenreCategory("Focus", Color(0xFF1E3A5F), Color(0xFF3A7CA5)),
    GenreCategory("Workout", Color(0xFF7B241C), Color(0xFFD35400)),
    GenreCategory("Chill", Color(0xFF1B4F72), Color(0xFF48C9B0)),
    GenreCategory("Party", Color(0xFF5B2C6F), Color(0xFFC0392B)),
)

private fun categoryIconFor(title: String): ImageVector {
    val key = title.lowercase()
    return when {
        "workout" in key || "gym" in key || "run" in key -> Icons.Rounded.FitnessCenter
        "chill" in key || "lofi" in key || "lo-fi" in key || "cafe" in key -> Icons.Rounded.LocalCafe
        "focus" in key || "study" in key || "meditation" in key -> Icons.Rounded.SelfImprovement
        "sleep" in key || "night" in key || "sad" in key -> Icons.Rounded.Bedtime
        "party" in key || "dance" in key || "club" in key -> Icons.Rounded.Celebration
        "energize" in key || "electronic" in key || "edm" in key -> Icons.Rounded.Bolt
        "commute" in key || "drive" in key || "travel" in key -> Icons.Rounded.DirectionsCar
        "romance" in key || "love" in key || "r&b" in key -> Icons.Rounded.Favorite
        "gaming" in key || "game" in key -> Icons.Rounded.SportsEsports
        "feel good" in key || "happy" in key || "summer" in key -> Icons.Rounded.WbSunny
        "classical" in key || "jazz" in key || "acoustic" in key -> Icons.Rounded.Piano
        "hip" in key || "rap" in key -> Icons.Rounded.GraphicEq
        "indie" in key || "folk" in key -> Icons.Rounded.Headphones
        "pop" in key -> Icons.Rounded.Nightlife
        "rock" in key || "metal" in key -> Icons.Rounded.Album
        else -> Icons.Rounded.MusicNote
    }
}

@Composable
fun GenreCategoryCard(
    category: GenreCategory,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = 78.dp,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.96f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "genreCardPress",
    )
    val shape = RoundedCornerShape(20.dp)
    val midColor = remember(category.startColor, category.endColor) {
        lerp(category.startColor, category.endColor, 0.52f)
    }
    val icon = remember(category.title) { categoryIconFor(category.title) }

    Box(
        modifier = modifier
            .height(height)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        category.startColor,
                        midColor,
                        category.endColor,
                    ),
                ),
            )
            .drawBehind {
                // Soft upper-right ambient light orb.
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color.White.copy(alpha = 0.28f), Color.Transparent),
                        center = Offset(size.width * 0.88f, size.height * 0.12f),
                        radius = size.height * 1.15f,
                    ),
                    radius = size.height * 1.15f,
                    center = Offset(size.width * 0.88f, size.height * 0.12f),
                )
                // Subtle bottom-left contrast vignette for crisp white label legibility.
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.22f)),
                    ),
                )
                // Fine concentric sound-ring accent in the bottom-right corner.
                val ringCenter = Offset(size.width * 0.92f, size.height * 0.88f)
                val baseRadius = size.height * 0.68f
                for (i in 0..1) {
                    drawCircle(
                        color = Color.White.copy(alpha = 0.10f - i * 0.04f),
                        radius = baseRadius * (0.72f + i * 0.28f),
                        center = ringCenter,
                        style = Stroke(width = 1.dp.toPx()),
                    )
                }
            }
            .border(
                width = 0.85.dp,
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.30f),
                        Color.White.copy(alpha = 0.08f),
                    ),
                ),
                shape = shape,
            )
            .clickable(interactionSource = interaction, indication = LocalIndication.current, onClick = onClick)
            .padding(horizontal = SonoraSpacing.md, vertical = SonoraSpacing.sm + 2.dp),
    ) {
        // Frosted-look tilted category icon badge tucked cleanly in the top-right.
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .offset(x = 4.dp, y = (-2).dp)
                .size(32.dp)
                .graphicsLayer { rotationZ = 10f }
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.92f),
                modifier = Modifier.size(18.dp),
            )
        }

        Text(
            text = category.title,
            style = MaterialTheme.typography.titleMedium.copy(
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.2).sp,
                lineHeight = 20.sp,
                shadow = Shadow(Color.Black.copy(alpha = 0.28f), Offset(0f, 1.5f), blurRadius = 6f),
            ),
            color = Color.White,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth(0.76f),
        )
    }
}
