package dev.ridill.bareminimum.core.domain.di

import dev.ridill.bareminimum.core.domain.usecase.InitializeAppDataUseCase
import org.koin.core.module.dsl.factoryOf
import org.koin.dsl.module

/** Use cases. Repository implementations come from `dataModule` in `core:data`. */
val domainModule = module {
    factoryOf(::InitializeAppDataUseCase)
}
