package dev.ridill.bareminimum.core.database.di

import androidx.room.RoomDatabase
import dev.ridill.bareminimum.core.common.DispatcherProvider
import dev.ridill.bareminimum.core.database.BareMinimumDatabase
import dev.ridill.bareminimum.core.database.build
import org.koin.core.module.Module
import org.koin.dsl.module

/**
 * The one [BareMinimumDatabase]. Needs [DispatcherProvider] from `commonModule` and the builder from
 * [databasePlatformModule]. DAOs are added here as they appear.
 */
val databaseModule = module {
    single<BareMinimumDatabase> {
        get<RoomDatabase.Builder<BareMinimumDatabase>>().build(queryContext = get<DispatcherProvider>().io)
    }
}

/** Provides the platform's `RoomDatabase.Builder<BareMinimumDatabase>`. */
expect val databasePlatformModule: Module
