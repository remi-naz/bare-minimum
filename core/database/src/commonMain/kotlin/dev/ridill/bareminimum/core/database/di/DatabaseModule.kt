package dev.ridill.bareminimum.core.database.di

import androidx.room.RoomDatabase
import dev.ridill.bareminimum.core.common.DispatcherProvider
import dev.ridill.bareminimum.core.database.BareMinimumDatabase
import dev.ridill.bareminimum.core.database.build
import org.koin.core.module.Module
import org.koin.dsl.module

/** Provides the platform's `RoomDatabase.Builder<BareMinimumDatabase>`. */
internal expect val platformDatabaseModule: Module

/** The one [BareMinimumDatabase]. Needs [DispatcherProvider] from `commonModule`. DAOs are added here as they appear. */
val databaseModule = module {
    includes(platformDatabaseModule)
    single<BareMinimumDatabase> {
        get<RoomDatabase.Builder<BareMinimumDatabase>>().build(queryContext = get<DispatcherProvider>().io)
    }
}
