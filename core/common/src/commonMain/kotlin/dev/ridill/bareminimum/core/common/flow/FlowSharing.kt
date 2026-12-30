package dev.ridill.bareminimum.core.common.flow

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.shareIn
import kotlinx.coroutines.flow.stateIn

/** How long a shared flow keeps its upstream running after the last subscriber leaves. */
internal const val DefaultStopTimeoutMillis: Long = 5_000

/**
 * The default for flows shared by a ViewModel: active while collected, and for
 * [DefaultStopTimeoutMillis] after, so a configuration change does not restart the upstream.
 */
internal val DefaultSharingStarted: SharingStarted = SharingStarted.WhileSubscribed(DefaultStopTimeoutMillis)

/**
 * Shares this flow as a [StateFlow] in [scope], starting from [initialValue]. Use it for the
 * `uiState` a ViewModel exposes: `combine(...) { ... }.toStateFlow(viewModelScope, UiState())`.
 */
public fun <T> Flow<T>.toStateFlow(
    scope: CoroutineScope,
    initialValue: T,
    started: SharingStarted = DefaultSharingStarted,
): StateFlow<T> = stateIn(scope, started, initialValue)

/**
 * Shares this flow in [scope], replaying its latest value to new subscribers. Only for an
 * intermediate flow that several others in a ViewModel read and that must not run twice (such
 * as a clock ticker), and that has no real initial value. Everything else stays a plain `Flow`,
 * and what the UI observes is a [StateFlow] from [toStateFlow].
 */
public fun <T> Flow<T>.toSharedFlow(
    scope: CoroutineScope,
    started: SharingStarted = DefaultSharingStarted,
): SharedFlow<T> = shareIn(scope, started, replay = 1)
