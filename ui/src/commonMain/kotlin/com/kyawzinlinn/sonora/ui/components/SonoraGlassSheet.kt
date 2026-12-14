package com.kyawzinlinn.sonora.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.kyawzinlinn.sonora.core.designsystem.theme.SonoraSpacing

private val GlassSheetShape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)

/**
 * The app's one frosted-glass bottom sheet: translucent, blurs the screen behind it, with a
 * hairline border and a drag handle drawn inside the glass. Used by the song options sheet and the
 * Now Playing options sheet, so every sheet looks and behaves the same.
 *
 * Pass your own [sheetState] if the content needs to hide the sheet before running an action.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SonoraGlassSheet(
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    sheetState: SheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    content: @Composable ColumnScope.() -> Unit,
) {
    val hazeState = LocalHazeState.current
    SheetWindowBlur(radiusPx = 60)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = GlassSheetShape,
        containerColor = Color.Transparent,
        contentColor = MaterialTheme.colorScheme.onSurface,
        tonalElevation = 0.dp,
        scrimColor = Color.Black.copy(alpha = 0.28f),
        dragHandle = null,
        contentWindowInsets = { WindowInsets(0) },
    ) {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .clip(GlassSheetShape)
                .sonoraFrostedGlass(hazeState = hazeState)
                .border(
                    width = 0.75.dp,
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                    shape = GlassSheetShape,
                )
                .navigationBarsPadding()
                .padding(bottom = SonoraSpacing.md),
        ) {
            Box(
                modifier = Modifier
                    .padding(top = SonoraSpacing.sm, bottom = SonoraSpacing.xs)
                    .align(Alignment.CenterHorizontally)
                    .size(width = 36.dp, height = 4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)),
            )
            content()
        }
    }
}

/** Android asks the system compositor to blur behind the sheet's window; other platforms do nothing. */
@Composable
expect fun SheetWindowBlur(radiusPx: Int)
