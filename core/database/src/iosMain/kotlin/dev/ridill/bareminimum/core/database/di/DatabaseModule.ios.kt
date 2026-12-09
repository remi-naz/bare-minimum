package dev.ridill.bareminimum.core.database.di

import dev.ridill.bareminimum.core.database.databaseBuilder
import org.koin.core.module.Module
import org.koin.dsl.module

internal actual val platformDatabaseModule: Module = module {
    single { databaseBuilder() }
}
