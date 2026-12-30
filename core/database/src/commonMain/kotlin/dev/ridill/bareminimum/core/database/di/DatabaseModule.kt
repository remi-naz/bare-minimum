package dev.ridill.bareminimum.core.database.di

import androidx.room.RoomDatabase
import dev.ridill.bareminimum.core.common.DispatcherProvider
import dev.ridill.bareminimum.core.database.BareMinimumDatabase
import dev.ridill.bareminimum.core.database.build
import dev.ridill.bareminimum.core.database.dao.TimeEntryDao
import dev.ridill.bareminimum.core.database.dao.WorkScheduleDao
import org.koin.core.module.Module
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.module

/**
 * The one [BareMinimumDatabase] and its DAOs. Needs [DispatcherProvider] from `commonModule` and
 * the builder from [databasePlatformModule].
 */
public val databaseModule: Module = module {
    singleOf(::provideDatabase)
    singleOf(::provideTimeEntryDao)
    singleOf(::provideWorkScheduleDao)
}

/** Provides the platform's `RoomDatabase.Builder<BareMinimumDatabase>`. */
public expect val databasePlatformModule: Module

internal fun provideDatabase(
    builder: RoomDatabase.Builder<BareMinimumDatabase>,
    dispatchers: DispatcherProvider,
): BareMinimumDatabase = builder.build(queryContext = dispatchers.io)

internal fun provideTimeEntryDao(database: BareMinimumDatabase): TimeEntryDao = database.timeEntryDao()

internal fun provideWorkScheduleDao(database: BareMinimumDatabase): WorkScheduleDao =
    database.workScheduleDao()
