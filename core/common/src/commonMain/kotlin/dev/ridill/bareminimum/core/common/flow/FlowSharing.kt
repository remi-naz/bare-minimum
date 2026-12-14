package dev.ridill.bareminimum.core.common.flow

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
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
