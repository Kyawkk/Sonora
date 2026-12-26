package com.kyawzinlinn.sonora.app

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.runtime.getValue
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import com.kyawzinlinn.sonora.core.designsystem.icon.SonoraIcons
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.luminance
import dev.chrisbanes.haze.HazeTint
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.kyawzinlinn.sonora.core.designsystem.resources.Res
import com.kyawzinlinn.sonora.core.designsystem.resources.nav_home
import com.kyawzinlinn.sonora.core.designsystem.resources.nav_library
import com.kyawzinlinn.sonora.core.designsystem.resources.nav_search
import com.kyawzinlinn.sonora.core.designsystem.resources.nav_settings
import com.kyawzinlinn.sonora.ui.components.SonoraGlassStyle
import com.kyawzinlinn.sonora.ui.components.sonoraFrostedGlass
import dev.chrisbanes.haze.HazeState
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** The four top-level tabs — same set, icons and order as the Android app. */
enum class AppTab(
    val label: StringResource,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
) {
    Home(Res.string.nav_home, SonoraIcons.HomeFilled, SonoraIcons.HomeOutlined),
    Search(Res.string.nav_search, SonoraIcons.SearchBold, SonoraIcons.SearchOutlined),
    Library(Res.string.nav_library, SonoraIcons.LibraryFilled, SonoraIcons.LibraryOutlined),
    Settings(Res.string.nav_settings, SonoraIcons.SettingsFilled, SonoraIcons.SettingsOutlined),
}

/** Platform-agnostic nav item rendered by [SonoraBottomBar] and [SonoraNavRail]. */
data class SonoraNavItem(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val selected: Boolean,
    val onClick: () -> Unit,
)

/** Settings-style circular/pill icon badge shared by [SonoraBottomBar] and [SonoraNavRail]. */
@Composable
private fun SonoraNavIconBadge(
    item: SonoraNavItem,
    badgeWidth: androidx.compose.ui.unit.Dp,
    badgeHeight: androidx.compose.ui.unit.Dp,
    iconSize: androidx.compose.ui.unit.Dp,
) {
    val iconScale by animateFloatAsState(
        targetValue = if (item.selected) 1.08f else 1.0f,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMedium),
        label = "navIconScale",
    )
    val badgeBg by animateColorAsState(
        targetValue = if (item.selected) {
            MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
        } else {
            Color.Transparent
        },
        label = "navBadgeBg",
    )
    val iconTint by animateColorAsState(
        targetValue = if (item.selected) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        label = "navIconTint",
    )
    Box(
        modifier = Modifier
            .size(width = badgeWidth, height = badgeHeight)
            .background(badgeBg, RoundedCornerShape(14.dp)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = if (item.selected) item.selectedIcon else item.unselectedIcon,
            contentDescription = item.label,
            tint = iconTint,
            modifier = Modifier
                .size(iconSize)
                .graphicsLayer {
                    scaleX = iconScale
                    scaleY = iconScale
                },
        )
    }
}

/** Frosted bottom bar (60 dp, hairline divider, icon + label) shared across all platforms. */
val SONORA_BOTTOM_BAR_HEIGHT = 64.dp

@Composable
fun SonoraBottomBar(
    items: List<SonoraNavItem>,
    hazeState: HazeState?,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = Color.Transparent,
        modifier = modifier.fillMaxWidth().sonoraFrostedGlass(hazeState = hazeState),
    ) {
        Column {
            HorizontalDivider(
                thickness = 0.5.dp,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.10f),
            )
            Row(
                modifier = Modifier.fillMaxWidth().navigationBarsPadding().height(SONORA_BOTTOM_BAR_HEIGHT),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                items.forEach { item ->
                    val labelColor = if (item.selected) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .semantics {
                                role = Role.Tab
                                selected = item.selected
                            }
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = item.onClick,
                            )
                            .padding(vertical = 5.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        SonoraNavIconBadge(
                            item = item,
                            badgeWidth = 48.dp,
                            badgeHeight = 32.dp,
                            iconSize = 21.dp,
                        )
                        Text(
                            text = item.label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (item.selected) FontWeight.SemiBold else FontWeight.Medium,
                            ),
                            color = labelColor,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SonoraBottomBar(selected: AppTab, onSelect: (AppTab) -> Unit, hazeState: HazeState?) {
    val items = AppTab.entries.map { tab ->
        SonoraNavItem(
            label = stringResource(tab.label),
            selectedIcon = tab.selectedIcon,
            unselectedIcon = tab.unselectedIcon,
            selected = tab == selected,
            onClick = { onSelect(tab) },
        )
    }
    SonoraBottomBar(items = items, hazeState = hazeState)
}

/** Frosted navigation rail for wide windows (Android tablets, Desktop, iPad). */
@Composable
fun SonoraNavRail(
    items: List<SonoraNavItem>,
    hazeState: HazeState?,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = Color.Transparent,
        modifier = modifier
            .width(80.dp)
            .fillMaxHeight()
            .sonoraFrostedGlass(hazeState = hazeState),
    ) {
        Row(modifier = Modifier.fillMaxHeight()) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items.forEach { item ->
                    val labelColor = if (item.selected) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .semantics {
                                role = Role.Tab
                                selected = item.selected
                            }
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = item.onClick,
                            )
                            .padding(vertical = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        SonoraNavIconBadge(
                            item = item,
                            badgeWidth = 48.dp,
                            badgeHeight = 36.dp,
                            iconSize = 21.dp,
                        )
                        Text(
                            text = item.label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (item.selected) FontWeight.SemiBold else FontWeight.Medium,
                            ),
                            color = labelColor,
                            maxLines = 1,
                        )
                    }
                }
            }
            VerticalDivider(
                thickness = 0.5.dp,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.10f),
            )
        }
    }
}

@Composable
fun SonoraNavRail(
    selected: AppTab,
    onSelect: (AppTab) -> Unit,
    hazeState: HazeState?,
    modifier: Modifier = Modifier,
    isRadioSelected: Boolean = false,
    onOpenRadio: (() -> Unit)? = null,
) {
    val items = buildList {
        AppTab.entries.forEach { tab ->
            add(
                SonoraNavItem(
                    label = stringResource(tab.label),
                    selectedIcon = tab.selectedIcon,
                    unselectedIcon = tab.unselectedIcon,
                    selected = !isRadioSelected && tab == selected,
                    onClick = { onSelect(tab) },
                ),
            )
            if (tab == AppTab.Search && onOpenRadio != null) {
                add(
                    SonoraNavItem(
                        label = "Radio",
                        selectedIcon = SonoraIcons.Radio,
                        unselectedIcon = SonoraIcons.Radio,
                        selected = isRadioSelected,
                        onClick = onOpenRadio,
                    ),
                )
            }
        }
    }
    SonoraNavRail(items = items, hazeState = hazeState, modifier = modifier)
}
