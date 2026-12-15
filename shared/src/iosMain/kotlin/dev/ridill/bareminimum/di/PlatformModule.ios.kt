package dev.ridill.bareminimum.di

import dev.ridill.bareminimum.core.database.di.databasePlatformModule
import dev.ridill.bareminimum.core.datastore.di.dataStorePlatformModule
import org.koin.core.module.Module
import org.koin.dsl.module

internal actual val platformModule: Module = module {
    includes(
        databasePlatformModule,
        dataStorePlatformModule,
    )
}
