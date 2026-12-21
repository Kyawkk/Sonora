package com.kyawzinlinn.sonora.app

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.luminance
import dev.chrisbanes.haze.HazeTint
import androidx.compose.ui.graphics.Color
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
    Home(Res.string.nav_home, Icons.Rounded.Home, Icons.Outlined.Home),
    Search(Res.string.nav_search, Icons.Rounded.Search, Icons.Outlined.Search),
    Library(Res.string.nav_library, Icons.Rounded.LibraryMusic, Icons.Outlined.LibraryMusic),
    Settings(Res.string.nav_settings, Icons.Rounded.Settings, Icons.Outlined.Settings),
}

/** Platform-agnostic nav item rendered by [SonoraBottomBar] and [SonoraNavRail]. */
data class SonoraNavItem(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val selected: Boolean,
    val onClick: () -> Unit,
)

/** Frosted bottom bar (60 dp, hairline divider, icon + label) shared across all platforms. */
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
                modifier = Modifier.fillMaxWidth().navigationBarsPadding().height(60.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                items.forEach { item ->
                    val tint = if (item.selected) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = item.onClick,
                            )
                            .padding(vertical = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Icon(
                            imageVector = if (item.selected) item.selectedIcon else item.unselectedIcon,
                            contentDescription = item.label,
                            tint = tint,
                            modifier = Modifier.size(22.dp),
                        )
                        Text(
                            text = item.label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (item.selected) FontWeight.SemiBold else FontWeight.Medium,
                            ),
                            color = tint,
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
    val hairline = MaterialTheme.colorScheme.outlineVariant
    NavigationRail(
        containerColor = Color.Transparent,
        modifier = modifier
            .width(80.dp)
            .fillMaxHeight()
            .sonoraFrostedGlass(hazeState = hazeState, style = SonoraGlassStyle.UltraThin)
            .drawBehind {
                drawLine(
                    color = hairline.copy(alpha = 0.12f),
                    start = Offset(size.width - 0.5f, 0f),
                    end = Offset(size.width - 0.5f, size.height),
                    strokeWidth = 1.dp.toPx(),
                )
            }
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        items.forEach { item ->
            NavigationRailItem(
                selected = item.selected,
                onClick = item.onClick,
                icon = {
                    Icon(
                        imageVector = if (item.selected) item.selectedIcon else item.unselectedIcon,
                        contentDescription = item.label,
                    )
                },
                label = { Text(item.label) },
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
) {
    val items = AppTab.entries.map { tab ->
        SonoraNavItem(
            label = stringResource(tab.label),
            selectedIcon = tab.selectedIcon,
            unselectedIcon = tab.unselectedIcon,
            selected = tab == selected,
            onClick = { onSelect(tab) },
        )
    }
    SonoraNavRail(items = items, hazeState = hazeState, modifier = modifier)
}
