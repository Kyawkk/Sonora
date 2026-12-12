package com.kyawzinlinn.sonora.ui.components

import android.text.format.Formatter
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.kyawzinlinn.sonora.R
import com.kyawzinlinn.sonora.data.update.ApkDownloadState

/**
 * The one download/install control for an update: Download -> animated progress -> Install.
 *
 * Efficiency: the repository emits at most ~8 progress updates a second; the bar then eases
 * between them with a short tween and is drawn from a draw-phase lambda, so progress never
 * recomposes the screen, it only redraws one rounded rect.
 */
@Composable
fun UpdateDownloadAction(
    version: String,
    state: ApkDownloadState,
    onDownload: () -> Unit,
    onCancel: () -> Unit,
    onInstall: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // Ignore state that belongs to another version.
    val relevant = when (state) {
        is ApkDownloadState.Downloading -> state.version == version
        is ApkDownloadState.Verifying -> state.version == version
        is ApkDownloadState.Ready -> state.version == version
        is ApkDownloadState.Failed -> state.version == version
        ApkDownloadState.Idle -> true
    }
    val shown = if (relevant) state else ApkDownloadState.Idle
    val kind = when (shown) {
        is ApkDownloadState.Downloading, is ApkDownloadState.Verifying -> 1
        is ApkDownloadState.Ready -> 2
        else -> 0
    }

    AnimatedContent(
        targetState = kind,
        transitionSpec = { fadeIn(tween(220, delayMillis = 90)) togetherWith fadeOut(tween(90)) },
        modifier = modifier.fillMaxWidth(),
        label = "updateDownloadAction",
    ) { k ->
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            when (k) {
                1 -> ProgressPanel(shown, onCancel)
                2 -> Button(onClick = onInstall, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.settings_updates_install))
                }
                else -> {
                    if (shown is ApkDownloadState.Failed) {
                        Text(
                            text = stringResource(R.string.settings_updates_download_failed),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(bottom = 8.dp),
                        )
                    }
                    Button(onClick = onDownload, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.settings_updates_download))
                    }
                }
            }
        }
    }
}

@Composable
private fun ProgressPanel(state: ApkDownloadState, onCancel: () -> Unit) {
    val context = LocalContext.current
    val downloading = state as? ApkDownloadState.Downloading
    val fraction = when (state) {
        is ApkDownloadState.Downloading -> state.fraction
        else -> 1f
    }
    val animated = animateFloatAsState(
        targetValue = fraction.coerceAtLeast(0f),
        animationSpec = tween(durationMillis = 260, easing = LinearEasing),
        label = "apkProgress",
    )
    val track = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)
    val fill = MaterialTheme.colorScheme.primary

    Column(modifier = Modifier.fillMaxWidth()) {
        if (downloading != null && downloading.fraction < 0f) {
            LinearProgressIndicator(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(CircleShape),
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(CircleShape)
                    .background(track)
                    .drawBehind {
                        val width = size.width * animated.value
                        if (width > 0f) {
                            drawRoundRect(
                                color = fill,
                                size = Size(width, size.height),
                                cornerRadius = CornerRadius(size.height / 2f),
                            )
                        }
                    },
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            val label = if (downloading != null) {
                val pct = (downloading.fraction.coerceAtLeast(0f) * 100).toInt()
                val sizes = if (downloading.totalBytes > 0) {
                    Formatter.formatShortFileSize(context, downloading.downloadedBytes) + " / " +
                        Formatter.formatShortFileSize(context, downloading.totalBytes)
                } else {
                    Formatter.formatShortFileSize(context, downloading.downloadedBytes)
                }
                stringResource(R.string.download_status_downloading, pct) + " · " + sizes
            } else {
                stringResource(R.string.settings_updates_verifying)
            }
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f, fill = false),
            )
            if (downloading != null) {
                TextButton(onClick = onCancel) { Text(stringResource(R.string.action_cancel)) }
            }
        }
    }
}
