package com.kyawzinlinn.sonora.ui.components

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.kyawzinlinn.sonora.core.designsystem.theme.SonoraSpacing

/**
 * Extra side space that centres page content in a [SonoraSpacing.wideContentMaxWidth]-wide column
 * on ultra-wide screens (large tablets, desktop). Always 0 on phones and standard tablets.
 */
val LocalContentGutter = compositionLocalOf { 0.dp }

/** The gutter for a container of [availableWidth]. */
fun contentGutterFor(availableWidth: Dp): Dp =
    ((availableWidth - SonoraSpacing.wideContentMaxWidth) / 2).coerceAtLeast(0.dp)

/**
 * Full width, inset by the gutter so it lines up with the centred content column. Use on every
 * list item (headers, rows, text) so nothing drifts left or right on tablets.
 */
@Composable
fun Modifier.contentColumn(): Modifier =
    this
        .fillMaxWidth()
        .padding(horizontal = LocalContentGutter.current)

/**
 * Horizontal carousels sit inside the same centred column as everything else, so on tablets
 * they start and end in line with the headers instead of running off one side of the screen.
 */
@Composable
fun Modifier.carouselColumn(): Modifier = contentColumn()

/** Inner padding for carousels; pair with [carouselColumn]. */
fun carouselPadding(): PaddingValues = PaddingValues(horizontal = SonoraSpacing.md)
