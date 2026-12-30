package dev.ridill.bareminimum.feature.timer.api

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable
import kotlinx.serialization.modules.PolymorphicModuleBuilder

/** The Timer tab's start destination. */
@Serializable
public data object TimerRoute : NavKey

/**
 * Registers every Timer route key for saving the back stack. iOS has no reflection, so the
 * app's navigation state needs each key's serializer listed. Add new Timer keys here.
 */
public fun PolymorphicModuleBuilder<NavKey>.timerNavKeys() {
    subclass(TimerRoute::class, TimerRoute.serializer())
}
