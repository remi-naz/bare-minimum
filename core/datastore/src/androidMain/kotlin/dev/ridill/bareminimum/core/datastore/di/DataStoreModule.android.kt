package dev.ridill.bareminimum.core.datastore.di

import dev.ridill.bareminimum.core.datastore.createPreferencesDataStore
import org.koin.core.module.Module
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.module

// The Context parameter comes from androidContext() in the app's initKoin.
public actual val dataStorePlatformModule: Module = module {
    singleOf(::createPreferencesDataStore)
}
