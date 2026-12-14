package com.kyawzinlinn.sonora.feature.detail

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.AnimationState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateTo
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import com.kyawzinlinn.sonora.ui.components.LocalHazeState
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.layoutId
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.unit.sp
import com.kyawzinlinn.sonora.ui.components.LocalMiniPlayerBottomPadding
import androidx.constraintlayout.compose.CurveFit
import androidx.constraintlayout.compose.Dimension
import androidx.constraintlayout.compose.ExperimentalMotionApi
import androidx.constraintlayout.compose.MotionLayout
import androidx.constraintlayout.compose.MotionScene
import com.kyawzinlinn.sonora.R
import com.kyawzinlinn.sonora.core.designsystem.component.ArtworkThumbnail
import com.kyawzinlinn.sonora.core.designsystem.theme.SonoraSpacing
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.text.font.FontWeight
import com.kyawzinlinn.sonora.feature.player.rememberArtworkAccentColor
import androidx.compose.foundation.layout.BoxWithConstraints
import com.kyawzinlinn.sonora.ui.components.LocalContentGutter
import com.kyawzinlinn.sonora.ui.components.contentGutterFor
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import com.kyawzinlinn.sonora.ui.motion.sharedArtwork
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.items
import com.kyawzinlinn.sonora.core.designsystem.component.ShimmerBox
import com.kyawzinlinn.sonora.core.designsystem.component.rememberShimmerProgress
import com.kyawzinlinn.sonora.core.designsystem.theme.SonoraShapes
import com.kyawzinlinn.sonora.ui.components.contentColumn
import com.kyawzinlinn.sonora.ui.motion.PendingArtwork
import com.kyawzinlinn.sonora.ui.components.ImmersiveArtworkBackground
import com.kyawzinlinn.sonora.ui.components.ImmersiveArtworkTheme
import com.kyawzinlinn.sonora.ui.components.LightSystemBarIconsWhile

@Composable
fun DetailAtmosphericBackdrop(
    artworkUrl: String?,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val accent = rememberArtworkAccentColor(
        imageUrl = artworkUrl,
        fallbackColor = MaterialTheme.colorScheme.primary,
    )
    // Same immersive album-art look as Now Playing: always dark, tinted by the artwork, with
    // white status-bar icons while the page is showing.
    LightSystemBarIconsWhile()
    ImmersiveArtworkTheme(accent = accent) {
        Box(modifier = modifier.fillMaxSize()) {
            // Blurred cover + artwork glow + transparent dark gradient. A little deeper at the
            // bottom than Now Playing, because long track lists sit there.
            ImmersiveArtworkBackground(
                artworkUrl = artworkUrl,
                accent = accent,
                bottomShade = 0.8f,
            )
            CompositionLocalProvider(LocalDetailAccentColor provides accent) {
                content()
            }
        }
    }
}

@Composable
fun DetailMotionScaffold(
    title: String,
    artworkUrl: String?,
    artworkShape: Shape,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    artworkSize: Dp = 200.dp,
    expandedHeight: Dp = Dp.Unspecified,
    collapsedHeight: Dp = 64.dp,
    listState: LazyListState = rememberLazyListState(),
    actionsContent: @Composable (progress: Float) -> Unit,
    /** False when the page has nothing to act on: the header drops the buttons' space. */
    hasActions: Boolean = true,
    /** Shared-element key of the card that opened this page, so its artwork flies into the header. */
    sharedKey: String? = null,
    /** Pass to enable pull-to-refresh on the page. */
    onRefresh: (() -> Unit)? = null,
    isRefreshing: Boolean = false,
    listContent: LazyListScope.() -> Unit,
) {
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        // Responsive sizing: a little larger on tablets, never more than about a third of the
        // screen height (landscape phones) or 60 % of its width (narrow phones).
        val responsiveArt = (if (maxWidth >= 840.dp) artworkSize * 1.15f else artworkSize)
            .coerceAtMost(maxHeight * 0.34f)
            .coerceAtMost(maxWidth * 0.6f)
            .coerceAtLeast(96.dp)
        val responsiveHeight = if (expandedHeight != Dp.Unspecified) {
            expandedHeight
        } else {
            defaultExpandedHeight(responsiveArt, hasSubtitle = !subtitle.isNullOrBlank(), hasActions = hasActions)
        }
        CompositionLocalProvider(LocalContentGutter provides contentGutterFor(maxWidth)) {
            val page: @Composable () -> Unit = {
                DetailMotionScaffoldContent(
                    sharedKey = sharedKey,
                    title = title,
                    artworkUrl = artworkUrl,
                    artworkShape = artworkShape,
                    onBackClick = onBackClick,
                    subtitle = subtitle,
                    artworkSize = responsiveArt,
                    expandedHeight = responsiveHeight,
                    collapsedHeight = collapsedHeight,
                    listState = listState,
                    actionsContent = actionsContent,
                    listContent = listContent,
                )
            }
            if (onRefresh == null) {
                page()
            } else {
                DetailPullToRefresh(isRefreshing = isRefreshing, onRefresh = onRefresh) { page() }
            }
        }
    }
}

@Composable
private fun DetailMotionScaffoldContent(
    sharedKey: String?,
    title: String,
    artworkUrl: String?,
    artworkShape: Shape,
    onBackClick: () -> Unit,
    subtitle: String?,
    artworkSize: Dp,
    expandedHeight: Dp,
    collapsedHeight: Dp,
    listState: LazyListState,
    actionsContent: @Composable (progress: Float) -> Unit,
    listContent: LazyListScope.() -> Unit,
) {
    val density = LocalDensity.current
    val maxCollapsePx = with(density) { (expandedHeight - collapsedHeight).toPx() }.coerceAtLeast(1f)
    var collapseOffsetPx by remember { mutableFloatStateOf(0f) }

    val nestedScrollConnection = remember(maxCollapsePx) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                val delta = available.y
                if (delta < 0f && collapseOffsetPx < maxCollapsePx) {
                    val prev = collapseOffsetPx
                    val next = (prev - delta).coerceIn(0f, maxCollapsePx)
                    collapseOffsetPx = next
                    return Offset(0f, prev - next)
                }
                return Offset.Zero
            }

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource,
            ): Offset {
                val delta = available.y
                if (delta > 0f && collapseOffsetPx > 0f) {
                    val prev = collapseOffsetPx
                    val next = (prev - delta).coerceIn(0f, maxCollapsePx)
                    collapseOffsetPx = next
                    return Offset(0f, prev - next)
                }
                return Offset.Zero
            }

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                val current = collapseOffsetPx
                if (current > 0f && current < maxCollapsePx) {
                    val target = when {
                        available.y < -400f -> maxCollapsePx
                        available.y > 400f -> 0f
                        current >= maxCollapsePx * 0.4f -> maxCollapsePx
                        else -> 0f
                    }
                    AnimationState(initialValue = current).animateTo(
                        targetValue = target,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioNoBouncy,
                            stiffness = Spring.StiffnessMediumLow,
                        ),
                    ) {
                        collapseOffsetPx = value
                    }
                }
                return Velocity.Zero
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .nestedScroll(nestedScrollConnection),
    ) {
        DetailMotionHeader(
            sharedKey = sharedKey,
            title = title,
            subtitle = subtitle,
            artworkUrl = artworkUrl,
            artworkShape = artworkShape,
            artworkSize = artworkSize,
            expandedHeight = expandedHeight,
            collapsedHeight = collapsedHeight,
            progressProvider = { (collapseOffsetPx / maxCollapsePx).coerceIn(0f, 1f) },
            onBackClick = onBackClick,
            actionsContent = actionsContent,
        )

        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalAlignment = Alignment.CenterHorizontally,
            contentPadding = PaddingValues(bottom = SonoraSpacing.lg + LocalMiniPlayerBottomPadding.current),
            content = listContent,
        )
    }
}

@OptIn(ExperimentalMotionApi::class)
@Composable
private fun DetailMotionHeader(
    sharedKey: String?,
    title: String,
    subtitle: String?,
    artworkUrl: String?,
    artworkShape: Shape,
    artworkSize: Dp,
    expandedHeight: Dp,
    collapsedHeight: Dp,
    progressProvider: () -> Float,
    onBackClick: () -> Unit,
    actionsContent: @Composable (progress: Float) -> Unit,
) {
    val progress = progressProvider()
    val isCollapsed by remember { derivedStateOf { progressProvider() > 0.65f } }
    val headerHeight = lerp(expandedHeight, collapsedHeight, progress)
    val hasSubtitle = !subtitle.isNullOrBlank()
    val accent = LocalDetailAccentColor.current.takeOrElse { MaterialTheme.colorScheme.primary }
    val motionScene = remember(hasSubtitle, artworkSize) {
        MotionScene {
            val backBtn = createRefFor("back_btn")
            val avatar = createRefFor("avatar")
            val titleRef = createRefFor("detail_title")
            val subtitleRef = createRefFor("detail_subtitle")
            val actionsRef = createRefFor("detail_actions")

            val startSet = constraintSet {
                constrain(backBtn) {
                    top.linkTo(parent.top, margin = 8.dp)
                    start.linkTo(parent.start, margin = 4.dp)
                }
                constrain(avatar) {
                    top.linkTo(parent.top, margin = 16.dp)
                    start.linkTo(parent.start)
                    end.linkTo(parent.end)
                    width = Dimension.value(artworkSize)
                    height = Dimension.value(artworkSize)
                }
                constrain(titleRef) {
                    top.linkTo(avatar.bottom, margin = 16.dp)
                    start.linkTo(parent.start, margin = 24.dp)
                    end.linkTo(parent.end, margin = 24.dp)
                    width = Dimension.fillToConstraints
                }
                constrain(subtitleRef) {
                    top.linkTo(titleRef.bottom, margin = 4.dp)
                    start.linkTo(parent.start, margin = 24.dp)
                    end.linkTo(parent.end, margin = 24.dp)
                    width = Dimension.fillToConstraints
                }
                constrain(actionsRef) {
                    top.linkTo(
                        if (hasSubtitle) subtitleRef.bottom else titleRef.bottom,
                        margin = 14.dp,
                    )
                    start.linkTo(parent.start, margin = 16.dp)
                    end.linkTo(parent.end, margin = 16.dp)
                    width = Dimension.fillToConstraints
                }
            }

            val endSet = constraintSet {
                constrain(backBtn) {
                    top.linkTo(parent.top)
                    bottom.linkTo(parent.bottom)
                    start.linkTo(parent.start, margin = 4.dp)
                }
                constrain(avatar) {
                    top.linkTo(parent.top)
                    bottom.linkTo(parent.bottom)
                    start.linkTo(backBtn.end, margin = 2.dp)
                    width = Dimension.value(38.dp)
                    height = Dimension.value(38.dp)
                }
                constrain(actionsRef) {
                    top.linkTo(parent.top)
                    bottom.linkTo(parent.bottom)
                    end.linkTo(parent.end, margin = 12.dp)
                }
                constrain(titleRef) {
                    top.linkTo(parent.top)
                    bottom.linkTo(parent.bottom)
                    start.linkTo(avatar.end, margin = 10.dp)
                    end.linkTo(actionsRef.start, margin = 8.dp)
                    width = Dimension.fillToConstraints
                }
                constrain(subtitleRef) {
                    top.linkTo(titleRef.bottom)
                    start.linkTo(titleRef.start)
                    end.linkTo(titleRef.end)
                    width = Dimension.fillToConstraints
                }
            }

            defaultTransition(startSet, endSet) {
                keyPositions(avatar) {
                    frame(45) {
                        percentX = 0.25f
                        percentY = 0.22f
                        curveFit = CurveFit.Spline
                    }
                }
                keyPositions(actionsRef) {
                    frame(50) {
                        percentX = 0.80f
                        percentY = 0.35f
                        curveFit = CurveFit.Spline
                    }
                }
            }
        }
    }

    val titleSize = lerp(28.sp, 17.sp, progress)
    val subtitleAlpha = (1f - progress * 2.4f).coerceIn(0f, 1f)

    MotionLayout(
        motionScene = motionScene,
        progress = progress,
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .height(headerHeight),
    ) {
        IconButton(
            onClick = onBackClick,
            modifier = Modifier.layoutId("back_btn"),
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = stringResource(R.string.action_back),
            )
        }

        ArtworkThumbnail(
            imageUrl = artworkUrl,
            contentDescription = title,
            size = artworkSize,
            shape = artworkShape,
            modifier = Modifier
                .layoutId("avatar")
                // Flies in from the card that was tapped (no-op without a key).
                .sharedArtwork(sharedKey, artworkShape)
                // Soft glow in the artwork's own colour.
                .shadow(
                    elevation = lerp(28.dp, 2.dp, progress),
                    shape = artworkShape,
                    ambientColor = accent,
                    spotColor = accent,
                ),
        )

        Text(
            text = title,
            style = MaterialTheme.typography.headlineMedium.copy(
                fontSize = titleSize,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.3).sp,
            ),
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = if (progress < 0.5f) TextAlign.Center else TextAlign.Start,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.layoutId("detail_title"),
        )

        Text(
            text = subtitle.orEmpty(),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .layoutId("detail_subtitle")
                .graphicsLayer { alpha = if (hasSubtitle) subtitleAlpha else 0f },
        )

        Box(modifier = Modifier.layoutId("detail_actions")) {
            AnimatedContent(
                targetState = isCollapsed,
                transitionSpec = {
                    (fadeIn(tween(150)) + scaleIn(tween(150), initialScale = 0.92f)) togetherWith
                        (fadeOut(tween(110)) + scaleOut(tween(110), targetScale = 0.92f))
                },
                label = "detailActionsMorph",
            ) { collapsed ->
                actionsContent(if (collapsed) 1f else 0f)
            }
        }
    }
}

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
    sharedKey: String? = null,
    onRefresh: (() -> Unit)? = null,
    isRefreshing: Boolean = false,
    listState: LazyListState = rememberLazyListState(),
    actionsContent: @Composable () -> Unit,
    /** Extra pinned content under the actions (for example an About text). */
    sidePaneExtra: @Composable () -> Unit = {},
    listContent: LazyListScope.() -> Unit,
) {
    val accent = LocalDetailAccentColor.current.takeOrElse { MaterialTheme.colorScheme.primary }
    val page: @Composable () -> Unit = {
        Row(modifier = Modifier.fillMaxSize()) {
            // Pinned side panel. Content inside it has no centring gutter.
            CompositionLocalProvider(LocalContentGutter provides 0.dp) {
                Column(
                    modifier = Modifier
                        .width(DetailSidePaneWidth)
                        .fillMaxSize()
                        .statusBarsPadding()
                        .verticalScroll(rememberScrollState())
                        .padding(bottom = SonoraSpacing.lg + LocalMiniPlayerBottomPadding.current),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    IconButton(
                        onClick = onBackClick,
                        modifier = Modifier
                            .align(Alignment.Start)
                            .padding(start = 4.dp, top = 8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.action_back),
                        )
                    }
                    Spacer(Modifier.height(SonoraSpacing.xs))
                    ArtworkThumbnail(
                        imageUrl = artworkUrl,
                        contentDescription = title,
                        size = artworkSize,
                        shape = artworkShape,
                        modifier = Modifier
                            .sharedArtwork(sharedKey, artworkShape)
                            .shadow(
                                elevation = 28.dp,
                                shape = artworkShape,
                                ambientColor = accent,
                                spotColor = accent,
                            ),
                    )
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
                        modifier = Modifier.padding(horizontal = SonoraSpacing.lg),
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
                    Spacer(Modifier.height(SonoraSpacing.sm))
                    Box(modifier = Modifier.padding(horizontal = SonoraSpacing.sm)) { actionsContent() }
                    Spacer(Modifier.height(SonoraSpacing.md))
                    sidePaneExtra()
                }
            }
            // Scrolling content, centred within its own width.
            BoxWithConstraints(modifier = Modifier.weight(1f).fillMaxSize()) {
                CompositionLocalProvider(LocalContentGutter provides contentGutterFor(maxWidth)) {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        contentPadding = PaddingValues(
                            top = SonoraSpacing.lg,
                            bottom = SonoraSpacing.lg + LocalMiniPlayerBottomPadding.current,
                        ),
                        content = listContent,
                    )
                }
            }
        }
    }
    if (onRefresh == null) page() else DetailPullToRefresh(isRefreshing = isRefreshing, onRefresh = onRefresh) { page() }
}

/** Artwork colour of the current detail page; tint buttons and accents with it. */
val LocalDetailAccentColor = staticCompositionLocalOf { Color.Unspecified }

/** Header height that fits artwork, title, subtitle and the actions row without clipping. */
fun defaultExpandedHeight(artworkSize: Dp, hasSubtitle: Boolean, hasActions: Boolean = true): Dp =
    artworkSize + 16.dp + 16.dp + 36.dp + (if (hasSubtitle) 26.dp else 0.dp) +
        (if (hasActions) 14.dp + 52.dp else 0.dp) + 12.dp


/** Pull-to-refresh for detail pages, with the spinner kept below the status bar. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DetailPullToRefresh(
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    content: @Composable () -> Unit,
) {
    val state = rememberPullToRefreshState()
    val accent = LocalDetailAccentColor.current.takeOrElse { MaterialTheme.colorScheme.primary }
    PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = onRefresh,
        state = state,
        modifier = Modifier.fillMaxSize(),
        indicator = {
            PullToRefreshDefaults.Indicator(
                state = state,
                isRefreshing = isRefreshing,
                color = accent,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding(),
            )
        },
    ) {
        content()
    }
}

/**
 * Loading state after a shared-artwork tap: the page's real header with the card's artwork and
 * title (so the cover has somewhere to fly to on the first frame), plus placeholder rows.
 */
@Composable
fun DetailHandoffLoading(
    handoff: PendingArtwork,
    artworkShape: Shape,
    artworkSize: Dp,
    onBackClick: () -> Unit,
) {
    DetailMotionScaffold(
        title = handoff.title,
        artworkUrl = handoff.artworkUrl,
        artworkShape = artworkShape,
        onBackClick = onBackClick,
        artworkSize = artworkSize,
        hasActions = false,
        sharedKey = handoff.key,
        actionsContent = {},
    ) {
        items(count = 8, key = { "placeholder_$it" }) {
            val progress = rememberShimmerProgress()
            Row(
                modifier = Modifier
                    .contentColumn()
                    .padding(horizontal = SonoraSpacing.md, vertical = SonoraSpacing.xs),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ShimmerBox(progress = progress, modifier = Modifier.size(48.dp), shape = SonoraShapes.medium)
                Spacer(Modifier.width(SonoraSpacing.sm))
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    ShimmerBox(progress = progress, modifier = Modifier.fillMaxWidth(0.6f).height(14.dp))
                    ShimmerBox(progress = progress, modifier = Modifier.fillMaxWidth(0.35f).height(12.dp))
                }
            }
        }
    }
}
