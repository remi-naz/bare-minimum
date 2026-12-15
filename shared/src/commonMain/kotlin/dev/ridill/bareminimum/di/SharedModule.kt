package dev.ridill.bareminimum.di

import dev.ridill.bareminimum.core.common.di.commonModule
import dev.ridill.bareminimum.core.data.di.dataModule
import dev.ridill.bareminimum.core.database.di.databaseModule
import dev.ridill.bareminimum.core.datastore.di.dataStoreModule
import dev.ridill.bareminimum.core.domain.di.domainModule
import dev.ridill.bareminimum.feature.entry.impl.di.entryModule
import dev.ridill.bareminimum.feature.settings.impl.di.settingsModule
import dev.ridill.bareminimum.feature.timer.impl.di.timerModule
import dev.ridill.bareminimum.feature.timesheet.impl.di.timesheetModule
import org.koin.core.module.Module
import org.koin.dsl.module

/** Definitions written once in common code. Add each new core or feature module's Koin module here. */
internal val sharedModule: Module = module {
    includes(
        commonModule,
        databaseModule,
        dataStoreModule,
        dataModule,
        domainModule,
        timerModule,
        timesheetModule,
        settingsModule,
        entryModule,
    )
}

/** Definitions that need a platform API (file paths, Android Context, notifications). */
internal expect val platformModule: Module
