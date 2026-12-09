package dev.ridill.bareminimum.core.datastore.di

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import dev.ridill.bareminimum.core.datastore.createPreferencesDataStore
import org.koin.core.module.Module
import org.koin.dsl.module

actual val dataStorePlatformModule: Module = module {
    single<DataStore<Preferences>> { createPreferencesDataStore() }
}
