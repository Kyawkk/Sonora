package com.kyawzinlinn.sonora.app

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.GraphicEq
import com.kyawzinlinn.sonora.core.designsystem.icon.SonoraIcons
import androidx.compose.material.icons.rounded.OfflinePin
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.kyawzinlinn.sonora.core.designsystem.component.ArtworkThumbnail
import com.kyawzinlinn.sonora.core.designsystem.theme.SonoraShapes
import com.kyawzinlinn.sonora.core.designsystem.theme.SonoraSpacing
import com.kyawzinlinn.sonora.domain.repository.LibraryPlaylist
import com.kyawzinlinn.sonora.domain.repository.playlistSourceOf
import com.kyawzinlinn.sonora.ui.components.PlaylistSourceIcon
import org.jetbrains.compose.resources.stringResource

enum class DesktopSidePanel {
    QUEUE,
    LYRICS,
}

@Composable
fun DesktopSidebar(
    selectedTab: AppTab,
    isRadioActive: Boolean,
    activePlaylistId: String?,
    canGoBack: Boolean,
    playlists: List<LibraryPlaylist>,
    onBackClick: () -> Unit,
    onSelectTab: (AppTab) -> Unit,
    onOpenRadio: () -> Unit,
    onOpenPlaylist: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(modifier = modifier.width(240.dp).fillMaxHeight()) {
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            modifier = Modifier.weight(1f).fillMaxHeight(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(horizontal = SonoraSpacing.sm, vertical = SonoraSpacing.md),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = SonoraSpacing.xs, vertical = SonoraSpacing.xs),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(Color(0xFF863BFF), Color(0xFF5E2AE6), Color(0xFF29145E)),
                                ),
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.GraphicEq,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(17.dp),
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Sonora",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f),
                    )
                }

                Spacer(modifier = Modifier.height(SonoraSpacing.sm))

                AppTab.entries.forEach { tab ->
                    val isSelected = !canGoBack && !isRadioActive && selectedTab == tab
                    DesktopSidebarNavItem(
                        icon = if (isSelected) tab.selectedIcon else tab.unselectedIcon,
                        label = stringResource(tab.label),
                        selected = isSelected,
                        onClick = { onSelectTab(tab) },
                    )
                }

                DesktopSidebarNavItem(
                    icon = SonoraIcons.Radio,
                    label = "Live Radio",
                    selected = isRadioActive,
                    onClick = onOpenRadio,
                )

                Spacer(modifier = Modifier.height(SonoraSpacing.sm))
                HorizontalDivider(
                    thickness = 0.5.dp,
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                    modifier = Modifier.padding(horizontal = SonoraSpacing.xs),
                )
                Spacer(modifier = Modifier.height(SonoraSpacing.sm))

                Text(
                    text = "YOUR LIBRARY",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = SonoraSpacing.sm, vertical = 4.dp),
                )

                LazyColumn(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    contentPadding = PaddingValues(vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    item(key = "smart_most_played") {
                        DesktopSidebarNavItem(
                            icon = SonoraIcons.TrendingUp,
                            label = "Most Played",
                            selected = activePlaylistId == "smart_most_played",
                            onClick = { onOpenPlaylist("smart_most_played") },
                        )
                    }
                    item(key = "smart_recently_added") {
                        DesktopSidebarNavItem(
                            icon = SonoraIcons.HeartOutlined,
                            label = "Recently Added",
                            selected = activePlaylistId == "smart_recently_added",
                            onClick = { onOpenPlaylist("smart_recently_added") },
                        )
                    }
                    item(key = "smart_offline_ready") {
                        DesktopSidebarNavItem(
                            icon = SonoraIcons.OfflineReady,
                            label = "Offline Ready",
                            selected = activePlaylistId == "smart_offline_ready",
                            onClick = { onOpenPlaylist("smart_offline_ready") },
                        )
                    }

                    if (playlists.isNotEmpty()) {
                        item(key = "playlists_divider") {
                            Spacer(modifier = Modifier.height(6.dp))
                        }
                        items(playlists.size, key = { playlists[it].id }) { index ->
                            val playlist = playlists[index]
                            com.kyawzinlinn.sonora.core.designsystem.component.SonoraAnimatedListItem(
                                index = index,
                                modifier = Modifier.animateItem(),
                            ) {
                            val selected = activePlaylistId == playlist.id
                            val interactionSource = remember { MutableInteractionSource() }
                            val hovered by interactionSource.collectIsHoveredAsState()
                            val rowBg by animateColorAsState(
                                targetValue = when {
                                    selected -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
                                    hovered -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f)
                                    else -> Color.Transparent
                                },
                                animationSpec = tween(140),
                                label = "playlistRowBg",
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(SonoraShapes.medium)
                                    .background(rowBg)
                                    .hoverable(interactionSource)
                                    .pointerHoverIcon(PointerIcon.Hand)
                                    .clickable { onOpenPlaylist(playlist.id) }
                                    .padding(horizontal = SonoraSpacing.xs, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                ArtworkThumbnail(
                                    imageUrl = playlist.artworkUrl,
                                    contentDescription = playlist.title,
                                    size = 30.dp,
                                    shape = RoundedCornerShape(6.dp),
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = playlist.title,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                    ),
                                    color = if (selected) {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                PlaylistSourceIcon(
                                    source = playlistSourceOf(playlist.id, playlist.isCustom),
                                )
                            }
                            }
                        }
                    }
                }
            }
        }
        VerticalDivider(
            thickness = 0.5.dp,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.28f),
        )
    }
}

@Composable
private fun DesktopSidebarNavItem(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val hovered by interactionSource.collectIsHoveredAsState()
    val bgColor by animateColorAsState(
        targetValue = when {
            selected -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.8f)
            hovered -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f)
            else -> Color.Transparent
        },
        animationSpec = tween(140),
        label = "sidebarItemBg",
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(40.dp)
            .clip(SonoraShapes.medium)
            .background(bgColor)
            .hoverable(interactionSource)
            .pointerHoverIcon(PointerIcon.Hand)
            .clickable(onClick = onClick)
            .padding(horizontal = SonoraSpacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (selected) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            modifier = Modifier.size(20.dp),
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            ),
            color = if (selected) {
                MaterialTheme.colorScheme.onPrimaryContainer
            } else {
                MaterialTheme.colorScheme.onSurface
            },
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
