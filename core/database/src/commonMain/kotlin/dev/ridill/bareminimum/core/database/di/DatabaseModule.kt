package dev.ridill.bareminimum.core.database.di

import androidx.room.RoomDatabase
import dev.ridill.bareminimum.core.common.DispatcherProvider
import dev.ridill.bareminimum.core.database.BareMinimumDatabase
import dev.ridill.bareminimum.core.database.build
import org.koin.core.module.Module
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.module

/**
 * The one [BareMinimumDatabase]. Needs [DispatcherProvider] from `commonModule` and the builder from
 * [databasePlatformModule]. DAOs are added here as they appear.
 */
val databaseModule = module {
    singleOf(::provideDatabase)
}

/** Provides the platform's `RoomDatabase.Builder<BareMinimumDatabase>`. */
expect val databasePlatformModule: Module

internal fun provideDatabase(
    builder: RoomDatabase.Builder<BareMinimumDatabase>,
    dispatchers: DispatcherProvider,
): BareMinimumDatabase = builder.build(queryContext = dispatchers.io)
