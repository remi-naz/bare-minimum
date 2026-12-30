package dev.ridill.bareminimum.feature.calendar.api

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable
import kotlinx.serialization.modules.PolymorphicModuleBuilder

/** The Calendar tab's start destination. */
@Serializable
public data object CalendarRoute : NavKey

/**
 * Registers every Calendar route key for saving the back stack. iOS has no reflection, so the
 * app's navigation state needs each key's serializer listed. Add new Calendar keys here.
 */
public fun PolymorphicModuleBuilder<NavKey>.calendarNavKeys() {
    subclass(CalendarRoute::class, CalendarRoute.serializer())
}
