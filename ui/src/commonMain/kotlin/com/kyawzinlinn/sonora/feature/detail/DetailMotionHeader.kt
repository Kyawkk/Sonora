package com.kyawzinlinn.sonora.feature.detail

import androidx.compose.ui.layout.Layout
import androidx.compose.ui.unit.Constraints
import com.kyawzinlinn.sonora.core.designsystem.resources.Res
import com.kyawzinlinn.sonora.core.designsystem.resources.action_back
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
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import com.kyawzinlinn.sonora.core.designsystem.component.verticalFadingEdge
import com.kyawzinlinn.sonora.ui.components.sonoraFrostedGlass
import com.kyawzinlinn.sonora.ui.components.sonoraTopBarGlass
import dev.chrisbanes.haze.HazeProgressive
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import com.kyawzinlinn.sonora.ui.components.LocalHazeState
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import com.kyawzinlinn.sonora.ui.components.BlurredArtworkBackdrop
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layoutId
import androidx.compose.ui.platform.LocalDensity
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.unit.sp
import com.kyawzinlinn.sonora.ui.components.LocalMiniPlayerBottomPadding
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.items
import com.kyawzinlinn.sonora.core.designsystem.component.ShimmerBox
import com.kyawzinlinn.sonora.core.designsystem.component.rememberShimmerProgress
import com.kyawzinlinn.sonora.core.designsystem.theme.SonoraShapes
import com.kyawzinlinn.sonora.ui.components.contentColumn
import com.kyawzinlinn.sonora.ui.motion.PendingArtwork
import com.kyawzinlinn.sonora.ui.components.ImmersiveArtworkBackground
import com.kyawzinlinn.sonora.ui.components.ImmersiveArtworkTheme
import com.kyawzinlinn.sonora.ui.components.LightSystemBarIconsWhile

internal val LocalDetailHazeState = androidx.compose.runtime.compositionLocalOf<dev.chrisbanes.haze.HazeState?> { null }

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
    val detailHazeState = rememberHazeState()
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
                modifier = Modifier.hazeSource(state = detailHazeState),
            )
            CompositionLocalProvider(
                LocalDetailAccentColor provides accent,
                LocalDetailHazeState provides detailHazeState,
            ) {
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
    collageArtworkUrls: List<String> = emptyList(),
    heroStyle: Boolean = false,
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
                    collageArtworkUrls = collageArtworkUrls,
                    heroStyle = heroStyle,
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
    collageArtworkUrls: List<String> = emptyList(),
    heroStyle: Boolean = false,
    listContent: LazyListScope.() -> Unit,
) {
    val density = LocalDensity.current
    val maxCollapsePx = with(density) { (expandedHeight - collapsedHeight).toPx() }.coerceAtLeast(1f)
    var collapseOffsetPx by remember { mutableFloatStateOf(0f) }
    var scrollGestureToken by remember { mutableIntStateOf(0) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(maxCollapsePx) {
        collapseOffsetPx = collapseOffsetPx.coerceIn(0f, maxCollapsePx)
    }

    suspend fun snapHeader(velocityY: Float) {
        val current = collapseOffsetPx
        val shouldSnap = (current > 0f && current < maxCollapsePx) ||
            (current >= maxCollapsePx && velocityY > 250f) ||
            (current <= 0f && velocityY < -250f)
        if (!shouldSnap) return
        val target = when {
            velocityY < -250f -> maxCollapsePx
            velocityY > 250f -> 0f
            current >= maxCollapsePx * 0.4f -> maxCollapsePx
            else -> 0f
        }
        if (target != current) {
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
    }

    // Desktop mouse-wheel / trackpad scrolls don't always emit a fling event; snap once scrolling settles.
    LaunchedEffect(scrollGestureToken) {
        if (scrollGestureToken == 0) return@LaunchedEffect
        delay(140L)
        if (collapseOffsetPx > 0f && collapseOffsetPx < maxCollapsePx) {
            snapHeader(0f)
        }
    }

    val nestedScrollConnection = remember(maxCollapsePx, listState) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                val delta = available.y
                if (delta < 0f && collapseOffsetPx < maxCollapsePx) {
                    val prev = collapseOffsetPx
                    val next = (prev - delta).coerceIn(0f, maxCollapsePx)
                    collapseOffsetPx = next
                    scrollGestureToken++
                    return Offset(0f, prev - next)
                }
                if (delta > 0f && collapseOffsetPx > 0f && !listState.canScrollBackward) {
                    val prev = collapseOffsetPx
                    val next = (prev - delta).coerceIn(0f, maxCollapsePx)
                    collapseOffsetPx = next
                    scrollGestureToken++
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
                    scrollGestureToken++
                    return Offset(0f, prev - next)
                }
                return Offset.Zero
            }

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                val before = collapseOffsetPx
                snapHeader(available.y)
                return if (collapseOffsetPx != before) available else Velocity.Zero
            }
        }
    }

    val headerDragState = rememberDraggableState { delta ->
        collapseOffsetPx = (collapseOffsetPx - delta).coerceIn(0f, maxCollapsePx)
        scrollGestureToken++
    }

    val wheelStepPx = with(density) { 48.dp.toPx() }
    val headerHazeState = LocalDetailHazeState.current ?: rememberHazeState()
    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    Box(
        modifier = Modifier
            .fillMaxSize()
            .nestedScroll(nestedScrollConnection)
            .pointerInput(maxCollapsePx, listState, wheelStepPx) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Final)
                        if (event.type == PointerEventType.Scroll) {
                            val change = event.changes.firstOrNull() ?: continue
                            if (change.isConsumed) continue
                            val dy = change.scrollDelta.y
                            if (dy == 0f) continue
                            val deltaAvailableY = -dy * wheelStepPx
                            if (deltaAvailableY < 0f && collapseOffsetPx < maxCollapsePx) {
                                collapseOffsetPx = (collapseOffsetPx - deltaAvailableY).coerceIn(0f, maxCollapsePx)
                                scrollGestureToken++
                                change.consume()
                            } else if (deltaAvailableY > 0f && collapseOffsetPx > 0f && !listState.canScrollBackward) {
                                collapseOffsetPx = (collapseOffsetPx - deltaAvailableY).coerceIn(0f, maxCollapsePx)
                                scrollGestureToken++
                                change.consume()
                            }
                        }
                    }
                }
            },
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    translationY = (maxCollapsePx - collapseOffsetPx).coerceAtLeast(0f)
                }
                .hazeSource(state = headerHazeState)
                .verticalFadingEdge(
                    listState = listState,
                    topEdgeLength = 0.dp,
                    bottomEdgeLength = 40.dp,
                ),
            horizontalAlignment = Alignment.CenterHorizontally,
            contentPadding = PaddingValues(
                top = statusBarTop + collapsedHeight + 8.dp,
                bottom = SonoraSpacing.lg + LocalMiniPlayerBottomPadding.current,
            ),
            content = listContent,
        )

        val progressProvider = { (collapseOffsetPx / maxCollapsePx).coerceIn(0f, 1f) }
        DetailMotionHeader(
            sharedKey = sharedKey,
            title = title,
            subtitle = subtitle,
            artworkUrl = artworkUrl,
            artworkShape = artworkShape,
            artworkSize = artworkSize,
            expandedHeight = expandedHeight,
            collapsedHeight = collapsedHeight,
            progressProvider = progressProvider,
            onBackClick = onBackClick,
            actionsContent = actionsContent,
            collageArtworkUrls = collageArtworkUrls,
            heroStyle = heroStyle,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .sonoraTopBarGlass(
                    hazeState = headerHazeState,
                    scrollProgressProvider = progressProvider,
                )
                .draggable(
                    state = headerDragState,
                    orientation = Orientation.Vertical,
                    onDragStopped = { velocity -> scope.launch { snapHeader(velocity) } },
                ),
        )
    }
}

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
    collageArtworkUrls: List<String> = emptyList(),
    heroStyle: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val progress = progressProvider()
    val isCollapsed by remember { derivedStateOf { progressProvider() > 0.65f } }
    val headerHeight = lerp(expandedHeight, collapsedHeight, progress)
    val hasSubtitle = !subtitle.isNullOrBlank()
    val accent = LocalDetailAccentColor.current.takeOrElse { MaterialTheme.colorScheme.primary }
    val titleSize = lerp(28.sp, 17.sp, progress)
    val subtitleAlpha = (1f - progress * 2.4f).coerceIn(0f, 1f)
    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()

    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        if (heroStyle) {
            val isWide = maxWidth >= 600.dp
            val heroAlpha = (1f - progress * 1.45f).coerceIn(0f, 1f)
            if (heroAlpha > 0.01f) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(headerHeight + statusBarTop)
                        .graphicsLayer {
                            alpha = heroAlpha
                            translationY = -progress * 44.dp.toPx()
                        },
                    contentAlignment = Alignment.TopCenter,
                ) {
                    val coverModifier = Modifier
                        .then(if (isWide) Modifier.widthIn(max = 820.dp).fillMaxWidth() else Modifier.fillMaxWidth())
                        .fillMaxHeight()
                        .sharedArtwork(sharedKey, RectangleShape)
                        .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                        .drawWithCache {
                            val vFade = Brush.verticalGradient(
                                0.0f to Color.Black,
                                0.45f to Color.Black,
                                0.78f to Color.Black.copy(alpha = 0.36f),
                                0.96f to Color.Transparent,
                                1.0f to Color.Transparent,
                            )
                            val hFade = if (isWide) {
                                Brush.horizontalGradient(
                                    0.0f to Color.Transparent,
                                    0.14f to Color.Black,
                                    0.86f to Color.Black,
                                    1.0f to Color.Transparent,
                                )
                            } else {
                                null
                            }
                            onDrawWithContent {
                                drawContent()
                                drawRect(brush = vFade, blendMode = BlendMode.DstIn)
                                if (hFade != null) {
                                    drawRect(brush = hFade, blendMode = BlendMode.DstIn)
                                }
                            }
                        }
                    if (artworkUrl.isNullOrBlank() && collageArtworkUrls.size >= 4) {
                        SmoothMixedArtworkCollage(
                            urls = collageArtworkUrls,
                            size = 520.dp,
                            shape = RectangleShape,
                            fillContainer = true,
                            modifier = coverModifier,
                        )
                    } else {
                        ArtworkThumbnail(
                            imageUrl = artworkUrl,
                            contentDescription = title,
                            size = 520.dp,
                            shape = RectangleShape,
                            alignment = androidx.compose.ui.BiasAlignment(0f, -0.25f),
                            fillContainer = true,
                            modifier = coverModifier,
                        )
                    }
                    // Subtle top scrim so status bar icons and the back button stay legible.
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(statusBarTop + 72.dp)
                            .align(Alignment.TopCenter)
                            .background(
                                Brush.verticalGradient(
                                    0f to Color.Black.copy(alpha = 0.42f),
                                    1f to Color.Transparent,
                                ),
                            ),
                    )
                }
            }
        }

        DetailHeaderLayout(
            progress = progress,
            hasSubtitle = hasSubtitle,
            artworkSize = artworkSize,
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
                    contentDescription = stringResource(Res.string.action_back),
                )
            }

            val avatarAlpha = if (heroStyle) ((progress - 0.55f) / 0.45f).coerceIn(0f, 1f) else 1f
            val avatarModifier = Modifier
                .layoutId("avatar")
                .then(if (heroStyle) Modifier else Modifier.sharedArtwork(sharedKey, artworkShape))
                .graphicsLayer { alpha = avatarAlpha }
                .then(
                    if (heroStyle && progress < 0.55f) {
                        Modifier
                    } else {
                        Modifier.shadow(
                            elevation = lerp(28.dp, 2.dp, progress),
                            shape = artworkShape,
                            ambientColor = accent,
                            spotColor = accent,
                        )
                    },
                )
            if (artworkUrl.isNullOrBlank() && collageArtworkUrls.size >= 4) {
                SmoothMixedArtworkCollage(
                    urls = collageArtworkUrls,
                    size = artworkSize,
                    shape = artworkShape,
                    modifier = avatarModifier,
                )
            } else {
                ArtworkThumbnail(
                    imageUrl = artworkUrl,
                    contentDescription = title,
                    size = artworkSize,
                    shape = artworkShape,
                    modifier = avatarModifier,
                )
            }

            val titleShadow = if (heroStyle && progress < 0.6f) {
                androidx.compose.ui.graphics.Shadow(
                    color = Color.Black.copy(alpha = 0.55f * (1f - progress / 0.6f)),
                    offset = Offset(0f, 2f),
                    blurRadius = 10f,
                )
            } else {
                null
            }
            Text(
                text = title,
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontSize = titleSize,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.3).sp,
                    shadow = titleShadow,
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
internal fun DetailPullToRefresh(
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
    useTwoPane: Boolean = false,
    heroStyle: Boolean = false,
) {
    DetailMotionScaffold(
        title = handoff.title,
        artworkUrl = handoff.artworkUrl,
        artworkShape = artworkShape,
        onBackClick = onBackClick,
        artworkSize = artworkSize,
        hasActions = false,
        sharedKey = handoff.key,
        heroStyle = heroStyle,
        actionsContent = {},
    ) {
        item(key = "handoff_shimmer_grid") {
            val progress = rememberShimmerProgress()
            val columns = com.kyawzinlinn.sonora.ui.components.rememberTrackColumns()
            val titleFractions = listOf(0.68f, 0.52f, 0.76f, 0.58f, 0.64f, 0.48f)
            val rows = (0 until (columns * 4)).chunked(columns)
            Column(
                modifier = Modifier
                    .contentColumn()
                    .padding(horizontal = SonoraSpacing.md),
                verticalArrangement = Arrangement.spacedBy(SonoraSpacing.xs),
            ) {
                rows.forEach { rowIndices ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(SonoraSpacing.md),
                    ) {
                        rowIndices.forEach { idx ->
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(vertical = SonoraSpacing.xs),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                ShimmerBox(
                                    progress = progress,
                                    modifier = Modifier.size(48.dp),
                                    shape = SonoraShapes.medium,
                                    translucent = true,
                                )
                                Spacer(Modifier.width(SonoraSpacing.sm))
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    ShimmerBox(
                                        progress = progress,
                                        modifier = Modifier
                                            .fillMaxWidth(titleFractions[idx % titleFractions.size])
                                            .height(13.dp),
                                        shape = CircleShape,
                                        translucent = true,
                                    )
                                    ShimmerBox(
                                        progress = progress,
                                        modifier = Modifier
                                            .fillMaxWidth(0.38f)
                                            .height(11.dp),
                                        shape = CircleShape,
                                        translucent = true,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Lays out the detail header and morphs it between its expanded state (big artwork, centred title,
 * buttons below) and its collapsed bar (back, small artwork, title, buttons) as [progress] goes 0→1.
 * Children are tagged with layoutId: back_btn, avatar, detail_title, detail_subtitle, detail_actions.
 */
@Composable
private fun DetailHeaderLayout(
    progress: Float,
    hasSubtitle: Boolean,
    artworkSize: Dp,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Layout(content = content, modifier = modifier) { measurables, constraints ->
        val p = progress.coerceIn(0f, 1f)
        val w = constraints.maxWidth
        val h = constraints.maxHeight
        fun lerpInt(a: Int, b: Int) = (a + (b - a) * p).toInt()
        fun find(id: String) = measurables.first { it.layoutId == id }

        val loose = Constraints()
        val back = find("back_btn").measure(loose)
        val backX = 4.dp.roundToPx()

        val bigArt = artworkSize.roundToPx()
        val smallArt = 38.dp.roundToPx()
        val artP = (p * 1.25f).coerceIn(0f, 1f)
        val art = (bigArt + (smallArt - bigArt) * artP).toInt()
        val avatar = find("avatar").measure(Constraints.fixed(art, art))
        val avatarEndX = backX + back.width + 2.dp.roundToPx()

        val startActionsW = w - 32.dp.roundToPx()
        val actionsMaxW = lerpInt(startActionsW, w / 2)
        val actionsMinW = lerpInt(startActionsW, 0)
        val actions = find("detail_actions").measure(
            Constraints(minWidth = actionsMinW.coerceAtMost(actionsMaxW), maxWidth = actionsMaxW),
        )

        val titleStartW = w - 48.dp.roundToPx()
        val titleEndX = avatarEndX + smallArt + 10.dp.roundToPx()
        val titleEndW = (w - 12.dp.roundToPx() - actions.width - 8.dp.roundToPx() - titleEndX).coerceAtLeast(0)
        val titleW = lerpInt(titleStartW, titleEndW)
        val title = find("detail_title").measure(Constraints(minWidth = titleW, maxWidth = titleW))
        val subtitle = find("detail_subtitle").measure(Constraints(minWidth = titleW, maxWidth = titleW))

        layout(w, h) {
            back.placeRelative(backX, lerpInt(8.dp.roundToPx(), (h - back.height) / 2))
            avatar.placeRelative(
                lerpInt((w - bigArt) / 2, avatarEndX),
                lerpInt(16.dp.roundToPx(), (h - art) / 2),
            )
            val titleStartY = 16.dp.roundToPx() + bigArt + 16.dp.roundToPx()
            val titleY = lerpInt(titleStartY, (h - title.height) / 2)
            val titleX = lerpInt(24.dp.roundToPx(), titleEndX)
            title.placeRelative(titleX, titleY)
            subtitle.placeRelative(titleX, titleY + title.height + 4.dp.roundToPx())
            val belowTitle = if (hasSubtitle) {
                titleStartY + title.height + 4.dp.roundToPx() + subtitle.height
            } else {
                titleStartY + title.height
            }
            actions.placeRelative(
                lerpInt(16.dp.roundToPx(), w - 12.dp.roundToPx() - actions.width),
                lerpInt(belowTitle + 14.dp.roundToPx(), (h - actions.height) / 2),
            )
        }
    }
}

/**
 * Clean, GPU-efficient artwork mosaic for playlists without dedicated cover art.
 * Uses a single clipped layout (1, 2, 3, or 4 tiles) with zero offscreen render passes or blurs.
 */
@Composable
fun SmoothMixedArtworkCollage(
    urls: List<String>,
    size: Dp,
    shape: Shape,
    modifier: Modifier = Modifier,
    fillContainer: Boolean = false,
) {
    val distinctUrls = remember(urls) { urls.filter { it.isNotBlank() }.distinct().take(4) }
    val isFullBleedHero = shape == RectangleShape
    val tileGap = if (isFullBleedHero) 0.dp else 2.dp
    val tileShape = if (isFullBleedHero) RectangleShape else androidx.compose.foundation.shape.RoundedCornerShape(4.dp)
    val tileSize = if (fillContainer) size else (size / 2).coerceAtLeast(48.dp)

    Box(
        modifier = modifier
            .then(if (fillContainer) Modifier.fillMaxSize() else Modifier.size(size))
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh),
    ) {
        when (distinctUrls.size) {
            0 -> ArtworkThumbnail(
                imageUrl = null,
                contentDescription = null,
                size = size,
                shape = RectangleShape,
                fillContainer = true,
                modifier = Modifier.fillMaxSize(),
            )
            1 -> ArtworkThumbnail(
                imageUrl = distinctUrls[0],
                contentDescription = null,
                size = size,
                shape = RectangleShape,
                fillContainer = true,
                modifier = Modifier.fillMaxSize(),
            )
            2 -> Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.spacedBy(tileGap),
            ) {
                distinctUrls.forEach { url ->
                    ArtworkThumbnail(
                        imageUrl = url,
                        contentDescription = null,
                        size = tileSize,
                        shape = tileShape,
                        fillContainer = true,
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                    )
                }
            }
            3 -> Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.spacedBy(tileGap),
            ) {
                ArtworkThumbnail(
                    imageUrl = distinctUrls[0],
                    contentDescription = null,
                    size = tileSize,
                    shape = tileShape,
                    fillContainer = true,
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                )
                Column(
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(tileGap),
                ) {
                    ArtworkThumbnail(
                        imageUrl = distinctUrls[1],
                        contentDescription = null,
                        size = tileSize,
                        shape = tileShape,
                        fillContainer = true,
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                    )
                    ArtworkThumbnail(
                        imageUrl = distinctUrls[2],
                        contentDescription = null,
                        size = tileSize,
                        shape = tileShape,
                        fillContainer = true,
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                    )
                }
            }
            else -> Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(tileGap),
            ) {
                Row(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(tileGap),
                ) {
                    ArtworkThumbnail(
                        imageUrl = distinctUrls[0],
                        contentDescription = null,
                        size = tileSize,
                        shape = tileShape,
                        fillContainer = true,
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                    )
                    ArtworkThumbnail(
                        imageUrl = distinctUrls[1],
                        contentDescription = null,
                        size = tileSize,
                        shape = tileShape,
                        fillContainer = true,
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                    )
                }
                Row(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(tileGap),
                ) {
                    ArtworkThumbnail(
                        imageUrl = distinctUrls[2],
                        contentDescription = null,
                        size = tileSize,
                        shape = tileShape,
                        fillContainer = true,
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                    )
                    ArtworkThumbnail(
                        imageUrl = distinctUrls[3],
                        contentDescription = null,
                        size = tileSize,
                        shape = tileShape,
                        fillContainer = true,
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                    )
                }
            }
        }
        if (isFullBleedHero) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.14f)),
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .border(0.5.dp, Color.White.copy(alpha = 0.14f), shape),
            )
        }
    }
}
