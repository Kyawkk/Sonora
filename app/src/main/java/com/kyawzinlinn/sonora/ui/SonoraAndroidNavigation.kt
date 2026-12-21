package com.kyawzinlinn.sonora.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import com.kyawzinlinn.sonora.app.SonoraBottomBar
import com.kyawzinlinn.sonora.app.SonoraNavItem
import com.kyawzinlinn.sonora.app.SonoraNavRail
import com.kyawzinlinn.sonora.navigation.TopLevelDestination
import dev.chrisbanes.haze.HazeState

@Composable
internal fun SonoraAndroidNavRail(
    destinations: List<TopLevelDestination>,
    currentDestination: NavDestination?,
    hazeState: HazeState,
    onSelect: (TopLevelDestination) -> Unit,
    modifier: Modifier = Modifier,
) {
    val items = destinations.toNavItems(currentDestination, onSelect)
    SonoraNavRail(items = items, hazeState = hazeState, modifier = modifier)
}

@Composable
internal fun SonoraAndroidBottomBar(
    destinations: List<TopLevelDestination>,
    currentDestination: NavDestination?,
    hazeState: HazeState,
    onSelect: (TopLevelDestination) -> Unit,
    modifier: Modifier = Modifier,
) {
    val items = destinations.toNavItems(currentDestination, onSelect)
    SonoraBottomBar(items = items, hazeState = hazeState, modifier = modifier)
}

@Composable
private fun List<TopLevelDestination>.toNavItems(
    currentDestination: NavDestination?,
    onSelect: (TopLevelDestination) -> Unit,
): List<SonoraNavItem> = map { destination ->
    val selected = currentDestination?.hierarchy?.any {
        it.hasRoute(destination.route::class)
    } == true
    SonoraNavItem(
        label = stringResource(destination.labelRes),
        selectedIcon = destination.selectedIcon,
        unselectedIcon = destination.unselectedIcon,
        selected = selected,
        onClick = { onSelect(destination) },
    )
}
