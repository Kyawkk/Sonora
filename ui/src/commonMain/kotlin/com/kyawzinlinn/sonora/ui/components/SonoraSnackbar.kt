package com.kyawzinlinn.sonora.ui.components

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarData
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.kyawzinlinn.sonora.core.designsystem.theme.SonoraSpacing
import dev.chrisbanes.haze.HazeState

/**
 * Unified frosted-glass [SnackbarHost] matching Sonora's blur-transparent chrome.
 */
@Composable
fun SonoraSnackbarHost(
    hostState: SnackbarHostState,
    modifier: Modifier = Modifier,
    hazeState: HazeState? = LocalHazeState.current,
) {
    SnackbarHost(
        hostState = hostState,
        modifier = modifier,
    ) { data ->
        SonoraFrostedSnackbar(
            data = data,
            hazeState = hazeState,
        )
    }
}

@Composable
private fun SonoraFrostedSnackbar(
    data: SnackbarData,
    hazeState: HazeState?,
) {
    val shape = RoundedCornerShape(18.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = SonoraSpacing.md, vertical = SonoraSpacing.sm),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            modifier = Modifier
                .widthIn(max = 480.dp)
                .shadow(
                    elevation = 12.dp,
                    shape = shape,
                    ambientColor = MaterialTheme.colorScheme.scrim.copy(alpha = 0.25f),
                    spotColor = MaterialTheme.colorScheme.scrim.copy(alpha = 0.25f),
                )
                .clip(shape)
                .sonoraFrostedGlass(
                    hazeState = hazeState,
                    style = SonoraGlassStyle.Floating,
                )
                .border(
                    width = 0.75.dp,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.14f),
                    shape = shape,
                )
                .padding(
                    start = SonoraSpacing.md,
                    end = if (data.visuals.actionLabel != null || data.visuals.withDismissAction) {
                        SonoraSpacing.xs
                    } else {
                        SonoraSpacing.md
                    },
                    top = 12.dp,
                    bottom = 12.dp,
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(SonoraSpacing.sm),
        ) {
            Text(
                text = data.visuals.message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f, fill = false),
            )
            data.visuals.actionLabel?.let { actionLabel ->
                TextButton(onClick = { data.performAction() }) {
                    Text(
                        text = actionLabel,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
            if (data.visuals.withDismissAction) {
                IconButton(
                    onClick = { data.dismiss() },
                    modifier = Modifier.size(32.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Dismiss",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}
