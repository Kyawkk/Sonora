package com.kyawzinlinn.sonora.ui

import androidx.navigation.toRoute
import com.kyawzinlinn.sonora.feature.detail.ArtistDetailArgs
import com.kyawzinlinn.sonora.feature.detail.CategoryDetailArgs
import com.kyawzinlinn.sonora.feature.detail.PlaylistDetailArgs
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.windowsizeclass.WindowSizeClass
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.kyawzinlinn.sonora.R
import com.kyawzinlinn.sonora.common.AppText
import com.kyawzinlinn.sonora.core.designsystem.component.OfflineBanner
import com.kyawzinlinn.sonora.core.designsystem.theme.SonoraMotion
import com.kyawzinlinn.sonora.domain.model.SongItem
import com.kyawzinlinn.sonora.domain.repository.DownloadItem
import com.kyawzinlinn.sonora.feature.detail.ArtistDetailScreen
import com.kyawzinlinn.sonora.feature.detail.CategoryDetailScreen
import com.kyawzinlinn.sonora.feature.detail.PlaylistDetailScreen
import com.kyawzinlinn.sonora.feature.equalizer.EqualizerScreen
import com.kyawzinlinn.sonora.feature.home.HomeScreen
import com.kyawzinlinn.sonora.feature.importspotify.ImportSpotifyScreen
import com.kyawzinlinn.sonora.feature.library.LibraryScreen
import com.kyawzinlinn.sonora.feature.player.LyricsUiState
import com.kyawzinlinn.sonora.feature.player.MiniPlayer
import com.kyawzinlinn.sonora.feature.player.NowPlayingScreen
import com.kyawzinlinn.sonora.feature.radio.RadioScreen
import com.kyawzinlinn.sonora.feature.recap.RecapScreen
import com.kyawzinlinn.sonora.feature.search.SearchScreen
import com.kyawzinlinn.sonora.feature.settings.SettingsScreen
import com.kyawzinlinn.sonora.feature.sync.LocalSyncScreen
import com.kyawzinlinn.sonora.navigation.SonoraRoute
import com.kyawzinlinn.sonora.navigation.TopLevelDestination
import com.kyawzinlinn.sonora.playback.model.PlaybackPosition
import com.kyawzinlinn.sonora.playback.model.PlaybackSnapshot
import com.kyawzinlinn.sonora.playback.model.PlaybackStatus
import com.kyawzinlinn.sonora.ui.components.LocalHazeState
import com.kyawzinlinn.sonora.ui.components.LocalMiniPlayerBottomPadding
import com.kyawzinlinn.sonora.ui.components.LocalNavRailStartPadding
import com.kyawzinlinn.sonora.ui.components.sonoraFrostedGlass
import com.kyawzinlinn.sonora.ui.motion.ArtworkHandoff
import com.kyawzinlinn.sonora.ui.motion.LocalArtworkHandoff
import com.kyawzinlinn.sonora.ui.motion.LocalSharedTransitionScope
import com.kyawzinlinn.sonora.ui.motion.ProvideNavAnimatedScope
import com.kyawzinlinn.sonora.ui.motion.SonoraTransitions
import dev.chrisbanes.haze.hazeEffect
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.materials.HazeMaterials
import dev.chrisbanes.haze.rememberHazeState
import kotlin.math.roundToInt
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch

/**
 * Every screen in the app and how it navigates to the others. Kept out of [SonoraAppShell]
 * so the shell only deals with layout, bars and the player.
 */
internal fun NavGraphBuilder.sonoraDestinations(
    navController: NavHostController,
    isOfflineMode: Boolean,
    currentTrackId: String?,
    showMessage: (String) -> Unit,
) {
    composable<SonoraRoute.Home> {
        ProvideNavAnimatedScope(this, edgeToEdge = true) {
        HomeScreen(
            currentPlayingTrackId = currentTrackId,
            onPlaylistClick = { playlistId ->
                navController.navigate(SonoraRoute.PlaylistDetail(playlistId))
            },
            onArtistClick = { artistId ->
                navController.navigate(SonoraRoute.ArtistDetail(artistId))
            },
            onSeeAllClick = { shelf ->
                navController.navigate(
                    SonoraRoute.CategoryDetail(
                        title = shelf.title,
                        browseId = shelf.browseId,
                        browseParams = shelf.browseParams,
                    ),
                )
            },
            onRadioClick = {
                navController.navigate(SonoraRoute.RadioStations)
            },
            onGenreClick = { title, browseId, params ->
                navController.navigate(
                    SonoraRoute.CategoryDetail(
                        title = title,
                        browseId = browseId,
                        browseParams = params,
                    ),
                )
            },
            onShowMessage = showMessage,
        )
        }
    }
    composable<SonoraRoute.Search> {
        ProvideNavAnimatedScope(this, edgeToEdge = true) {
        SearchScreen(
            isOfflineMode = isOfflineMode,
            currentPlayingTrackId = currentTrackId,
            onPlaylistClick = { playlistId ->
                navController.navigate(SonoraRoute.PlaylistDetail(playlistId))
            },
            onArtistClick = { artistId ->
                navController.navigate(SonoraRoute.ArtistDetail(artistId))
            },
            onCategoryClick = { title ->
                navController.navigate(SonoraRoute.CategoryDetail(title = title))
            },
            onShowMessage = showMessage,
            modifier = Modifier.padding(start = LocalNavRailStartPadding.current),
        )
        }
    }
    composable<SonoraRoute.Library> {
        ProvideNavAnimatedScope(this, edgeToEdge = true) {
        LibraryScreen(
            currentPlayingTrackId = currentTrackId,
            onPlaylistClick = { playlistId ->
                navController.navigate(SonoraRoute.PlaylistDetail(playlistId))
            },
            onArtistClick = { artistId ->
                navController.navigate(SonoraRoute.ArtistDetail(artistId))
            },
            onImportSpotifyClick = {
                navController.navigate(SonoraRoute.ImportSpotify)
            },
            onRecapClick = {
                navController.navigate(SonoraRoute.Recap)
            },
            onShowMessage = showMessage,
            modifier = Modifier.padding(start = LocalNavRailStartPadding.current),
        )
        }
    }
    composable<SonoraRoute.ImportSpotify> {
        ProvideNavAnimatedScope(this, edgeToEdge = true) {
        ImportSpotifyScreen(
            onBackClick = { navController.popBackStack() },
        )
        }
    }
    composable<SonoraRoute.Settings> {
        ProvideNavAnimatedScope(this, edgeToEdge = true) {
        SettingsScreen(
            onEqualizerClick = {
                navController.navigate(SonoraRoute.Equalizer)
            },
            onLocalSyncClick = {
                navController.navigate(SonoraRoute.LocalSync)
            },
            onShowMessage = showMessage,
            modifier = Modifier.padding(start = LocalNavRailStartPadding.current),
        )
        }
    }
    composable<SonoraRoute.Equalizer> {
        ProvideNavAnimatedScope(this, edgeToEdge = true) {
        EqualizerScreen(
            onBackClick = { navController.popBackStack() },
        )
        }
    }
    composable<SonoraRoute.Recap> {
        ProvideNavAnimatedScope(this, edgeToEdge = true) {
        RecapScreen(
            currentPlayingTrackId = currentTrackId,
            onBackClick = { navController.popBackStack() },
        )
        }
    }
    composable<SonoraRoute.LocalSync> {
        ProvideNavAnimatedScope(this) {
        LocalSyncScreen(
            onBackClick = { navController.popBackStack() },
        )
        }
    }
    composable<SonoraRoute.PlaylistDetail> { entry ->
        val route = entry.toRoute<SonoraRoute.PlaylistDetail>()
        ProvideNavAnimatedScope(this, edgeToEdge = true) {
        PlaylistDetailScreen(
            viewModel = koinViewModel(parameters = { parametersOf(PlaylistDetailArgs(route.playlistId)) }),
            currentPlayingTrackId = currentTrackId,
            onBackClick = { navController.popBackStack() },
            onShowMessage = showMessage,
            onPlaylistClick = { playlistId ->
                navController.navigate(SonoraRoute.PlaylistDetail(playlistId))
            },
            onArtistClick = { artistId ->
                navController.navigate(SonoraRoute.ArtistDetail(artistId))
            },
            onSeeAllClick = { section ->
                navController.navigate(
                    SonoraRoute.CategoryDetail(
                        title = section.title,
                        browseId = section.browseId,
                        browseParams = section.browseParams,
                    ),
                )
            },
        )
        }
    }
    composable<SonoraRoute.ArtistDetail> { entry ->
        val route = entry.toRoute<SonoraRoute.ArtistDetail>()
        ProvideNavAnimatedScope(this, edgeToEdge = true) {
        ArtistDetailScreen(
            viewModel = koinViewModel(parameters = { parametersOf(ArtistDetailArgs(route.artistId)) }),
            currentPlayingTrackId = currentTrackId,
            onBackClick = { navController.popBackStack() },
            onPlaylistClick = { playlistId ->
                navController.navigate(SonoraRoute.PlaylistDetail(playlistId))
            },
            onArtistClick = { artistId ->
                navController.navigate(SonoraRoute.ArtistDetail(artistId))
            },
            onSeeAllClick = { section ->
                navController.navigate(
                    SonoraRoute.CategoryDetail(
                        title = section.title,
                        browseId = section.browseId,
                        browseParams = section.browseParams,
                    ),
                )
            },
            onShowMessage = showMessage,
        )
        }
    }
    composable<SonoraRoute.CategoryDetail> { entry ->
        val route = entry.toRoute<SonoraRoute.CategoryDetail>()
        ProvideNavAnimatedScope(this, edgeToEdge = true) {
        CategoryDetailScreen(
            viewModel = koinViewModel(
                parameters = { parametersOf(CategoryDetailArgs(route.title, route.browseId, route.browseParams)) },
            ),
            currentPlayingTrackId = currentTrackId,
            onBackClick = { navController.popBackStack() },
            onPlaylistClick = { playlistId ->
                navController.navigate(SonoraRoute.PlaylistDetail(playlistId))
            },
            onShowMessage = showMessage,
            onSeeAllClick = { section ->
                navController.navigate(
                    SonoraRoute.CategoryDetail(
                        title = section.title,
                        browseId = section.browseId,
                        browseParams = section.browseParams,
                    ),
                )
            },
        )
        }
    }
    composable<SonoraRoute.RadioStations> {
        ProvideNavAnimatedScope(this, edgeToEdge = true) {
        RadioScreen(
            currentPlayingTrackId = currentTrackId,
            onBackClick = { navController.popBackStack() },
        )
        }
    }
}
