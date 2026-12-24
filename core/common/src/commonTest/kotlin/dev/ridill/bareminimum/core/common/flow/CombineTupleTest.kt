package dev.ridill.bareminimum.core.common.flow

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

internal class CombineTupleTest {

    @Test
    fun combineTupleOf2FlowsEmitsAPairInOrder() = runTest {
        val pair = combineTuple(flowOf(1), flowOf("b")).first()

        assertEquals(1 to "b", pair)
    }

    @Test
    fun combineTupleOf3FlowsEmitsATripleInOrder() = runTest {
        val triple = combineTuple(flowOf(1), flowOf("b"), flowOf(3L)).first()

        assertEquals(Triple(1, "b", 3L), triple)
    }

    @Test
    fun combineTupleOf4FlowsEmitsTheirValuesInOrder() = runTest {
        val tuple = combineTuple(flowOf(1), flowOf("b"), flowOf(3L), flowOf(4.0)).first()

        assertEquals(Tuple4(1, "b", 3L, 4.0), tuple)
    }

    @Test
    fun combineTupleOf5FlowsEmitsTheirValuesInOrder() = runTest {
        val tuple = combineTuple(flowOf(1), flowOf("b"), flowOf(3L), flowOf(4.0), flowOf('e')).first()

        assertEquals(Tuple5(1, "b", 3L, 4.0, 'e'), tuple)
    }

    @Test
    fun combineTupleOf6FlowsEmitsTheirValuesInOrder() = runTest {
        val tuple = combineTuple(flowOf(1), flowOf("b"), flowOf(3L), flowOf(4.0), flowOf('e'), flowOf(true)).first()

        assertEquals(Tuple6(1, "b", 3L, 4.0, 'e', true), tuple)
    }

    @Test
    fun combineTupleOf7FlowsEmitsTheirValuesInOrder() = runTest {
        val tuple = combineTuple(flowOf(1), flowOf("b"), flowOf(3L), flowOf(4.0), flowOf('e'), flowOf(true), flowOf(6f)).first()

        assertEquals(Tuple7(1, "b", 3L, 4.0, 'e', true, 6f), tuple)
    }

    @Test
    fun combineTupleOf8FlowsEmitsTheirValuesInOrder() = runTest {
        val tuple = combineTuple(flowOf(1), flowOf("b"), flowOf(3L), flowOf(4.0), flowOf('e'), flowOf(true), flowOf(6f), flowOf(7.toShort())).first()

        assertEquals(Tuple8(1, "b", 3L, 4.0, 'e', true, 6f, 7.toShort()), tuple)
    }

    @Test
    fun combineTupleEmitsAgainWhenOneFlowChangesAndKeepsTheOthers() = runTest {
        val changing = MutableStateFlow(1)
        val emitted = mutableListOf<Tuple6<Int, String, Long, Double, Char, Boolean>>()
        backgroundScope.launch {
            combineTuple(changing, flowOf("b"), flowOf(3L), flowOf(4.0), flowOf('e'), flowOf(true))
                .collect { emitted += it }
        }
        runCurrent()

        changing.update { 2 }
        runCurrent()

        assertEquals(listOf(1, 2), emitted.map { it.a })
        assertEquals("b", emitted.last().b)
    }
}
