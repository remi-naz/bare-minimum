package dev.ridill.bareminimum.di

import dev.ridill.bareminimum.core.common.di.commonModule
import dev.ridill.bareminimum.core.database.di.databaseModule
import dev.ridill.bareminimum.core.datastore.di.dataStoreModule
import org.koin.core.KoinApplication
import org.koin.core.context.startKoin
import org.koin.core.module.Module
import org.koin.dsl.KoinAppDeclaration

/** Every Koin module in the app. Add each new core or feature module's Koin module here. */
val appModules: List<Module> = listOf(
    commonModule,
    databaseModule,
    dataStoreModule,
)

/**
 * Starts Koin once per process. Android calls it from `BareMinimumApplication` (passing
 * `androidContext`), iOS from `iOSApp.init` through `startDependencyInjection()`.
 */
fun initKoin(config: KoinAppDeclaration? = null): KoinApplication = startKoin {
    config?.invoke(this)
    modules(appModules)
}
