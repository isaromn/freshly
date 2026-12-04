package com.ecoalacena.app

import androidx.compose.ui.window.ComposeUIViewController
import com.ecoalacena.app.di.initKoin
import com.ecoalacena.app.presentation.App

private var isKoinStarted = false

fun MainViewController() = ComposeUIViewController(
    configure = { startKoinOnce() },
) {
    App()
}

/** Starts Koin the first time a view controller is created. */
private fun startKoinOnce() {
    if (isKoinStarted) return
    isKoinStarted = true

    // The API keys come from local.properties at build time, like on Android and Desktop.
    initKoin()
}
