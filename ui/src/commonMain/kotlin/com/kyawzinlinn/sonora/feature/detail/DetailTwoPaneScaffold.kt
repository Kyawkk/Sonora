package com.kyawzinlinn.sonora.feature.detail

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyawzinlinn.sonora.core.designsystem.component.ArtworkThumbnail
import com.kyawzinlinn.sonora.core.designsystem.component.verticalFadingEdge
import com.kyawzinlinn.sonora.core.designsystem.resources.Res
import com.kyawzinlinn.sonora.core.designsystem.resources.action_back
import com.kyawzinlinn.sonora.core.designsystem.theme.SonoraSpacing
import com.kyawzinlinn.sonora.ui.components.LocalContentGutter
import com.kyawzinlinn.sonora.ui.components.LocalMiniPlayerBottomPadding
import com.kyawzinlinn.sonora.ui.components.SonoraGlassStyle
import com.kyawzinlinn.sonora.ui.components.contentGutterFor
import com.kyawzinlinn.sonora.ui.components.sonoraTopBarGlass
import com.kyawzinlinn.sonora.ui.motion.sharedArtwork
import com.kyawzinlinn.sonora.ui.motion.sharedTitle
import dev.chrisbanes.haze.HazeProgressive
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import org.jetbrains.compose.resources.stringResource

/** Width at which detail pages switch to a pinned side panel next to the scrolling content. */
val DetailTwoPaneMinWidth = 840.dp
val DetailSidePaneWidth = 360.dp

/**
 * Wide-screen detail page (tablets, landscape, foldables): artwork, title and actions stay pinned
 * in a side panel while the content scrolls beside it. Phones keep [DetailMotionScaffold].
 */
@Composable
fun DetailTwoPaneScaffold(
    title: String,
    artworkUrl: String?,
    artworkShape: Shape,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    artworkSize: Dp = 220.dp,
    collageArtworkUrls: List<String> = emptyList(),
    sharedKey: String? = null,
    onRefresh: (() -> Unit)? = null,
    isRefreshing: Boolean = false,
    listState: LazyListState = rememberLazyListState(),
    heroStyle: Boolean = false,
    actionsContent: @Composable () -> Unit,
    /** Extra pinned content under the actions (for example an About text). */
    sidePaneExtra: @Composable () -> Unit = {},
    listContent: LazyListScope.() -> Unit,
) {
    val accent = LocalDetailAccentColor.current.takeOrElse { MaterialTheme.colorScheme.primary }
    val bg = MaterialTheme.colorScheme.background
    val topBarHaze = rememberHazeState()
    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val glassAfterPx = with(androidx.compose.ui.platform.LocalDensity.current) { 36.dp.toPx() }
    val page: @Composable () -> Unit = {
        Box(modifier = Modifier.fillMaxSize()) {
        Row(modifier = Modifier.fillMaxSize().hazeSource(topBarHaze)) {
            // Pinned side panel. Content inside it has no centring gutter.
            CompositionLocalProvider(LocalContentGutter provides 0.dp) {
                Column(
                    modifier = Modifier
                        .width(DetailSidePaneWidth)
                        .fillMaxSize()
                        .then(if (heroStyle) Modifier else Modifier.statusBarsPadding())
                        .verticalScroll(rememberScrollState())
                        .padding(bottom = SonoraSpacing.lg + LocalMiniPlayerBottomPadding.current),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    if (heroStyle) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(310.dp + statusBarTop),
                        ) {
                            val coverModifier = Modifier
                                .fillMaxSize()
                                .sharedArtwork(sharedKey, androidx.compose.ui.graphics.RectangleShape)
                                .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                                .drawWithCache {
                                    val vFade = Brush.verticalGradient(
                                        0.0f to Color.Black,
                                        0.50f to Color.Black,
                                        0.82f to Color.Black.copy(alpha = 0.35f),
                                        1.0f to Color.Transparent,
                                    )
                                    val hFade = Brush.horizontalGradient(
                                        0.0f to Color.Black,
                                        0.86f to Color.Black,
                                        1.0f to Color.Transparent,
                                    )
                                    onDrawWithContent {
                                        drawContent()
                                        drawRect(brush = vFade, blendMode = BlendMode.DstIn)
                                        drawRect(brush = hFade, blendMode = BlendMode.DstIn)
                                    }
                                }
                            if (artworkUrl.isNullOrBlank() && collageArtworkUrls.size >= 4) {
                                SmoothMixedArtworkCollage(
                                    urls = collageArtworkUrls,
                                    size = 440.dp,
                                    shape = androidx.compose.ui.graphics.RectangleShape,
                                    fillContainer = true,
                                    modifier = coverModifier,
                                )
                            } else {
                                ArtworkThumbnail(
                                    imageUrl = artworkUrl,
                                    contentDescription = title,
                                    size = 440.dp,
                                    shape = androidx.compose.ui.graphics.RectangleShape,
                                    modifier = coverModifier,
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(100.dp)
                                    .background(
                                        Brush.verticalGradient(
                                            0f to Color.Black.copy(alpha = 0.34f),
                                            1f to Color.Transparent,
                                        ),
                                    ),
                            )
                            Column(
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .fillMaxWidth()
                                    .padding(horizontal = SonoraSpacing.lg, vertical = SonoraSpacing.sm),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Text(
                                    text = title,
                                    style = MaterialTheme.typography.headlineMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = (-0.3).sp,
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    textAlign = TextAlign.Center,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.sharedTitle(sharedKey),
                                )
                                if (!subtitle.isNullOrBlank()) {
                                    Text(
                                        text = subtitle,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.padding(top = 4.dp),
                                    )
                                }
                            }
                        }
                    } else {
                        Spacer(Modifier.height(56.dp))
                        Spacer(Modifier.height(SonoraSpacing.xs))
                        val coverModifier = Modifier
                            .sharedArtwork(sharedKey, artworkShape)
                            .shadow(
                                elevation = 28.dp,
                                shape = artworkShape,
                                ambientColor = accent,
                                spotColor = accent,
                            )
                        if (artworkUrl.isNullOrBlank() && collageArtworkUrls.size >= 4) {
                            SmoothMixedArtworkCollage(
                                urls = collageArtworkUrls,
                                size = artworkSize,
                                shape = artworkShape,
                                modifier = coverModifier,
                            )
                        } else {
                            ArtworkThumbnail(
                                imageUrl = artworkUrl,
                                contentDescription = title,
                                size = artworkSize,
                                shape = artworkShape,
                                modifier = coverModifier,
                            )
                        }
                        Spacer(Modifier.height(SonoraSpacing.md))
                        Text(
                            text = title,
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = (-0.3).sp,
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .padding(horizontal = SonoraSpacing.lg)
                                .sharedTitle(sharedKey),
                        )
                        if (!subtitle.isNullOrBlank()) {
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = SonoraSpacing.lg, vertical = 4.dp),
                            )
                        }
                    }
                    Spacer(Modifier.height(SonoraSpacing.sm))
                    Box(modifier = Modifier.padding(horizontal = SonoraSpacing.sm)) { actionsContent() }
                    Spacer(Modifier.height(SonoraSpacing.md))
                    sidePaneExtra()
                }
            }
            // Scrolling content, centred within its own width, fading smoothly under the status bar.
            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxSize(),
            ) {
                CompositionLocalProvider(LocalContentGutter provides contentGutterFor(maxWidth)) {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        contentPadding = PaddingValues(
                            top = statusBarTop + SonoraSpacing.lg,
                            bottom = SonoraSpacing.lg + LocalMiniPlayerBottomPadding.current,
                        ),
                        content = listContent,
                    )
                }
            }
        }
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .height(statusBarTop + 44.dp)
                .sonoraTopBarGlass(
                    hazeState = topBarHaze,
                    scrollProgressProvider = {
                        if (listState.firstVisibleItemIndex > 0) 1f
                        else (listState.firstVisibleItemScrollOffset / glassAfterPx)
                    },
                    tintColor = Color.Transparent,
                ),
        )
        IconButton(
            onClick = onBackClick,
            modifier = Modifier
                .align(Alignment.TopStart)
                .statusBarsPadding()
                .padding(start = 4.dp, top = 8.dp),
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = stringResource(Res.string.action_back),
            )
        }
        }
    }
    if (onRefresh == null) page() else DetailPullToRefresh(isRefreshing = isRefreshing, onRefresh = onRefresh) { page() }
}
