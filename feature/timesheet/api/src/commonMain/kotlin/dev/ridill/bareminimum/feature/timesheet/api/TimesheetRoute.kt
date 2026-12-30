package dev.ridill.bareminimum.feature.timesheet.api

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable
import kotlinx.serialization.modules.PolymorphicModuleBuilder

/** The Timesheet tab's start destination. */
@Serializable
public data object TimesheetRoute : NavKey

/**
 * Registers every Timesheet route key for saving the back stack. iOS has no reflection, so the
 * app's navigation state needs each key's serializer listed. Add new Timesheet keys here.
 */
public fun PolymorphicModuleBuilder<NavKey>.timesheetNavKeys() {
    subclass(TimesheetRoute::class, TimesheetRoute.serializer())
}
