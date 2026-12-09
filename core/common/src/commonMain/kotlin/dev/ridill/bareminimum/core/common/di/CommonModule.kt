package dev.ridill.bareminimum.core.common.di

import dev.ridill.bareminimum.core.common.DefaultDispatcherProvider
import dev.ridill.bareminimum.core.common.DispatcherProvider
import dev.ridill.bareminimum.core.common.time.SystemTimeProvider
import dev.ridill.bareminimum.core.common.time.TimeProvider
import org.koin.core.module.dsl.bind
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.module

val commonModule = module {
    singleOf(::DefaultDispatcherProvider) { bind<DispatcherProvider>() }
    singleOf(::SystemTimeProvider) { bind<TimeProvider>() }
}
