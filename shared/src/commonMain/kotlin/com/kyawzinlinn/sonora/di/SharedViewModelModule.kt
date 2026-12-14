package com.kyawzinlinn.sonora.di

import com.kyawzinlinn.sonora.feature.library.LibraryViewModel
import com.kyawzinlinn.sonora.feature.radio.RadioViewModel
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
    viewModel { LibraryViewModel(get(), get(), get(), get()) }
    viewModel { SearchViewModel(get(), get(), get(), get(), get(), get(), get()) }
}
