package com.kyawzinlinn.sonora.di

import com.kyawzinlinn.sonora.data.importexport.PlaylistImportManager
import com.kyawzinlinn.sonora.data.importexport.SharedLibraryBackupManager
import com.kyawzinlinn.sonora.data.importexport.SpotifyCsvImporter
import com.kyawzinlinn.sonora.data.network.DeezerClient
import com.kyawzinlinn.sonora.feature.detail.ArtistDetailArgs
import com.kyawzinlinn.sonora.feature.detail.ArtistDetailViewModel
import com.kyawzinlinn.sonora.feature.detail.CategoryDetailArgs
import com.kyawzinlinn.sonora.feature.detail.CategoryDetailViewModel
import com.kyawzinlinn.sonora.feature.detail.PlaylistDetailArgs
import com.kyawzinlinn.sonora.feature.detail.PlaylistDetailViewModel
import com.kyawzinlinn.sonora.feature.home.HomeViewModel
import com.kyawzinlinn.sonora.feature.importspotify.ImportSpotifyViewModel
import com.kyawzinlinn.sonora.feature.player.PlaybackViewModel
import com.kyawzinlinn.sonora.feature.library.LibraryViewModel
import com.kyawzinlinn.sonora.feature.radio.RadioViewModel
import com.kyawzinlinn.sonora.feature.recap.SharedRecapViewModel
import com.kyawzinlinn.sonora.feature.search.SearchViewModel
import com.kyawzinlinn.sonora.ui.components.TrackActionsViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

/**
 * ViewModels that live in shared code. Each platform supplies the repositories and controllers
 * they need (the Android app bridges them from Hilt for now).
 */
val sharedViewModelModule = module {
    viewModel { RadioViewModel(get(), get()) }
    viewModel { TrackActionsViewModel(get(), get()) }
    viewModel { LibraryViewModel(get(), get(), get(), get(), getOrNull(), getOrNull(), getOrNull()) }
    viewModel { SearchViewModel(get(), get(), get(), get(), get(), get(), get()) }

    viewModel { HomeViewModel(get(), get(), get(), get(), get(), get(), get(), getOrNull(), getOrNull()) }

    viewModel { PlaybackViewModel(get(), get(), get(), getOrNull(), getOrNull(), getOrNull(), get(), get(), get(), getOrNull(), getOrNull(), getOrNull(), getOrNull(), getOrNull()) }

    single { DeezerClient(getOrNull()) }
    single { SpotifyCsvImporter(get(), get(), getOrNull(), getOrNull()) }
    single { PlaylistImportManager(get()) }
    single { SharedLibraryBackupManager(get()) }
    viewModel { ImportSpotifyViewModel(get()) }
    viewModel { SharedRecapViewModel(get(), get()) }

    // Pages that open a specific item take it as a parameter: parametersOf(XxxArgs(...)).
    viewModel { (args: ArtistDetailArgs) -> ArtistDetailViewModel(args, get(), get(), get(), get()) }
    viewModel { (args: CategoryDetailArgs) -> CategoryDetailViewModel(args, get(), get(), get(), get()) }
    viewModel { (args: PlaylistDetailArgs) -> PlaylistDetailViewModel(args, get(), get(), get(), get(), getOrNull(), getOrNull()) }
}
