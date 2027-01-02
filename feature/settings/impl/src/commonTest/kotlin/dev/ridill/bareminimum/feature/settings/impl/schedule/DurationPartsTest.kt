package dev.ridill.bareminimum.feature.settings.impl.schedule

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

internal class DurationPartsTest {

    /** T-SCHED-063 · UI-SCHED-005 */
    @Test
    fun tSched063TheWeekTotalIsSplitIntoHoursAndMinutesLikeTheTextShowsIt() {
        assertEquals(
            listOf(DurationPart(37, DurationUnit.Hours), DurationPart(30, DurationUnit.Minutes)),
            durationParts(37.hours + 30.minutes),
        )
        assertEquals(listOf(DurationPart(8, DurationUnit.Hours)), durationParts(8.hours))
        assertEquals(listOf(DurationPart(35, DurationUnit.Minutes)), durationParts(35.minutes))
        // Rounded down, as formatDuration does.
        assertEquals(listOf(DurationPart(0, DurationUnit.Minutes)), durationParts(30.seconds))
    }

    @Test
    fun tSched063ATotalThatIsNotPositiveIsZeroHours() {
        assertEquals(listOf(DurationPart(0, DurationUnit.Hours)), durationParts(Duration.ZERO))
        assertEquals(listOf(DurationPart(0, DurationUnit.Hours)), durationParts((-5).minutes))
    }
}
