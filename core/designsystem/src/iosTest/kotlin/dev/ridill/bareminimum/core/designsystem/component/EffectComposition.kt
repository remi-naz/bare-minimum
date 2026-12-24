package dev.ridill.bareminimum.core.designsystem.component

import androidx.compose.runtime.AbstractApplier
import androidx.compose.runtime.BroadcastFrameClock
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Composition
import androidx.compose.runtime.Recomposer
import androidx.compose.runtime.snapshots.Snapshot
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent

internal class FakeLifecycleOwner(initial: Lifecycle.State) : LifecycleOwner {
    private val registry = LifecycleRegistry.createUnsafe(this).apply { currentState = initial }

    override val lifecycle: Lifecycle get() = registry

    fun moveTo(state: Lifecycle.State) {
        registry.currentState = state
    }
}

/**
 * Runs effects without a UI, because the project has no UI test library. In `iosTest`, because the
 * Compose runtime calls Android classes that are not mocked in Android host tests.
 */
@OptIn(ExperimentalCoroutinesApi::class)
internal class EffectComposition(
    private val scope: TestScope,
    content: @Composable () -> Unit,
) {
    private val clock = BroadcastFrameClock()
    private val recomposer = Recomposer(scope.backgroundScope.coroutineContext + clock)
    private val composition = Composition(NoNodesApplier, recomposer)

    init {
        scope.backgroundScope.launch(clock) { recomposer.runRecomposeAndApplyChanges() }
        composition.setContent(content)
        scope.runCurrent()
    }

    /** Recomposes whatever read a state that changed since the last call. */
    fun recompose() {
        Snapshot.sendApplyNotifications()
        scope.runCurrent()
        clock.sendFrame(0L)
        scope.runCurrent()
    }

    fun dispose() {
        composition.dispose()
        scope.runCurrent()
    }

    private object NoNodesApplier : AbstractApplier<Unit>(Unit) {
        override fun insertTopDown(index: Int, instance: Unit) = Unit
        override fun insertBottomUp(index: Int, instance: Unit) = Unit
        override fun remove(index: Int, count: Int) = Unit
        override fun move(from: Int, to: Int, count: Int) = Unit
        override fun onClear() = Unit
    }
}
