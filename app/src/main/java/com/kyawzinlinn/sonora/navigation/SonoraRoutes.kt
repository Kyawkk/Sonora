package com.kyawzinlinn.sonora.navigation

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.ui.graphics.vector.ImageVector
import com.kyawzinlinn.sonora.R
import kotlinx.serialization.Serializable

sealed interface SonoraRoute {
    @Serializable
    data object Home : SonoraRoute

    @Serializable
    data object Search : SonoraRoute

    @Serializable
    data object Library : SonoraRoute

    @Serializable
    data object Settings : SonoraRoute

    @Serializable
    data class PlaylistDetail(val playlistId: String) : SonoraRoute

    @Serializable
    data class ArtistDetail(val artistId: String) : SonoraRoute

    @Serializable
    data class CategoryDetail(
        val title: String,
        val browseId: String? = null,
        val browseParams: String? = null,
    ) : SonoraRoute

    @Serializable
    data object RadioStations : SonoraRoute

    @Serializable
    data object ImportSpotify : SonoraRoute

    @Serializable
    data object Equalizer : SonoraRoute

    @Serializable
    data object Recap : SonoraRoute

    @Serializable
    data object LocalSync : SonoraRoute
}

enum class TopLevelDestination(
    val route: SonoraRoute,
    @StringRes val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
) {
    HOME(
        route = SonoraRoute.Home,
        labelRes = R.string.nav_home,
        selectedIcon = Icons.Rounded.Home,
        unselectedIcon = Icons.Outlined.Home,
    ),
    SEARCH(
        route = SonoraRoute.Search,
        labelRes = R.string.nav_search,
        selectedIcon = Icons.Rounded.Search,
        unselectedIcon = Icons.Outlined.Search,
    ),
    LIBRARY(
        route = SonoraRoute.Library,
        labelRes = R.string.nav_library,
        selectedIcon = Icons.Rounded.LibraryMusic,
        unselectedIcon = Icons.Outlined.LibraryMusic,
    ),
    SETTINGS(
        route = SonoraRoute.Settings,
        labelRes = R.string.nav_settings,
        selectedIcon = Icons.Rounded.Settings,
        unselectedIcon = Icons.Outlined.Settings,
    ),
}
