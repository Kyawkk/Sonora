package com.kyawzinlinn.sonora.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntOffsetAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.LaptopMac
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.kyawzinlinn.sonora.core.designsystem.theme.SonoraSpacing
import com.kyawzinlinn.sonora.data.importexport.NearbyDevice
import com.kyawzinlinn.sonora.data.importexport.PushOfferStatus
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlinx.coroutines.launch

/**
 * Premium AirDrop / Quick Share style radar pulse + sweep indicator tinted to the active
 * MaterialTheme primary color so it matches Android dynamic colors, Desktop, and iOS.
 */
@Composable
fun NearbyRadarPulse(
    modifier: Modifier = Modifier,
    size: Dp = 76.dp,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    centerIcon: ImageVector = Icons.Rounded.Wifi,
    showSweep: Boolean = true,
) {
    val transition = rememberInfiniteTransition(label = "nearbyRadar")
    val sweepAngle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "radarSweep",
    )
    val pulse1 by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "radarPulse1",
    )
    val pulse2 by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2400, delayMillis = 800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "radarPulse2",
    )
    val pulse3 by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2400, delayMillis = 1600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "radarPulse3",
    )

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val maxRadius = this.size.minDimension / 2f
            val innerRadius = maxRadius * 0.34f

            // Subtle concentric guide rings
            listOf(0.55f, 0.80f, 1.0f).forEach { fraction ->
                drawCircle(
                    color = accentColor.copy(alpha = 0.12f),
                    radius = maxRadius * fraction,
                    style = Stroke(width = 1.dp.toPx()),
                )
            }

            // Staggered expanding pulse rings
            listOf(pulse1, pulse2, pulse3).forEach { progress ->
                val radius = innerRadius + (maxRadius - innerRadius) * progress
                val alpha = (1f - progress) * 0.42f
                drawCircle(
                    color = accentColor.copy(alpha = alpha),
                    radius = radius,
                    style = Stroke(width = 1.5.dp.toPx()),
                )
            }

            // Rotating radar sweep sector
            if (showSweep) {
                rotate(degrees = sweepAngle) {
                    drawCircle(
                        brush = Brush.sweepGradient(
                            0.0f to Color.Transparent,
                            0.72f to Color.Transparent,
                            0.94f to accentColor.copy(alpha = 0.20f),
                            1.0f to accentColor.copy(alpha = 0.42f),
                        ),
                        radius = maxRadius,
                    )
                }
            }
        }

        val badgeSize = size * 0.42f
        Box(
            modifier = Modifier
                .size(badgeSize)
                .clip(CircleShape)
                .background(accentColor.copy(alpha = 0.16f))
                .border(1.dp, accentColor.copy(alpha = 0.38f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = centerIcon,
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(badgeSize * 0.56f),
            )
        }
    }
}

@Composable
fun NearbyRadarSearchingRow(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    centerIcon: ImageVector = Icons.Rounded.Wifi,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = SonoraSpacing.xs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(SonoraSpacing.md),
    ) {
        NearbyRadarPulse(
            size = 64.dp,
            centerIcon = centerIcon,
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/**
 * Interactive AirDrop-style radar: shows the sweeping radar and places discovered [devices]
 * directly on the radar ring so the user can tap any device to send.
 */
@Composable
fun InteractiveNearbyRadar(
    devices: List<NearbyDevice>,
    deviceStatuses: Map<String, PushOfferStatus>,
    onDeviceClick: (NearbyDevice) -> Unit,
    modifier: Modifier = Modifier,
    radarSize: Dp = 248.dp,
) {
    val primary = MaterialTheme.colorScheme.primary
    val errorColor = MaterialTheme.colorScheme.error
    val errorContainer = MaterialTheme.colorScheme.errorContainer
    val onErrorContainer = MaterialTheme.colorScheme.onErrorContainer
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(SonoraSpacing.sm),
    ) {
        BoxWithConstraints(
            modifier = Modifier.size(radarSize),
            contentAlignment = Alignment.Center,
        ) {
            NearbyRadarPulse(
                size = radarSize,
                accentColor = primary,
                showSweep = true,
            )

            val orbitRadiusPx = with(androidx.compose.ui.platform.LocalDensity.current) {
                (radarSize * 0.40f).toPx()
            }

            devices.forEachIndexed { index, device ->
                val deviceKey = device.instanceId.ifBlank { device.ip }
                key(deviceKey) {
                    val angleRad = (-PI / 2.0) + (2.0 * PI * index / devices.size.coerceAtLeast(1))
                    val targetDx = (orbitRadiusPx * cos(angleRad)).roundToInt()
                    val targetDy = (orbitRadiusPx * sin(angleRad)).roundToInt()
                    val animatedOffset by animateIntOffsetAsState(
                        targetValue = IntOffset(targetDx, targetDy),
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioNoBouncy,
                            stiffness = Spring.StiffnessMediumLow,
                        ),
                        label = "radarDeviceOffset_$deviceKey",
                    )

                    val appearAlpha = remember { Animatable(0f) }
                    val appearScale = remember { Animatable(0.45f) }
                    LaunchedEffect(deviceKey) {
                        launch {
                            appearAlpha.animateTo(
                                targetValue = 1f,
                                animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
                            )
                        }
                        launch {
                            appearScale.animateTo(
                                targetValue = 1f,
                                animationSpec = spring(
                                    dampingRatio = Spring.DampingRatioMediumBouncy,
                                    stiffness = Spring.StiffnessMediumLow,
                                ),
                            )
                        }
                    }

                    val status = deviceStatuses[device.ip]
                    val isSending = status == PushOfferStatus.SENDING
                    val isDeclined = status == PushOfferStatus.DECLINED

                    val circleBg by animateColorAsState(
                        targetValue = when (status) {
                            PushOfferStatus.ACCEPTED -> primary
                            PushOfferStatus.DECLINED, PushOfferStatus.FAILED -> errorContainer
                            else -> MaterialTheme.colorScheme.surfaceContainerHigh
                        },
                        animationSpec = tween(durationMillis = 200),
                        label = "radarBg_$deviceKey",
                    )
                    val circleBorder by animateColorAsState(
                        targetValue = when (status) {
                            PushOfferStatus.ACCEPTED -> primary
                            PushOfferStatus.DECLINED, PushOfferStatus.FAILED -> errorColor
                            PushOfferStatus.SENDING -> primary
                            null -> primary.copy(alpha = 0.55f)
                        },
                        animationSpec = tween(durationMillis = 200),
                        label = "radarBorder_$deviceKey",
                    )

                    Column(
                        modifier = Modifier
                            .offset { animatedOffset }
                            .graphicsLayer {
                                alpha = appearAlpha.value
                                scaleX = appearScale.value
                                scaleY = appearScale.value
                            }
                            .widthIn(max = 116.dp)
                            .clip(androidx.compose.foundation.shape.RoundedCornerShape(16.dp))
                            .clickable(enabled = !isSending) { onDeviceClick(device) }
                            .padding(4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = circleBg,
                            shadowElevation = 6.dp,
                            modifier = Modifier
                                .size(48.dp)
                                .border(
                                    width = 1.5.dp,
                                    color = circleBorder,
                                    shape = CircleShape,
                                ),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                when (status) {
                                    PushOfferStatus.SENDING -> CircularProgressIndicator(
                                        modifier = Modifier.size(20.dp),
                                        strokeWidth = 2.dp,
                                        color = primary,
                                    )
                                    PushOfferStatus.ACCEPTED -> Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = "Accepted",
                                        tint = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.size(22.dp),
                                    )
                                    PushOfferStatus.DECLINED, PushOfferStatus.FAILED -> Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = if (isDeclined) "Declined" else "Failed",
                                        tint = onErrorContainer,
                                        modifier = Modifier.size(22.dp),
                                    )
                                    null -> Icon(
                                        imageVector = if (device.platform.equals("Desktop", ignoreCase = true)) {
                                            Icons.Rounded.LaptopMac
                                        } else {
                                            Icons.Rounded.Smartphone
                                        },
                                        contentDescription = device.deviceName,
                                        tint = primary,
                                        modifier = Modifier.size(22.dp),
                                    )
                                }
                            }
                        }

                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.88f),
                        ) {
                            val label = when (status) {
                                PushOfferStatus.SENDING -> "Sending…"
                                PushOfferStatus.ACCEPTED -> "Accepted"
                                PushOfferStatus.DECLINED -> "Declined"
                                PushOfferStatus.FAILED -> "Failed"
                                null -> device.deviceName
                            }
                            val labelColor by animateColorAsState(
                                targetValue = when (status) {
                                    PushOfferStatus.ACCEPTED -> primary
                                    PushOfferStatus.DECLINED, PushOfferStatus.FAILED -> errorColor
                                    PushOfferStatus.SENDING -> primary
                                    null -> MaterialTheme.colorScheme.onSurface
                                },
                                animationSpec = tween(durationMillis = 200),
                                label = "radarLabelColor_$deviceKey",
                            )
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = labelColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            )
                        }
                    }
                }
            }
        }

        val footerText = when {
            devices.isEmpty() -> "Searching for nearby Sonora devices on Wi-Fi…"
            deviceStatuses.values.any { it == PushOfferStatus.SENDING } -> "Waiting for receiver to accept…"
            else -> "Tap a device on the radar to send"
        }
        Text(
            text = footerText,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}
