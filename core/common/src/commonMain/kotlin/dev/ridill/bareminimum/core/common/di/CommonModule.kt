package dev.ridill.bareminimum.core.common.di

import dev.ridill.bareminimum.core.common.DefaultDispatcherProvider
import dev.ridill.bareminimum.core.common.DispatcherProvider
import dev.ridill.bareminimum.core.common.time.SystemTimeProvider
import dev.ridill.bareminimum.core.common.time.TimeProvider
import org.koin.dsl.bind
import org.koin.dsl.module

val commonModule = module {
    single { DefaultDispatcherProvider() } bind DispatcherProvider::class
    single<TimeProvider> { SystemTimeProvider() }
}
