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
 * Collects [flow] while the lifecycle is at least started. Collecting starts again after a stop,
 * and when [flow] changes; a new [onCollect] alone never restarts it. Pass a [flow] that is the same
 * instance on every recomposition. Values sent while stopped are only kept if the flow buffers them,
 * as a ViewModel's `effects` channel does. [onCollect] cannot suspend, because a stop would cancel it
 * halfway and lose the value.
 */
@Composable
internal fun <T> CollectFlowEffect(
    flow: Flow<T>,
    lifecycleOwner: LifecycleOwner = LocalLifecycleOwner.current,
    onCollect: (T) -> Unit,
) {
    val currentOnCollect by rememberUpdatedState(onCollect)
    LaunchedEffect(flow, lifecycleOwner) {
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            flow.collect { currentOnCollect(it) }
        }
    }
}
