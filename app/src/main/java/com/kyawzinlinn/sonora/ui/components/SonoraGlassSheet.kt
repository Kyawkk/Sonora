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
import android.os.Build
import android.view.View
import android.view.WindowManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.window.DialogWindowProvider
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

/**
 * A sheet lives in its own window, so Haze (which blurs content of the main window) often has
 * nothing to sample there. Ask the system compositor to blur whatever is behind the sheet's
 * window instead (Android 12+, when cross-window blur is enabled on the device).
 */
@Composable
private fun SheetWindowBlur(radiusPx: Int) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
    val view = LocalView.current
    DisposableEffect(view) {
        try {
            val wm = view.context.getSystemService(WindowManager::class.java)
            if (wm != null && wm.isCrossWindowBlurEnabled) {
                val dialogWindow = (view.parent as? DialogWindowProvider)?.window
                if (dialogWindow != null) {
                    dialogWindow.addFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
                    dialogWindow.setBackgroundBlurRadius(radiusPx)
                    dialogWindow.attributes = dialogWindow.attributes.also { it.blurBehindRadius = radiusPx }
                } else {
                    val root: View = view.rootView
                    val lp = root.layoutParams as? WindowManager.LayoutParams
                    if (lp != null) {
                        lp.flags = lp.flags or WindowManager.LayoutParams.FLAG_BLUR_BEHIND
                        lp.blurBehindRadius = radiusPx
                        wm.updateViewLayout(root, lp)
                    }
                }
            }
        } catch (_: Throwable) {
        }
        onDispose { }
    }
}
