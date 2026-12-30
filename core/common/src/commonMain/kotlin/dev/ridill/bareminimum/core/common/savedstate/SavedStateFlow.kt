package dev.ridill.bareminimum.core.common.savedstate

import androidx.lifecycle.SavedStateHandle
import androidx.savedstate.SavedState
import androidx.savedstate.serialization.SavedStateConfiguration
import androidx.savedstate.serialization.decodeFromSavedState
import androidx.savedstate.serialization.encodeToSavedState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.serialization.serializer

/**
 * A [MutableStateFlow] for a `@Serializable` ViewModel input (an enum, a `kotlinx-datetime` value,
 * a nullable value) that survives process death (ARCH-69). It starts from the value saved under
 * [key], or from [initialValue] when nothing is saved, and its current value is encoded with
 * kotlinx.serialization whenever the handle saves its state.
 *
 * [DayOfWeek][kotlinx.datetime.DayOfWeek] and [Month][kotlinx.datetime.Month] work on both platforms
 * through the default configuration (`AppSavedStateConfiguration`).
 *
 * Write it only with `update { }` (DEV-85). Call it once per key, and never use the same key with
 * `getStateFlow` or `set`: the provider registered here owns the key, and a second call would
 * replace the first flow's provider.
 */
public inline fun <reified T> SavedStateHandle.savedStateFlow(
    key: String,
    configuration: SavedStateConfiguration = AppSavedStateConfiguration,
    initialValue: () -> T,
): MutableStateFlow<T> {
    val serializer = configuration.serializersModule.serializer<T>()
    val saved = get<SavedState>(key)
    // Checked against the saved state, not with `?:` on the decoded value, so a saved null is
    // restored instead of being replaced by the initial value.
    val restored = if (saved != null) {
        decodeFromSavedState(serializer, saved, configuration)
    } else {
        initialValue()
    }
    val flow = MutableStateFlow(restored)
    setSavedStateProvider(key) { encodeToSavedState(serializer, flow.value, configuration) }
    return flow
}
