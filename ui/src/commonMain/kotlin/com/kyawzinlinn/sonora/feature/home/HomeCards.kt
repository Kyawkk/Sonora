package com.kyawzinlinn.sonora.feature.home

import com.kyawzinlinn.sonora.core.designsystem.resources.Res
import com.kyawzinlinn.sonora.core.designsystem.resources.home_radio_banner
import com.kyawzinlinn.sonora.core.designsystem.resources.home_radio_subtitle
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.animation.core.animate
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyHorizontalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.kyawzinlinn.sonora.feature.player.rememberArtworkAccentColor
import androidx.compose.ui.graphics.lerp
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kyawzinlinn.sonora.core.designsystem.component.ArtworkThumbnail
import com.kyawzinlinn.sonora.core.designsystem.component.EmptyState
import com.kyawzinlinn.sonora.core.designsystem.component.GenreCategory
import com.kyawzinlinn.sonora.core.designsystem.component.GenreCategoryCard
import com.kyawzinlinn.sonora.core.designsystem.component.SonoraGenreCategories
import com.kyawzinlinn.sonora.core.designsystem.component.SonoraAnimatedListItem
import com.kyawzinlinn.sonora.core.designsystem.component.ErrorState
import com.kyawzinlinn.sonora.core.designsystem.component.HomeLoadingSkeleton
import com.kyawzinlinn.sonora.core.designsystem.component.SectionHeader
import com.kyawzinlinn.sonora.core.designsystem.component.ShimmerBox
import com.kyawzinlinn.sonora.core.designsystem.component.SonoraPillTab
import com.kyawzinlinn.sonora.core.designsystem.component.TrackRow
import com.kyawzinlinn.sonora.core.designsystem.component.rememberShimmerProgress
import com.kyawzinlinn.sonora.core.designsystem.theme.SonoraIconSize
import com.kyawzinlinn.sonora.core.designsystem.theme.SonoraMotion
import com.kyawzinlinn.sonora.core.designsystem.theme.SonoraShapes
import com.kyawzinlinn.sonora.core.designsystem.theme.sonoraPressScale
import com.kyawzinlinn.sonora.core.designsystem.theme.SonoraSpacing
import com.kyawzinlinn.sonora.core.designsystem.theme.SonoraTheme
import com.kyawzinlinn.sonora.domain.model.PlaylistSummary
import com.kyawzinlinn.sonora.domain.model.SongItem
import com.kyawzinlinn.sonora.domain.repository.BrowseCategorySection
import com.kyawzinlinn.sonora.domain.repository.FavoriteArtist
import com.kyawzinlinn.sonora.ui.components.LocalMiniPlayerBottomPadding
import com.kyawzinlinn.sonora.domain.repository.HomeShelf
import com.kyawzinlinn.sonora.feature.detail.SmoothMixedArtworkCollage
import com.kyawzinlinn.sonora.feature.player.formatDurationMs
import com.kyawzinlinn.sonora.ui.components.TrackOverflowMenuButton
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import com.kyawzinlinn.sonora.domain.model.RadioStation
import com.kyawzinlinn.sonora.feature.radio.RadioStationTile
import com.kyawzinlinn.sonora.ui.motion.rememberSharedArtworkClick
import com.kyawzinlinn.sonora.ui.motion.sharedArtwork
import com.kyawzinlinn.sonora.ui.motion.sharedTitle
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.draw.drawBehind
import com.kyawzinlinn.sonora.ui.components.BlurredArtworkBackdrop
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.background
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.layout.Box
import kotlinx.coroutines.launch
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.ui.layout.layoutId
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.runtime.snapshotFlow
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import com.kyawzinlinn.sonora.ui.components.sonoraFrostedGlass
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.Dp

@Composable
fun SongCarouselCard(
    song: SongItem,
    isCurrent: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    Column(
        modifier = modifier
            .width(132.dp)
            .sonoraPressScale(interactionSource)
            .clip(SonoraShapes.medium)
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.foundation.LocalIndication.current,
                onClick = onClick,
            )
            .padding(bottom = SonoraSpacing.xxs),
    ) {
        ArtworkThumbnail(
            imageUrl = song.artworkUrl,
            contentDescription = song.title,
            size = 132.dp,
            shape = SonoraShapes.medium,
        )
        Spacer(modifier = Modifier.height(SonoraSpacing.xs))
        Text(
            text = song.title,
            style = MaterialTheme.typography.titleSmall,
            color = if (isCurrent) {
                MaterialTheme.colorScheme.secondary
            } else {
                MaterialTheme.colorScheme.onSurface
            },
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = song.artist,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun RadioQuickCard(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .sonoraPressScale(interactionSource, pressedScale = 0.98f)
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.foundation.LocalIndication.current,
                onClick = onClick,
            ),
        shape = SonoraShapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(
            modifier = Modifier.padding(SonoraSpacing.md),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(SonoraSpacing.sm),
        ) {
            Icon(
                imageVector = Icons.Rounded.Radio,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(Res.string.home_radio_banner),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = stringResource(Res.string.home_radio_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
fun PlaylistCarouselCard(
    playlist: PlaylistSummary,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    /** Unique on screen (include the row); enables the cover → page header transition. */
    sharedKey: String? = null,
    fillWidth: Boolean = false,
) {
    val handleClick = rememberSharedArtworkClick(
        targetId = playlist.id,
        sharedKey = sharedKey,
        artworkUrl = playlist.artworkUrl,
        title = playlist.title,
        onClick = onClick,
    )
    val interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    Column(
        modifier = modifier
            .then(if (fillWidth) Modifier.fillMaxWidth() else Modifier.width(SonoraIconSize.artworkLarge))
            .sonoraPressScale(interactionSource)
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.foundation.LocalIndication.current,
                onClick = handleClick,
            ),
    ) {
        val coverModifier = Modifier.sharedArtwork(sharedKey, SonoraShapes.medium)
        val mixedUrls = remember(playlist.artworkUrl, playlist.collageArtworkUrls) {
            if (playlist.artworkUrl.isNullOrBlank() && playlist.collageArtworkUrls.size >= 2) {
                val distinct = playlist.collageArtworkUrls.distinct().take(4)
                List(4) { distinct[it % distinct.size] }
            } else {
                emptyList()
            }
        }
        if (fillWidth) {
            val gridCoverModifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .then(coverModifier)
            if (mixedUrls.isNotEmpty()) {
                SmoothMixedArtworkCollage(
                    urls = mixedUrls,
                    size = SonoraIconSize.artworkLarge,
                    shape = SonoraShapes.medium,
                    fillContainer = true,
                    modifier = gridCoverModifier,
                )
            } else {
                ArtworkThumbnail(
                    imageUrl = playlist.artworkUrl,
                    contentDescription = playlist.title,
                    size = SonoraIconSize.artworkLarge,
                    shape = SonoraShapes.medium,
                    fillContainer = true,
                    modifier = gridCoverModifier,
                )
            }
        } else {
            if (mixedUrls.isNotEmpty()) {
                SmoothMixedArtworkCollage(
                    urls = mixedUrls,
                    size = SonoraIconSize.artworkLarge,
                    shape = SonoraShapes.medium,
                    modifier = coverModifier,
                )
            } else {
                ArtworkThumbnail(
                    imageUrl = playlist.artworkUrl,
                    contentDescription = playlist.title,
                    size = SonoraIconSize.artworkLarge,
                    shape = SonoraShapes.medium,
                    modifier = coverModifier,
                )
            }
        }
        Spacer(modifier = Modifier.height(SonoraSpacing.xs))
        Text(
            text = playlist.title,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.sharedTitle(sharedKey),
        )
        if (playlist.subtitle.isNotBlank()) {
            Text(
                text = playlist.subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
