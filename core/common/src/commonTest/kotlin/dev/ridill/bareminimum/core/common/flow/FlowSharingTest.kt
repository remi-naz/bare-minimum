package dev.ridill.bareminimum.core.common.flow

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalCoroutinesApi::class)
internal class FlowSharingTest {

    @Test
    fun toStateFlowStartsFromTheInitialValueThenFollowsTheUpstream() = runTest {
        val source = MutableStateFlow(1)
        val state = source.map { it * 10 }.toStateFlow(backgroundScope, initialValue = 0)

        assertEquals(0, state.value)
        backgroundScope.launch { state.collect {} }
        runCurrent()
        assertEquals(10, state.value)

        source.value = 2
        runCurrent()
        assertEquals(20, state.value)
    }

    @Test
    fun toStateFlowKeepsTheUpstreamForTheStopTimeoutAfterTheLastSubscriber() = runTest {
        var collections = 0
        val source = MutableStateFlow(1)
        val state = source.map { collections++; it }.toStateFlow(backgroundScope, initialValue = 0)

        val subscriber = backgroundScope.launch { state.collect {} }
        runCurrent()
        subscriber.cancel()
        advanceTimeBy(DefaultStopTimeoutMillis - 1)
        backgroundScope.launch { state.collect {} }
        runCurrent()

        assertEquals(1, collections)
    }

    @Test
    fun toSharedFlowReplaysTheLatestValue() = runTest {
        val source = MutableStateFlow("a")
        val shared = source.toSharedFlow(backgroundScope)

        backgroundScope.launch { shared.collect {} }
        runCurrent()
        source.value = "b"
        runCurrent()

        assertEquals("b", shared.first())
    }
}
