package com.kyawzinlinn.sonora.desktop

import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.loadImageBitmap
import androidx.compose.ui.res.useResource
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Tray
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import com.kyawzinlinn.sonora.app.IncomingLinks
import com.kyawzinlinn.sonora.app.SonoraApp
import com.kyawzinlinn.sonora.common.DesktopCrashLog
import com.kyawzinlinn.sonora.data.preferences.UserPreferencesRepository
import com.kyawzinlinn.sonora.di.startSonoraKoinDesktop
import com.kyawzinlinn.sonora.feature.player.PlaybackViewModel
import com.kyawzinlinn.sonora.playback.DesktopEqController
import org.koin.mp.KoinPlatform

fun main(args: Array<String>) {
    DesktopCrashLog.install()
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
        var isWindowVisible by remember { mutableStateOf(true) }
        val koin = remember { KoinPlatform.getKoin() }
        val playbackVm = remember { koin.getOrNull<PlaybackViewModel>() }
        val prefsRepo = remember { koin.getOrNull<UserPreferencesRepository>() }
        val snapshot = playbackVm?.snapshot?.collectAsState()?.value
        val prefs = prefsRepo?.preferences?.collectAsState(initial = com.kyawzinlinn.sonora.data.preferences.AppPreferences())?.value
        LaunchedEffect(prefs?.desktopEqPreset) {
            prefs?.desktopEqPreset?.let { DesktopEqController.preset = it }
        }
        val trayIcon = remember { BitmapPainter(useResource("icon.png", ::loadImageBitmap)) }
        Tray(
            icon = trayIcon,
            tooltip = snapshot?.currentTrack?.let { "${it.title} — ${it.artist}" } ?: "Sonora",
            onAction = { isWindowVisible = true },
            menu = {
                val track = snapshot?.currentTrack
                if (track != null) {
                    Item("${track.title} — ${track.artist}", enabled = false, onClick = {})
                    Separator()
                    Item(
                        if (snapshot.isPlaying) "Pause" else "Play",
                        onClick = { playbackVm.togglePlayPause() },
                    )
                    Item("Next", enabled = snapshot.hasNext, onClick = { playbackVm.skipToNext() })
                    Item("Previous", enabled = snapshot.hasPrevious, onClick = { playbackVm.skipToPrevious() })
                    Separator()
                }
                Item("Show Sonora", onClick = { isWindowVisible = true })
                Item("Quit", onClick = ::exitApplication)
            },
        )
        var showShortcuts by remember { mutableStateOf(false) }
        FloatingLyricsWindow(appFocused = appFocused)
        Window(
            onCloseRequest = ::exitApplication,
            visible = isWindowVisible,
            title = "Sonora",
            icon = trayIcon,
            state = rememberWindowState(size = DpSize(1100.dp, 760.dp)),
            onKeyEvent = { event ->
                if (event.type != KeyEventType.KeyDown) return@Window false
                val mod = event.isMetaPressed || event.isCtrlPressed
                when {
                    event.key == Key.Spacebar -> {
                        playbackVm?.togglePlayPause()
                        true
                    }
                    mod && event.key == Key.DirectionRight -> {
                        playbackVm?.skipToNext()
                        true
                    }
                    mod && event.key == Key.DirectionLeft -> {
                        playbackVm?.skipToPrevious()
                        true
                    }
                    event.key == Key.Slash && event.isShiftPressed -> {
                        showShortcuts = !showShortcuts
                        true
                    }
                    event.key == Key.Escape && showShortcuts -> {
                        showShortcuts = false
                        true
                    }
                    else -> false
                }
            },
        ) {
            // The window can be resized freely, down to a phone-sized column.
            LaunchedEffect(Unit) { window.minimumSize = java.awt.Dimension(400, 620) }
            val windowInfo = LocalWindowInfo.current
            LaunchedEffect(windowInfo.isWindowFocused) { appFocused = windowInfo.isWindowFocused }
            SonoraApp()
            if (showShortcuts) {
                androidx.compose.material3.AlertDialog(
                    onDismissRequest = { showShortcuts = false },
                    title = { androidx.compose.material3.Text("Keyboard shortcuts") },
                    text = {
                        androidx.compose.material3.Text(
                            "Space — Play / Pause\n" +
                                "⌘ / Ctrl + → — Next track\n" +
                                "⌘ / Ctrl + ← — Previous track\n" +
                                "? — Show or hide shortcuts",
                        )
                    },
                    confirmButton = {
                        androidx.compose.material3.TextButton(onClick = { showShortcuts = false }) {
                            androidx.compose.material3.Text("Close")
                        }
                    },
                )
            }
            DisposableEffect(Unit) {
                val session = DesktopMediaSession.start()
                onDispose { session.stop() }
            }
        }
    }
}
