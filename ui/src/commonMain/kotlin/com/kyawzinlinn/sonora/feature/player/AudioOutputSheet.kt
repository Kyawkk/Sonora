package com.kyawzinlinn.sonora.feature.player

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BluetoothAudio
import androidx.compose.material.icons.rounded.Cast
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Speaker
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material.icons.rounded.Usb
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.kyawzinlinn.sonora.core.designsystem.theme.SonoraShapes
import com.kyawzinlinn.sonora.core.designsystem.theme.SonoraSpacing
import com.kyawzinlinn.sonora.playback.model.AudioOutputHolder
import com.kyawzinlinn.sonora.playback.model.AudioOutputKind
import com.kyawzinlinn.sonora.ui.components.SonoraGlassSheet
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AudioOutputSheet(
    onOpenSystemCast: () -> Unit,
    onDismiss: () -> Unit,
) {
    val devices by AudioOutputHolder.devices.collectAsState()
    val selectedId by AudioOutputHolder.selectedDeviceId.collectAsState()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        AudioOutputHolder.refresh()
    }

    fun closeThen(action: () -> Unit) {
        scope.launch { sheetState.hide() }.invokeOnCompletion {
            onDismiss()
            action()
        }
    }

    SonoraGlassSheet(
        onDismiss = onDismiss,
        sheetState = sheetState,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = SonoraSpacing.lg)
                .padding(bottom = SonoraSpacing.xl),
            verticalArrangement = Arrangement.spacedBy(SonoraSpacing.sm),
        ) {
            Text(
                text = "Audio Output",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = "Select where Sonora routes playback audio",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(SonoraSpacing.xxs))

            OutputDeviceRow(
                icon = Icons.Rounded.Speaker,
                title = "System Default (Auto)",
                subtitle = "Follow Android's active media output route",
                selected = selectedId == null,
                onClick = {
                    AudioOutputHolder.selectDevice(null)
                    onDismiss()
                },
            )

            devices.forEach { device ->
                val icon = when (device.kind) {
                    AudioOutputKind.BLUETOOTH -> Icons.Rounded.BluetoothAudio
                    AudioOutputKind.WIRED -> Icons.Rounded.Headphones
                    AudioOutputKind.USB_DAC -> Icons.Rounded.Usb
                    AudioOutputKind.HDMI -> Icons.Rounded.Tv
                    AudioOutputKind.SPEAKER, AudioOutputKind.OTHER -> Icons.Rounded.Speaker
                }
                val ratesLabel = device.sampleRatesHz
                    .distinct()
                    .sorted()
                    .takeLast(4)
                    .joinToString(" / ") { hz ->
                        val khz = (hz / 100f).roundToInt() / 10f
                        if (khz % 1f == 0f) "${khz.toInt()} kHz" else "$khz kHz"
                    }
                val subtitle = listOfNotNull(
                    device.typeLabel,
                    ratesLabel.takeIf { it.isNotBlank() },
                ).joinToString(" · ")

                OutputDeviceRow(
                    icon = icon,
                    title = device.name,
                    subtitle = subtitle,
                    selected = selectedId == device.id,
                    onClick = {
                        AudioOutputHolder.selectDevice(device.id)
                        onDismiss()
                    },
                )
            }

            Spacer(modifier = Modifier.height(SonoraSpacing.xs))
            OutlinedButton(
                onClick = { closeThen(onOpenSystemCast) },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Cast,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.size(6.dp))
                Text("System Cast & Wireless Display")
            }
        }
    }
}

@Composable
private fun OutputDeviceRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = SonoraShapes.medium,
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.7f)
        },
        border = BorderStroke(
            width = if (selected) 1.dp else 0.5.dp,
            color = if (selected) {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
            } else {
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
            },
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = SonoraSpacing.md, vertical = SonoraSpacing.sm),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(SonoraSpacing.sm),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (selected) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = "Selected",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}
