package com.kyawzinlinn.sonora.feature.player

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.database.ContentObserver
import android.media.AudioManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlin.math.roundToInt

/**
 * Binds [VolumeController] to the real device's [AudioManager.STREAM_MUSIC] volume,
 * staying in sync with hardware volume buttons.
 */
@Composable
fun rememberSystemVolumeController(): VolumeController {
    val context = LocalContext.current.applicationContext
    val audioManager = remember(context) {
        context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    }
    val minStep = remember(audioManager) {
        if (Build.VERSION.SDK_INT >= 28) audioManager.getStreamMinVolume(AudioManager.STREAM_MUSIC) else 0
    }
    val maxStep = remember(audioManager) {
        audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(minStep + 1)
    }

    fun readNormalized(): Float {
        val current = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
        return ((current - minStep).toFloat() / (maxStep - minStep).toFloat()).coerceIn(0f, 1f)
    }

    val volumeFlow = remember(audioManager) { MutableStateFlow(readNormalized()) }

    DisposableEffect(context, audioManager) {
        volumeFlow.value = readNormalized()

        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                volumeFlow.value = readNormalized()
            }
        }
        val filter = IntentFilter("android.media.VOLUME_CHANGED_ACTION")
        ContextCompat.registerReceiver(context, receiver, filter, ContextCompat.RECEIVER_EXPORTED)

        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                volumeFlow.value = readNormalized()
            }
        }
        context.contentResolver.registerContentObserver(Settings.System.CONTENT_URI, true, observer)

        onDispose {
            runCatching { context.unregisterReceiver(receiver) }
            runCatching { context.contentResolver.unregisterContentObserver(observer) }
        }
    }

    return remember(audioManager, volumeFlow) {
        VolumeController(
            volume = volumeFlow,
            setVolume = { fraction ->
                val clamped = fraction.coerceIn(0f, 1f)
                volumeFlow.value = clamped
                val step = (minStep + clamped * (maxStep - minStep)).roundToInt().coerceIn(minStep, maxStep)
                runCatching {
                    audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, step, 0)
                }
            },
        )
    }
}
