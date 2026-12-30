package dev.ridill.bareminimum.feature.timer.impl.di

import dev.ridill.bareminimum.feature.timer.impl.today.TodayViewModel
import org.koin.core.module.Module
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

/** The Timer tab's ViewModels. Included in `sharedModule`. */
public val timerModule: Module = module {
    viewModelOf(::TodayViewModel)
}
