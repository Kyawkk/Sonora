package com.kyawzinlinn.sonora.desktop

import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import com.kyawzinlinn.sonora.app.SonoraApp
import com.kyawzinlinn.sonora.di.startSonoraKoinDesktop

fun main() {
    startSonoraKoinDesktop()
    application {
        Window(
            onCloseRequest = ::exitApplication,
            title = "Sonora",
            state = rememberWindowState(size = DpSize(1100.dp, 760.dp)),
        ) {
            // The window can be resized freely, down to a phone-sized column.
            LaunchedEffect(Unit) { window.minimumSize = java.awt.Dimension(400, 620) }
            SonoraApp()
            DisposableEffect(Unit) {
                val session = DesktopMediaSession.start()
                onDispose { session.stop() }
            }
        }
    }
}
