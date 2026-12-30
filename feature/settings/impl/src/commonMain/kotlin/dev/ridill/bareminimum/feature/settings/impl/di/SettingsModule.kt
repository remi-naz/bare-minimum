package dev.ridill.bareminimum.feature.settings.impl.di

import dev.ridill.bareminimum.feature.settings.impl.home.SettingsViewModel
import dev.ridill.bareminimum.feature.settings.impl.schedule.ScheduleViewModel
import org.koin.core.module.Module
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

/** The Settings tab's ViewModels. Included in `sharedModule`. */
public val settingsModule: Module = module {
    viewModelOf(::SettingsViewModel)
    viewModelOf(::ScheduleViewModel)
}
