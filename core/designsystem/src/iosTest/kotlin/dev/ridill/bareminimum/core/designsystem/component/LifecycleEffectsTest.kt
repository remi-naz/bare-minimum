package dev.ridill.bareminimum.core.designsystem.component

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

internal class LifecycleEffectsTest {

    private val owner = FakeLifecycleOwner(Lifecycle.State.CREATED)
    private val calls = mutableListOf<String>()

    @Test
    fun startEffectRunsOnEveryStart() = runTest {
        EffectComposition(this) {
            OnLifecycleStartEffect(lifecycleOwner = owner) { calls += "start" }
        }
        assertEquals(emptyList(), calls)

        owner.moveTo(Lifecycle.State.RESUMED)
        owner.moveTo(Lifecycle.State.CREATED)
        owner.moveTo(Lifecycle.State.STARTED)

        assertEquals(listOf("start", "start"), calls)
    }

    @Test
    fun resumeEffectWaitsForResume() = runTest {
        EffectComposition(this) {
            OnLifecycleResumeEffect(lifecycleOwner = owner) { calls += "resume" }
        }

        owner.moveTo(Lifecycle.State.STARTED)
        assertEquals(emptyList(), calls)

        owner.moveTo(Lifecycle.State.RESUMED)
        assertEquals(listOf("resume"), calls)
    }

    @Test
    fun recompositionRunsTheNewestLambdaWithoutRestarting() = runTest {
        var label by mutableStateOf("old")
        val composition = EffectComposition(this) {
            val current = label
            OnLifecycleStartEffect("same key", lifecycleOwner = owner) { calls += current }
        }
        owner.moveTo(Lifecycle.State.STARTED)

        label = "new"
        composition.recompose()
        assertEquals(listOf("old"), calls)

        owner.moveTo(Lifecycle.State.CREATED)
        owner.moveTo(Lifecycle.State.STARTED)
        assertEquals(listOf("old", "new"), calls)
    }

    @Test
    fun changedKeyRunsTheEffectAgainWhileStarted() = runTest {
        var id by mutableStateOf(1)
        val composition = EffectComposition(this) {
            val current = id
            OnLifecycleStartEffect("fixed", current, lifecycleOwner = owner) { calls += "id $current" }
        }
        owner.moveTo(Lifecycle.State.STARTED)

        id = 2
        composition.recompose()

        assertEquals(listOf("id 1", "id 2"), calls)
    }

    @Test
    fun changedEventIsFollowed() = runTest {
        var event by mutableStateOf(Lifecycle.Event.ON_PAUSE)
        val composition = EffectComposition(this) {
            val current = event
            OnLifecycleEventEffect(current, lifecycleOwner = owner) { calls += current.name }
        }
        owner.moveTo(Lifecycle.State.RESUMED)

        event = Lifecycle.Event.ON_STOP
        composition.recompose()
        owner.moveTo(Lifecycle.State.CREATED)

        assertEquals(listOf("ON_STOP"), calls)
    }

    @Test
    fun nothingRunsAfterLeavingTheComposition() = runTest {
        val composition = EffectComposition(this) {
            OnLifecycleStartEffect(lifecycleOwner = owner) { calls += "start" }
        }

        composition.dispose()
        owner.moveTo(Lifecycle.State.STARTED)

        assertEquals(emptyList(), calls)
    }
}
