package dev.ridill.bareminimum.core.common.flow

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.shareIn
import kotlinx.coroutines.flow.stateIn

/** How long a shared flow keeps its upstream running after the last subscriber leaves. */
const val DefaultStopTimeoutMillis: Long = 5_000

/**
 * The default for flows shared by a ViewModel: active while collected, and for
 * [DefaultStopTimeoutMillis] after, so a configuration change does not restart the upstream.
 */
val DefaultSharingStarted: SharingStarted = SharingStarted.WhileSubscribed(DefaultStopTimeoutMillis)

/**
 * Shares this flow as a [StateFlow] in [scope], starting from [initialValue]. Use it for the
 * `uiState` a ViewModel exposes: `combine(...) { ... }.toStateFlow(viewModelScope, UiState())`.
 */
fun <T> Flow<T>.toStateFlow(
    scope: CoroutineScope,
    initialValue: T,
    started: SharingStarted = DefaultSharingStarted,
): StateFlow<T> = stateIn(scope, started, initialValue)

/**
 * Shares this flow in [scope], replaying its latest value to new subscribers. For a flow that
 * several others in a ViewModel read and that has no sensible initial value (so it cannot be a
 * [StateFlow] without inventing one); prefer [toStateFlow] for anything the UI observes.
 */
fun <T> Flow<T>.shareLatest(
    scope: CoroutineScope,
    started: SharingStarted = DefaultSharingStarted,
): SharedFlow<T> = shareIn(scope, started, replay = 1)
