package com.kyawzinlinn.sonora.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.kyawzinlinn.sonora.core.designsystem.theme.SonoraSpacing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.sp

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

@Composable
fun GenreCategoryCard(
    category: GenreCategory,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = 74.dp,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.96f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "genreCardPress",
    )
    val shape = RoundedCornerShape(18.dp)

    Box(
        modifier = modifier
            .height(height)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .background(Brush.linearGradient(colors = listOf(category.startColor, category.endColor)))
            // Decorative layer: a soft light glow and a faint vinyl disc tucked into the corner.
            .drawBehind {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color.White.copy(alpha = 0.22f), Color.Transparent),
                        center = Offset(size.width * 0.95f, 0f),
                        radius = size.height * 1.3f,
                    ),
                    radius = size.height * 1.3f,
                    center = Offset(size.width * 0.95f, 0f),
                )
                val discCenter = Offset(size.width * 0.98f, size.height * 0.95f)
                val discRadius = size.height * 0.72f
                drawCircle(Color.Black.copy(alpha = 0.16f), radius = discRadius, center = discCenter)
                for (k in 1..3) {
                    drawCircle(
                        color = Color.White.copy(alpha = 0.10f),
                        radius = discRadius * (1f - k * 0.2f),
                        center = discCenter,
                        style = Stroke(width = 1.dp.toPx()),
                    )
                }
                drawCircle(Color.White.copy(alpha = 0.18f), radius = discRadius * 0.12f, center = discCenter)
            }
            .border(0.75.dp, Color.White.copy(alpha = 0.14f), shape)
            .clickable(interactionSource = interaction, indication = LocalIndication.current, onClick = onClick)
            .padding(horizontal = SonoraSpacing.md, vertical = SonoraSpacing.sm),
        contentAlignment = Alignment.BottomStart,
    ) {
        Text(
            text = category.title,
            style = MaterialTheme.typography.titleMedium.copy(
                fontWeight = FontWeight.Bold,
                lineHeight = 20.sp,
                shadow = Shadow(Color.Black.copy(alpha = 0.25f), Offset(0f, 1f), blurRadius = 4f),
            ),
            color = Color.White,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth(0.82f),
        )
    }
}

