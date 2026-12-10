package dev.ridill.bareminimum.di

import dev.ridill.bareminimum.core.common.di.commonModule
import dev.ridill.bareminimum.core.database.di.databaseModule
import org.koin.core.module.Module
import org.koin.dsl.module

/** Definitions written once in common code. Add each new core or feature module's Koin module here. */
val sharedModule: Module = module {
    includes(
        commonModule,
        databaseModule,
    )
}

/** Definitions that need a platform API (file paths, Android Context, notifications). */
expect val platformModule: Module
