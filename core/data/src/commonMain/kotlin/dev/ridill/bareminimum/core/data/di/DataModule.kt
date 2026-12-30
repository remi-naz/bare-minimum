package dev.ridill.bareminimum.core.data.di

import dev.ridill.bareminimum.core.data.repository.OfflineSettingsRepository
import dev.ridill.bareminimum.core.data.repository.OfflineTimeEntryRepository
import dev.ridill.bareminimum.core.data.repository.OfflineWorkScheduleRepository
import dev.ridill.bareminimum.core.domain.repository.SettingsRepository
import dev.ridill.bareminimum.core.domain.repository.TimeEntryRepository
import dev.ridill.bareminimum.core.domain.repository.WorkScheduleRepository
import org.koin.core.module.Module
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.bind
import org.koin.dsl.module

/**
 * Repository implementations behind the `core:domain` interfaces. Needs the DAOs from
 * `databaseModule` and the data sources from `dataStoreModule`.
 */
public val dataModule: Module = module {
    singleOf(::OfflineTimeEntryRepository) bind TimeEntryRepository::class
    singleOf(::OfflineWorkScheduleRepository) bind WorkScheduleRepository::class
    singleOf(::OfflineSettingsRepository) bind SettingsRepository::class
}
