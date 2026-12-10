package dev.ridill.bareminimum.feature.timer.impl.navigation

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import dev.ridill.bareminimum.feature.timer.api.TimerRoute
import dev.ridill.bareminimum.feature.timer.impl.TimerScreen

/** Adds the Timer feature's destinations to the app's entry provider. */
fun EntryProviderScope<NavKey>.timerEntries() {
    entry<TimerRoute> {
        TimerScreen()
    }
}
