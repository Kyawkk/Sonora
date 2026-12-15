package com.kyawzinlinn.sonora.desktop

import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.loadImageBitmap
import androidx.compose.ui.res.useResource
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import com.kyawzinlinn.sonora.app.IncomingLinks
import com.kyawzinlinn.sonora.app.SonoraApp
import com.kyawzinlinn.sonora.di.startSonoraKoinDesktop

fun main(args: Array<String>) {
    startSonoraKoinDesktop()
    // A link passed on the command line (Windows / Linux), or handed over by macOS while running.
    args.forEach { IncomingLinks.offer(it) }
    runCatching {
        if (java.awt.Desktop.isDesktopSupported() &&
            java.awt.Desktop.getDesktop().isSupported(java.awt.Desktop.Action.APP_OPEN_URI)
        ) {
            java.awt.Desktop.getDesktop().setOpenURIHandler { event -> IncomingLinks.offer(event.uri.toString()) }
        }
    }
    application {
        var appFocused by remember { mutableStateOf(true) }
        FloatingLyricsWindow(appFocused = appFocused)
        Window(
            onCloseRequest = ::exitApplication,
            title = "Sonora",
            icon = remember { BitmapPainter(useResource("icon.png", ::loadImageBitmap)) },
            state = rememberWindowState(size = DpSize(1100.dp, 760.dp)),
        ) {
            // The window can be resized freely, down to a phone-sized column.
            LaunchedEffect(Unit) { window.minimumSize = java.awt.Dimension(400, 620) }
            val windowInfo = LocalWindowInfo.current
            LaunchedEffect(windowInfo.isWindowFocused) { appFocused = windowInfo.isWindowFocused }
            SonoraApp()
            DisposableEffect(Unit) {
                val session = DesktopMediaSession.start()
                onDispose { session.stop() }
            }
        }
    }
}
