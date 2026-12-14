package com.kyawzinlinn.sonora.app

import androidx.compose.ui.window.ComposeUIViewController
import com.kyawzinlinn.sonora.di.startSonoraKoinIos
import org.koin.mp.KoinPlatform
import platform.UIKit.UIViewController

/** Called from Swift: starts the app's services once and returns the Compose UI as a view controller. */
fun MainViewController(): UIViewController {
    if (KoinPlatform.getKoinOrNull() == null) startSonoraKoinIos()
    return ComposeUIViewController { SonoraApp() }
}
