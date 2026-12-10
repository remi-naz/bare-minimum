package dev.ridill.bareminimum

import androidx.compose.ui.window.ComposeUIViewController
import dev.ridill.bareminimum.di.initKoin

fun MainViewController() = ComposeUIViewController(
    configure = {
        initKoin()
    }
) { App() }
