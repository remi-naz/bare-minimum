package dev.ridill.bareminimum.feature.timesheet.impl.navigation

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import dev.ridill.bareminimum.feature.timesheet.api.TimesheetRoute
import dev.ridill.bareminimum.feature.timesheet.impl.TimesheetScreen

/** Adds the Timesheet feature's destinations to the app's entry provider. */
fun EntryProviderScope<NavKey>.timesheetEntries() {
    entry<TimesheetRoute> {
        TimesheetScreen()
    }
}
