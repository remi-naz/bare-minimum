package dev.ridill.bareminimum.core.datastore.di

import dev.ridill.bareminimum.core.datastore.SettingsDataSource
import org.koin.core.module.Module
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.module

/** Data sources over the preferences DataStore from [dataStorePlatformModule]. */
public val dataStoreModule: Module = module {
    singleOf(::SettingsDataSource)
}

/** Provides the one preferences `DataStore<Preferences>` for the app. */
public expect val dataStorePlatformModule: Module
