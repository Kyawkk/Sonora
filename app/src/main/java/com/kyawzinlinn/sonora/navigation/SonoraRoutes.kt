package com.kyawzinlinn.sonora.navigation

import androidx.annotation.StringRes
import androidx.compose.ui.graphics.vector.ImageVector
import com.kyawzinlinn.sonora.R
import com.kyawzinlinn.sonora.core.designsystem.icon.SonoraIcons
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
        selectedIcon = SonoraIcons.HomeFilled,
        unselectedIcon = SonoraIcons.HomeOutlined,
    ),
    SEARCH(
        route = SonoraRoute.Search,
        labelRes = R.string.nav_search,
        selectedIcon = SonoraIcons.SearchBold,
        unselectedIcon = SonoraIcons.SearchOutlined,
    ),
    LIBRARY(
        route = SonoraRoute.Library,
        labelRes = R.string.nav_library,
        selectedIcon = SonoraIcons.LibraryFilled,
        unselectedIcon = SonoraIcons.LibraryOutlined,
    ),
    SETTINGS(
        route = SonoraRoute.Settings,
        labelRes = R.string.nav_settings,
        selectedIcon = SonoraIcons.SettingsFilled,
        unselectedIcon = SonoraIcons.SettingsOutlined,
    ),
}
