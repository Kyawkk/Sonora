package com.kyawzinlinn.sonora.ui.components

import android.os.Build
import android.view.View
import android.view.WindowManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.window.DialogWindowProvider

/**
 * A sheet lives in its own window, so Haze (which blurs content of the main window) often has
 * nothing to sample there. Ask the system compositor to blur whatever is behind the sheet's
 * window instead (Android 12+, when cross-window blur is enabled on the device).
 */
@Composable
actual fun SheetWindowBlur(radiusPx: Int) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
    val view = LocalView.current
    DisposableEffect(view, radiusPx) {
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

actual fun platformUsesSheetWindowBlur(): Boolean = true
