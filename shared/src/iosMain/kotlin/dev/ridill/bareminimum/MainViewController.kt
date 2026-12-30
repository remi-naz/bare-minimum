package dev.ridill.bareminimum

import androidx.compose.ui.window.ComposeUIViewController
import dev.ridill.bareminimum.di.initKoin
import platform.UIKit.UIViewController

public fun MainViewController(): UIViewController = ComposeUIViewController(
    configure = {
        initKoin()
    }
) { App() }
