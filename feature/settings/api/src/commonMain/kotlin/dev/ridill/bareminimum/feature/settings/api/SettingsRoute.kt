package dev.ridill.bareminimum.feature.settings.api

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable
import kotlinx.serialization.modules.PolymorphicModuleBuilder

/** The Settings tab's start destination. */
@Serializable
public data object SettingsRoute : NavKey

/** The work schedule editor (spec "Schedule"), opened from Settings. */
@Serializable
public data object ScheduleRoute : NavKey

/**
 * Registers every Settings route key for saving the back stack. iOS has no reflection, so the
 * app's navigation state needs each key's serializer listed. Add new Settings keys here.
 */
public fun PolymorphicModuleBuilder<NavKey>.settingsNavKeys() {
    subclass(SettingsRoute::class, SettingsRoute.serializer())
    subclass(ScheduleRoute::class, ScheduleRoute.serializer())
}
