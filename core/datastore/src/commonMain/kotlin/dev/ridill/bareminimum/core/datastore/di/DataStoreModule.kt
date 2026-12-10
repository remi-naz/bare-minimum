package dev.ridill.bareminimum.core.datastore.di

import org.koin.core.module.Module

/** Provides the one preferences `DataStore<Preferences>` for the app. */
expect val dataStorePlatformModule: Module
