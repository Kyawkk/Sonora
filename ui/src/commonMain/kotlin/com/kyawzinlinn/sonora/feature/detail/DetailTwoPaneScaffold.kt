package com.kyawzinlinn.sonora.feature.detail

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyawzinlinn.sonora.core.designsystem.component.ArtworkThumbnail
import com.kyawzinlinn.sonora.core.designsystem.resources.Res
import com.kyawzinlinn.sonora.core.designsystem.resources.action_back
import com.kyawzinlinn.sonora.core.designsystem.theme.SonoraSpacing
import com.kyawzinlinn.sonora.ui.components.LocalContentGutter
import com.kyawzinlinn.sonora.ui.components.LocalMiniPlayerBottomPadding
import com.kyawzinlinn.sonora.ui.components.contentGutterFor
import com.kyawzinlinn.sonora.ui.motion.sharedArtwork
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
                            contentDescription = stringResource(Res.string.action_back),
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
