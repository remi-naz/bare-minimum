package dev.ridill.bareminimum.core.domain.di

import dev.ridill.bareminimum.core.domain.usecase.InitializeAppDataUseCase
import org.koin.core.module.Module
import org.koin.core.module.dsl.factoryOf
import org.koin.dsl.module

/** Use cases. Repository implementations come from `dataModule` in `core:data`. */
public val domainModule: Module = module {
    factoryOf(::InitializeAppDataUseCase)
}
