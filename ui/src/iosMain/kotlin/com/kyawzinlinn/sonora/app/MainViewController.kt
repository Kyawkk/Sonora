package com.kyawzinlinn.sonora.app

import androidx.compose.ui.window.ComposeUIViewController
import com.kyawzinlinn.sonora.di.startSonoraKoinIos
import org.koin.mp.KoinPlatform
import platform.UIKit.UIViewController

/** Called from Swift: starts the app's services once and returns the Compose UI as a view controller. */
fun MainViewController(): UIViewController {
    if (KoinPlatform.getKoinOrNull() == null) startSonoraKoinIos()
    // No 120 Hz opt-in: the app draws at 60 Hz, which halves the energy used while it animates.
    return ComposeUIViewController(configure = { enforceStrictPlistSanityCheck = false }) { SonoraApp() }
}
