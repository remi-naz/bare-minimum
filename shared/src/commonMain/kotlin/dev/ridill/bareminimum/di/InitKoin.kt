package dev.ridill.bareminimum.di

import dev.ridill.bareminimum.core.common.DispatcherProvider
import dev.ridill.bareminimum.core.domain.usecase.InitializeAppDataUseCase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import org.koin.core.Koin
import org.koin.core.context.startKoin
import org.koin.dsl.KoinAppDeclaration

/**
 * Starts Koin once per process, then runs launch-time housekeeping (default schedule on first
 * launch, purge of soft-deleted entries). Android calls it from `BareMinimumApplication` (passing
 * `androidContext`), iOS from the `configure` block of `MainViewController`.
 */
public fun initKoin(config: KoinAppDeclaration? = null) {
    val koin = startKoin {
        config?.invoke(this)
        modules(sharedModule, platformModule)
    }.koin
    initializeAppData(koin)
}

/** Runs in the background so launch is not blocked. Screens update when the data changes. */
private fun initializeAppData(koin: Koin) {
    val dispatchers = koin.get<DispatcherProvider>()
    val initializeAppData = koin.get<InitializeAppDataUseCase>()
    CoroutineScope(SupervisorJob() + dispatchers.io).launch {
        // A failure here must not crash the app; the next launch tries again.
        runCatching { initializeAppData() }
    }
}
