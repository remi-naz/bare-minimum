package dev.ridill.bareminimum.feature.settings.impl.schedule

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals

/** The timeline range in [ScheduleViewModel] and [TimelineRange]. */
@OptIn(ExperimentalCoroutinesApi::class)
internal class ScheduleViewModelTimelineTest : ScheduleViewModelTestBase() {

    private val monday = DayOfWeek.MONDAY

    private fun TestScope.rangeAfter(setUp: TestScope.(ScheduleViewModel) -> Unit = {}): TimelineRange {
        val viewModel = viewModel()
        setUp(viewModel)
        return viewModel.state.value.dayTimingRange
    }

    /** T-SCHED-044 · UI-SCHED-010 */
    @Test
    fun tSched044TheTimelineCoversSixToTwentyTwoAndWidensToFitEveryWorkingDay() = runTest {
        val default = rangeAfter()
        assertEquals(TimelineRange(6, 22), default)
        assertEquals(listOf(6, 10, 14, 18, 22), default.labels)

        val earlyStart = rangeAfter { edit(it, monday, setStart("05:00")) }
        assertEquals(TimelineRange(4, 24), earlyStart)
        assertEquals(listOf(4, 9, 14, 19, 24), earlyStart.labels)

        // 07:00 to 22:30 rounds up to 23, widens to 06-26, and moves to end at 24.
        val lateEnd = rangeAfter { edit(it, monday, setStart("07:00"), setEnd("22:30")) }
        assertEquals(TimelineRange(4, 24), lateEnd)

        val dayOff = rangeAfter {
            toggle(it, DayOfWeek.SATURDAY, on = true)
            edit(it, DayOfWeek.SATURDAY, setStart("03:00"), setEnd("23:00"))
            toggle(it, DayOfWeek.SATURDAY, on = false)
        }
        assertEquals(TimelineRange(6, 22), dayOff)

        val failingDay = rangeAfter { edit(it, monday, setStart("03:00"), setEnd("02:00")) }
        assertEquals(TimelineRange(6, 22), failingDay)
    }

    // Existing test, kept: not in the plan ("labels and fractionOf keep their own small cases").
    @Test
    fun timelineFractions() {
        val range = TimelineRange(6, 22)

        assertEquals(0f, range.fractionOf(LocalTime(6, 0)))
        assertEquals(0.1875f, range.fractionOf(LocalTime(9, 0)))
        assertEquals(1f, range.fractionOf(LocalTime(23, 0)))
        assertEquals(0f, range.fractionOf(LocalTime(1, 0)))
    }
}
