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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.kyawzinlinn.sonora.core.designsystem.resources.Res
import com.kyawzinlinn.sonora.core.designsystem.resources.nav_home
import com.kyawzinlinn.sonora.core.designsystem.resources.nav_library
import com.kyawzinlinn.sonora.core.designsystem.resources.nav_search
import com.kyawzinlinn.sonora.core.designsystem.resources.nav_settings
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

/** Frosted bottom bar, identical to the Android one (60 dp, hairline divider, icon + label). */
@Composable
fun SonoraBottomBar(selected: AppTab, onSelect: (AppTab) -> Unit, hazeState: HazeState?) {
    Surface(
        color = Color.Transparent,
        modifier = Modifier.fillMaxWidth().sonoraFrostedGlass(hazeState = hazeState),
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
                AppTab.entries.forEach { tab ->
                    val isSelected = tab == selected
                    val label = stringResource(tab.label)
                    val tint = if (isSelected) {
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
                                onClick = { onSelect(tab) },
                            )
                            .padding(vertical = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Icon(
                            imageVector = if (isSelected) tab.selectedIcon else tab.unselectedIcon,
                            contentDescription = label,
                            tint = tint,
                            modifier = Modifier.size(22.dp),
                        )
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                            ),
                            color = tint,
                        )
                    }
                }
            }
        }
    }
}

/** Frosted navigation rail for wide windows (Desktop, iPad), like Android tablets. */
@Composable
fun SonoraNavRail(selected: AppTab, onSelect: (AppTab) -> Unit, hazeState: HazeState?) {
    NavigationRail(
        containerColor = Color.Transparent,
        modifier = Modifier
            .width(80.dp)
            .fillMaxHeight()
            .sonoraFrostedGlass(hazeState = hazeState)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        AppTab.entries.forEach { tab ->
            val isSelected = tab == selected
            val label = stringResource(tab.label)
            NavigationRailItem(
                selected = isSelected,
                onClick = { onSelect(tab) },
                icon = {
                    Icon(
                        imageVector = if (isSelected) tab.selectedIcon else tab.unselectedIcon,
                        contentDescription = label,
                    )
                },
                label = { Text(label) },
            )
        }
    }
}
