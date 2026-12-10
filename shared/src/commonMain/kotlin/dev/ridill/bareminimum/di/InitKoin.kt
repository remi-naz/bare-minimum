package dev.ridill.bareminimum.di

import org.koin.core.context.startKoin
import org.koin.dsl.KoinAppDeclaration

/**
 * Starts Koin once per process. Android calls it from `BareMinimumApplication` (passing
 * `androidContext`), iOS from the `configure` block of `MainViewController`.
 */
fun initKoin(config: KoinAppDeclaration? = null) {
    startKoin {
        config?.invoke(this)
        modules(sharedModule, platformModule)
    }
}
