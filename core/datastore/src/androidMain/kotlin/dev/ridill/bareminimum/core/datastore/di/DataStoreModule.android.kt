package dev.ridill.bareminimum.core.datastore.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import dev.ridill.bareminimum.core.datastore.createPreferencesDataStore
import org.koin.core.module.Module
import org.koin.dsl.module

// Context comes from androidContext() in the app's startKoin.
actual val dataStorePlatformModule: Module = module {
    single<DataStore<Preferences>> { createPreferencesDataStore(get<Context>()) }
}
