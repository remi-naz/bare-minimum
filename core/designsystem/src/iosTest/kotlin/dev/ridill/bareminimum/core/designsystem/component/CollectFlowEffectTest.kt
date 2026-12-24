package dev.ridill.bareminimum.core.designsystem.component

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalCoroutinesApi::class)
internal class CollectFlowEffectTest {

    private val owner = FakeLifecycleOwner(Lifecycle.State.STARTED)
    private val channel = Channel<String>(Channel.BUFFERED)
    private val effects = channel.receiveAsFlow()
    private val collected = mutableListOf<String>()

    @BeforeTest
    fun setUp() {
        // repeatOnLifecycle switches to the main dispatcher.
        Dispatchers.setMain(StandardTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun valuesSentWhileStoppedArriveOnTheNextStart() = runTest {
        EffectComposition(this) {
            CollectFlowEffect(effects, lifecycleOwner = owner) { collected += it }
        }
        owner.moveTo(Lifecycle.State.CREATED)
        runCurrent()

        channel.trySend("close")
        runCurrent()
        assertEquals(emptyList(), collected)

        owner.moveTo(Lifecycle.State.STARTED)
        runCurrent()
        assertEquals(listOf("close"), collected)
    }

    @Test
    fun valuesAreHandledInOrder() = runTest {
        EffectComposition(this) {
            CollectFlowEffect(effects, lifecycleOwner = owner) { collected += it }
        }

        channel.trySend("first")
        channel.trySend("second")
        runCurrent()

        assertEquals(listOf("first", "second"), collected)
    }

    @Test
    fun recompositionUsesTheNewestLambdaWithoutCollectingAgain() = runTest {
        var label by mutableStateOf("old")
        var collections = 0
        val counted = flow {
            collections++
            effects.collect { emit(it) }
        }
        val composition = EffectComposition(this) {
            val current = label
            CollectFlowEffect(counted, lifecycleOwner = owner) { collected += "$current $it" }
        }

        label = "new"
        composition.recompose()
        channel.trySend("value")
        runCurrent()

        assertEquals(listOf("new value"), collected)
        assertEquals(1, collections)
    }

    @Test
    fun changedFlowIsCollectedInsteadOfTheOldOne() = runTest {
        val otherChannel = Channel<String>(Channel.BUFFERED)
        var current by mutableStateOf(effects)
        val composition = EffectComposition(this) {
            CollectFlowEffect(current, lifecycleOwner = owner) { collected += it }
        }

        current = otherChannel.receiveAsFlow()
        composition.recompose()
        channel.trySend("old flow")
        otherChannel.trySend("new flow")
        runCurrent()

        assertEquals(listOf("new flow"), collected)
    }

    @Test
    fun nothingIsCollectedAfterLeavingTheComposition() = runTest {
        val composition = EffectComposition(this) {
            CollectFlowEffect(effects, lifecycleOwner = owner) { collected += it }
        }

        composition.dispose()
        channel.trySend("late")
        runCurrent()

        assertEquals(emptyList(), collected)
    }
}
