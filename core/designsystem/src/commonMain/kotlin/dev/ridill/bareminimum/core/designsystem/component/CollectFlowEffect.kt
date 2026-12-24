package dev.ridill.bareminimum.core.designsystem.component

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.flow.Flow

/**
 * Collects [flow] while the lifecycle is at least started. Collecting starts again after a stop, and
 * when [flow] or one of [keys] changes; a new [onCollect] alone never restarts it. Pass a [flow] that
 * is the same instance on every recomposition. Values sent while stopped are only kept if the flow
 * buffers them, as a ViewModel's `effects` channel does.
 */
@Composable
internal fun <T> CollectFlowEffect(
    flow: Flow<T>,
    vararg keys: Any?,
    lifecycleOwner: LifecycleOwner = LocalLifecycleOwner.current,
    onCollect: suspend (T) -> Unit,
) {
    val currentOnCollect by rememberUpdatedState(onCollect)
    LaunchedEffect(flow, lifecycleOwner, *keys) {
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            // Not collectLatest: the next one-off effect would cancel one that is still being handled.
            flow.collect { currentOnCollect(it) }
        }
    }
}
