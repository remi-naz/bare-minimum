package dev.ridill.bareminimum.core.database.di

import dev.ridill.bareminimum.core.database.databaseBuilder
import org.koin.core.module.Module
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.module

public actual val databasePlatformModule: Module = module {
    singleOf(::databaseBuilder)
}
