package dev.ridill.bareminimum.feature.timesheet.impl.di

import dev.ridill.bareminimum.feature.timesheet.impl.history.TimesheetViewModel
import org.koin.core.module.Module
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

/** The Timesheet tab's ViewModels. Included in `sharedModule`. */
public val timesheetModule: Module = module {
    viewModelOf(::TimesheetViewModel)
}
