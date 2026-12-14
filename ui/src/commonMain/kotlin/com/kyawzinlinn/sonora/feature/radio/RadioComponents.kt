package com.kyawzinlinn.sonora.feature.radio

import com.kyawzinlinn.sonora.core.designsystem.resources.Res
import com.kyawzinlinn.sonora.core.designsystem.resources.radio_like
import com.kyawzinlinn.sonora.core.designsystem.resources.radio_live_badge
import com.kyawzinlinn.sonora.core.designsystem.resources.radio_unlike
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import dev.chrisbanes.haze.hazeEffect
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.materials.HazeMaterials
import dev.chrisbanes.haze.rememberHazeState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.compose.AsyncImagePainter
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.kyawzinlinn.sonora.core.designsystem.component.ShimmerBox
import com.kyawzinlinn.sonora.core.designsystem.component.rememberShimmerProgress
import com.kyawzinlinn.sonora.core.designsystem.component.PlayingEqualizerBars
import com.kyawzinlinn.sonora.core.designsystem.theme.SonoraSpacing
import com.kyawzinlinn.sonora.domain.model.RadioStation
import com.kyawzinlinn.sonora.feature.player.rememberArtworkAccentColor

private val LiveRed = Color(0xFFE53935)

/** First genre of a station, e.g. "Pop, Rock, Oldies" → "Pop". Used for filter chips. */
fun RadioStation.primaryGenre(other: String): String =
    genre.split(',').firstOrNull()?.trim().orEmpty().ifEmpty { other }

/**
 * A station logo on a card framed in the logo's own colours. Logos are often transparent PNGs,
 * so they sit whole on a white inset panel instead of being cropped like album art.
 */
@Composable
fun StationLogo(
    station: RadioStation,
    modifier: Modifier = Modifier,
    corner: Dp = 20.dp,
    isPlaying: Boolean = false,
) {
    val accent = rememberArtworkAccentColor(
        imageUrl = station.imageUrl.ifBlank { null },
        fallbackColor = MaterialTheme.colorScheme.primary,
    )
    val outer = RoundedCornerShape(corner)
    val inner = RoundedCornerShape((corner.value * 0.65f).dp)
    Box(
        modifier = modifier
            .shadow(if (isPlaying) 14.dp else 8.dp, outer, ambientColor = accent, spotColor = accent)
            .clip(outer)
            .background(
                Brush.linearGradient(
                    listOf(
                        lerp(accent, Color.White, 0.15f),
                        lerp(accent, Color.Black, 0.35f),
                    ),
                ),
            )
            .then(if (isPlaying) Modifier.border(2.dp, LiveRed, outer) else Modifier)
            .padding(10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(inner)
                .background(Color.White),
            contentAlignment = Alignment.Center,
        ) {
            if (station.imageUrl.isBlank()) {
                Icon(
                    imageVector = Icons.Rounded.Radio,
                    contentDescription = null,
                    tint = Color(0xFF9AA0AE),
                    modifier = Modifier.size(36.dp),
                )
            } else {
                var loaded by remember(station.imageUrl) { mutableStateOf(false) }
                val shimmer = rememberShimmerProgress()
                // Logo fades in over the shimmer instead of popping.
                val logoAlpha by animateFloatAsState(
                    targetValue = if (loaded) 1f else 0f,
                    animationSpec = tween(280),
                    label = "stationLogoFade",
                )
                if (logoAlpha < 1f) {
                    ShimmerBox(progress = shimmer, modifier = Modifier.fillMaxSize(), shape = inner)
                }
                AsyncImage(
                    model = station.imageUrl,
                    contentDescription = station.name,
                    contentScale = ContentScale.Fit,
                    onState = { loaded = it is AsyncImagePainter.State.Success },
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(10.dp)
                        .graphicsLayer { alpha = logoAlpha },
                )
            }
        }
    }
}

/** Red pill with a pulsing dot (the station that's on air right now). */
@Composable
fun LiveBadge(modifier: Modifier = Modifier) {
    val pulse = rememberInfiniteTransition(label = "livePulse")
    val dotAlpha by pulse.animateFloat(
        initialValue = 1f,
        targetValue = 0.25f,
        animationSpec = infiniteRepeatable(tween(700), RepeatMode.Reverse),
        label = "liveDot",
    )
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(LiveRed)
            .padding(horizontal = 7.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .graphicsLayer { alpha = dotAlpha }
                .clip(CircleShape)
                .background(Color.White),
        )
        Text(
            text = stringResource(Res.string.radio_live_badge),
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = Color.White,
        )
    }
}

/** Quiet "LIVE" chip for stations that aren't playing: every station is a live stream. */
@Composable
private fun LiveChip(modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(Color.Black.copy(alpha = 0.55f))
            .padding(horizontal = 6.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Box(
            modifier = Modifier
                .size(5.dp)
                .clip(CircleShape)
                .background(LiveRed),
        )
        Text(
            text = stringResource(Res.string.radio_live_badge),
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = Color.White,
        )
    }
}

/**
 * Station card: logo framed in its own colours, a LIVE chip, a play button (equalizer while
 * playing), name and genre. Optional like button on the radio screen.
 */
@Composable
fun RadioStationTile(
    station: RadioStation,
    isPlaying: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onToggleLike: (() -> Unit)? = null,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.96f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "radioTilePress",
    )

    val cardHaze = rememberHazeState()
    Column(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clickable(interactionSource = interaction, indication = LocalIndication.current, onClick = onClick),
    ) {
        Box {
            StationLogo(
                station = station,
                isPlaying = isPlaying,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .hazeSource(state = cardHaze),
            )
            // Top-start: LIVE (pulsing red when it's the one playing).
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(14.dp),
            ) {
                if (isPlaying) LiveBadge() else LiveChip()
            }
            // Bottom-end: play button, or equalizer while playing.
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(14.dp)
                    .size(32.dp)
                    .shadow(4.dp, CircleShape)
                    .clip(CircleShape)
                    .background(if (isPlaying) LiveRed else Color.White),
                contentAlignment = Alignment.Center,
            ) {
                AnimatedContent(
                    targetState = isPlaying,
                    transitionSpec = {
                        (fadeIn(tween(180)) + scaleIn(tween(180), initialScale = 0.7f)) togetherWith
                            (fadeOut(tween(120)) + scaleOut(tween(120), targetScale = 0.7f))
                    },
                    label = "radioPlayState",
                ) { playing ->
                    if (playing) {
                        PlayingEqualizerBars(color = Color.White)
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            tint = Color(0xFF16161E),
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
            if (onToggleLike != null) {
                IconButton(
                    onClick = onToggleLike,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(14.dp)
                        .size(32.dp)
                        .clip(CircleShape)
                        .hazeEffect(
                            state = cardHaze,
                            style = HazeMaterials.thin(),
                        )
                        .background(Color.Black.copy(alpha = 0.20f)),
                ) {
                    Icon(
                        imageVector = if (station.isLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = stringResource(
                            if (station.isLiked) Res.string.radio_unlike else Res.string.radio_like,
                        ),
                        tint = if (station.isLiked) LiveRed else Color.White,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }
        Spacer(Modifier.height(SonoraSpacing.xs))
        Text(
            text = station.name,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = if (isPlaying) FontWeight.Bold else FontWeight.Medium,
            color = if (isPlaying) LiveRed else MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = station.genre,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** Placeholder for the whole Radio page while the station list is loading. */
@Composable
fun RadioLoadingSkeleton(modifier: Modifier = Modifier) {
    val shimmer = rememberShimmerProgress()
    androidx.compose.foundation.lazy.grid.LazyVerticalGrid(
        columns = androidx.compose.foundation.lazy.grid.GridCells.Adaptive(minSize = 148.dp),
        userScrollEnabled = false,
        horizontalArrangement = Arrangement.spacedBy(SonoraSpacing.md),
        verticalArrangement = Arrangement.spacedBy(SonoraSpacing.lg),
        modifier = modifier,
    ) {
        item(key = "sk_hero", span = { androidx.compose.foundation.lazy.grid.GridItemSpan(maxLineSpan) }) {
            ShimmerBox(progress = shimmer, shape = RoundedCornerShape(24.dp), modifier = Modifier.fillMaxWidth().height(120.dp))
        }
        item(key = "sk_chips", span = { androidx.compose.foundation.lazy.grid.GridItemSpan(maxLineSpan) }) {
            Row(horizontalArrangement = Arrangement.spacedBy(SonoraSpacing.xs)) {
                repeat(4) {
                    ShimmerBox(progress = shimmer, shape = CircleShape, modifier = Modifier.size(width = 72.dp, height = 36.dp))
                }
            }
        }
        item(key = "sk_hdr", span = { androidx.compose.foundation.lazy.grid.GridItemSpan(maxLineSpan) }) {
            ShimmerBox(progress = shimmer, modifier = Modifier.size(width = 140.dp, height = 24.dp))
        }
        items(count = 8, key = { "sk_tile_$it" }) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ShimmerBox(progress = shimmer, shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth().aspectRatio(1f))
                ShimmerBox(progress = shimmer, modifier = Modifier.fillMaxWidth(0.7f).height(14.dp))
            }
        }
    }
}
