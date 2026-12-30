package dev.ridill.bareminimum.feature.calendar.impl.navigation

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import dev.ridill.bareminimum.feature.calendar.api.CalendarRoute
import dev.ridill.bareminimum.feature.calendar.impl.CalendarScreen

/** Adds the Calendar feature's destinations to the app's entry provider. */
public fun EntryProviderScope<NavKey>.calendarEntries() {
    entry<CalendarRoute> {
        CalendarScreen()
    }
}
