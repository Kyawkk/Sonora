package com.kyawzinlinn.sonora.core.designsystem.component

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.kyawzinlinn.sonora.core.designsystem.theme.SonoraMotion
import com.kyawzinlinn.sonora.core.designsystem.theme.SonoraSpacing

/** One segment inside [SonoraSegmentedControl]. */
data class SonoraSegment<T>(
    val value: T,
    val label: String,
    val icon: ImageVector? = null,
)

/**
 * Unified animated segmented control with a spring-gliding selection pill.
 * Supports nullable [selectedValue] so callers can also represent a deselected state.
 */
@Composable
fun <T> SonoraSegmentedControl(
    segments: List<SonoraSegment<T>>,
    selectedValue: T?,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    containerColor: Color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f),
    borderColor: Color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f),
    indicatorColor: Color = accentColor.copy(alpha = 0.28f),
    selectedContentColor: Color = MaterialTheme.colorScheme.onSurface,
    unselectedContentColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    equalWidth: Boolean = true,
    segmentHeight: Dp = 36.dp,
) {
    if (segments.isEmpty()) return
    val density = LocalDensity.current
    val haptics = LocalHapticFeedback.current
    val boundsByIndex = remember(segments.size) { mutableStateMapOf<Int, Pair<Int, Int>>() }
    val selectedIndex = segments.indexOfFirst { it.value == selectedValue }.takeIf { it >= 0 }
    val selectedBounds = selectedIndex?.let { boundsByIndex[it] }
    var hasMeasuredSelection by remember { mutableStateOf(false) }
    if (selectedBounds != null && !hasMeasuredSelection) {
        hasMeasuredSelection = true
    }

    val indicatorAlphaState = animateFloatAsState(
        targetValue = if (selectedBounds != null) 1f else 0f,
        animationSpec = tween(SonoraMotion.FAST_DURATION_MS),
        label = "segmentIndicatorAlpha",
    )
    val targetXPx = selectedBounds?.first?.toFloat() ?: 0f
    val targetWidth = selectedBounds?.second?.let { with(density) { it.toDp() } } ?: 0.dp
    val animatedXPxState = animateFloatAsState(
        targetValue = targetXPx,
        animationSpec = if (!hasMeasuredSelection || targetXPx == 0f && selectedIndex == 0) {
            spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 10_000f)
        } else {
            spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = Spring.StiffnessMedium,
            )
        },
        label = "segmentIndicatorX",
    )
    val animatedWidth by animateDpAsState(
        targetValue = targetWidth,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "segmentIndicatorWidth",
    )

    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = containerColor,
        border = BorderStroke(width = 0.75.dp, color = borderColor),
    ) {
        Box(
            modifier = Modifier
                .then(if (equalWidth) Modifier.fillMaxWidth() else Modifier)
                .padding(3.dp),
        ) {
            if (selectedBounds != null && animatedWidth > 0.dp) {
                Box(
                    modifier = Modifier
                        .width(animatedWidth)
                        .height(segmentHeight)
                        .graphicsLayer {
                            translationX = animatedXPxState.value
                            alpha = indicatorAlphaState.value
                        }
                        .clip(CircleShape)
                        .background(indicatorColor),
                )
            }

            Row(
                modifier = if (equalWidth) Modifier.fillMaxWidth() else Modifier,
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                segments.forEachIndexed { index, segment ->
                    val selected = index == selectedIndex
                    val interaction = remember(index) { MutableInteractionSource() }
                    val pressed by interaction.collectIsPressedAsState()
                    val pressScale by animateFloatAsState(
                        targetValue = if (pressed) 0.95f else 1f,
                        animationSpec = SonoraMotion.responsiveSpring(),
                        label = "segmentPressScale",
                    )
                    val contentColor by animateColorAsState(
                        targetValue = if (selected) selectedContentColor else unselectedContentColor,
                        animationSpec = tween(SonoraMotion.FAST_DURATION_MS),
                        label = "segmentContentColor",
                    )
                    Row(
                        modifier = Modifier
                            .then(if (equalWidth) Modifier.weight(1f) else Modifier)
                            .height(segmentHeight)
                            .onGloballyPositioned { coords ->
                                val x = coords.positionInParent().x.toInt()
                                val w = coords.size.width
                                val prev = boundsByIndex[index]
                                if (prev == null || prev.first != x || prev.second != w) {
                                    boundsByIndex[index] = x to w
                                }
                            }
                            .graphicsLayer {
                                scaleX = pressScale
                                scaleY = pressScale
                            }
                            .clip(CircleShape)
                            .clickable(
                                interactionSource = interaction,
                                indication = null,
                            ) {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelect(segment.value)
                            }
                            .padding(horizontal = if (equalWidth) SonoraSpacing.xs else SonoraSpacing.md),
                        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        segment.icon?.let { icon ->
                            Icon(
                                imageVector = icon,
                                contentDescription = segment.label,
                                tint = contentColor,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                        Text(
                            text = segment.label,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                            ),
                            color = contentColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}
