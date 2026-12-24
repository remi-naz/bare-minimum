package dev.ridill.bareminimum.core.designsystem.component

import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.LocalLifecycleOwner

/**
 * [LifecycleEventEffect] with [keys]. When a key changes, the effect starts again: [onEvent] runs
 * once more if the lifecycle is already past an `ON_CREATE`, `ON_START` or `ON_RESUME`
 * [lifecycleEvent]. A new [onEvent] alone never restarts it. `ON_DESTROY` is not supported.
 */
@Composable
internal fun OnLifecycleEventEffect(
    lifecycleEvent: Lifecycle.Event,
    vararg keys: Any?,
    lifecycleOwner: LifecycleOwner = LocalLifecycleOwner.current,
    onEvent: () -> Unit,
) {
    // As a list, because every recomposition makes a new vararg array and arrays compare by identity.
    // The event is a key too, because LifecycleEventEffect keeps listening for its first one.
    key(lifecycleEvent, keys.asList()) {
        LifecycleEventEffect(
            event = lifecycleEvent,
            lifecycleOwner = lifecycleOwner,
            onEvent = onEvent,
        )
    }
}

/**
 * Runs [onStart] on every `ON_START`, and again when one of [keys] changes while started. For work
 * that has to be undone on stop, use `LifecycleStartEffect` from `androidx.lifecycle.compose`.
 */
@Composable
internal fun OnLifecycleStartEffect(
    vararg keys: Any?,
    lifecycleOwner: LifecycleOwner = LocalLifecycleOwner.current,
    onStart: () -> Unit,
) {
    OnLifecycleEventEffect(
        lifecycleEvent = Lifecycle.Event.ON_START,
        keys = keys,
        lifecycleOwner = lifecycleOwner,
        onEvent = onStart,
    )
}

/**
 * Runs [onResume] on every `ON_RESUME`, and again when one of [keys] changes while resumed. For work
 * that has to be undone on pause, use `LifecycleResumeEffect` from `androidx.lifecycle.compose`.
 */
@Composable
internal fun OnLifecycleResumeEffect(
    vararg keys: Any?,
    lifecycleOwner: LifecycleOwner = LocalLifecycleOwner.current,
    onResume: () -> Unit,
) {
    OnLifecycleEventEffect(
        lifecycleEvent = Lifecycle.Event.ON_RESUME,
        keys = keys,
        lifecycleOwner = lifecycleOwner,
        onEvent = onResume,
    )
}
