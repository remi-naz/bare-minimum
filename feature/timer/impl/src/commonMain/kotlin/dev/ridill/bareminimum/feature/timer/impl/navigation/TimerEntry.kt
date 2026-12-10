package dev.ridill.bareminimum.feature.timer.impl.navigation

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import dev.ridill.bareminimum.feature.timer.api.TimerRoute
import dev.ridill.bareminimum.feature.timer.impl.today.TodayRoute

/**
 * Adds the Timer feature's destinations to the app's entry provider. [onOpenEntry] opens the
 * entry editor for an entry id.
 */
fun EntryProviderScope<NavKey>.timerEntries(onOpenEntry: (Long) -> Unit) {
    entry<TimerRoute> {
        TodayRoute(onOpenEntry = onOpenEntry)
    }
}
