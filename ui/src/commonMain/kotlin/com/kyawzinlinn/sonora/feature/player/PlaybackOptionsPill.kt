package com.kyawzinlinn.sonora.feature.player

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.kyawzinlinn.sonora.core.designsystem.resources.Res
import com.kyawzinlinn.sonora.core.designsystem.resources.player_playback_speed
import com.kyawzinlinn.sonora.core.designsystem.resources.player_sleep_timer
import com.kyawzinlinn.sonora.core.designsystem.resources.player_sleep_timer_end_of_song
import com.kyawzinlinn.sonora.core.designsystem.theme.SonoraSpacing
import org.jetbrains.compose.resources.stringResource
import kotlin.math.abs
import kotlin.math.roundToInt

/** "1.25x", "1x", "0.5x" — locale-independent, trailing zeros trimmed. */
fun formatSpeed(speed: Float): String {
    val hundredths = (speed * 100).roundToInt()
    val text = "${hundredths / 100}.${(hundredths % 100).toString().padStart(2, '0')}"
    return text.trimEnd('0').trimEnd('.') + "x"
}

/**
 * Small pill under the transport controls showing the active speed and/or remaining sleep time.
 * Tapping it opens [PlaybackOptionsSheet]. Hidden when both are at their defaults.
 */
@Composable
fun PlaybackOptionsPill(
    playbackSpeed: Float,
    sleepTimerRemainingMs: Long?,
    sleepTimerEndOfSong: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val speedActive = abs(playbackSpeed - 1f) > 0.01f
    val timerActive = sleepTimerRemainingMs != null || sleepTimerEndOfSong
    AnimatedVisibility(visible = speedActive || timerActive, modifier = modifier) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f),
            modifier = Modifier.clickable(onClick = onClick),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = SonoraSpacing.sm, vertical = SonoraSpacing.xxs),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(SonoraSpacing.xs),
            ) {
                if (speedActive) {
                    Icon(
                        Icons.Rounded.Speed,
                        contentDescription = stringResource(Res.string.player_playback_speed),
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = formatSpeed(playbackSpeed),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }
                if (timerActive) {
                    Icon(
                        Icons.Rounded.Timer,
                        contentDescription = stringResource(Res.string.player_sleep_timer),
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = sleepTimerRemainingMs?.let(::formatDurationMs)
                            ?: stringResource(Res.string.player_sleep_timer_end_of_song),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }
            }
        }
    }
}
