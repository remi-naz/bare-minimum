package dev.ridill.bareminimum.core.domain.calc

import dev.ridill.bareminimum.core.model.DayTiming
import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes

internal class ValidationTest {

    private val now = at("2026-12-08", "20:00")

    @Test
    fun validEntryHasNoProblems() {
        val problems = validateEntry(at("2026-12-08", "09:00"), at("2026-12-08", "17:00"), "Sprint planning", now)

        assertEquals(emptyList(), problems)
        assertTrue(canSave(problems))
    }

    @Test
    fun endMustBeAfterStart() {
        assertEquals(
            listOf(EntryProblem.EndBeforeStart),
            validateEntry(at("2026-12-08", "12:00"), at("2026-12-08", "11:00"), "", now),
        )
        assertEquals(
            listOf(EntryProblem.EndBeforeStart),
            validateEntry(at("2026-12-08", "12:00"), at("2026-12-08", "12:00"), "", now),
        )
    }

    @Test
    fun entryCannotBeLongerThan24Hours() {
        val start = at("2026-12-06", "09:00")

        assertEquals(emptyList(), validateEntry(start, at("2026-12-07", "09:00"), "", now))
        assertEquals(listOf(EntryProblem.TooLong), validateEntry(start, at("2026-12-07", "09:01"), "", now))
    }

    @Test
    fun runningEntryIsTooLongAfter24HoursToNow() {
        assertEquals(listOf(EntryProblem.TooLong), validateEntry(at("2026-12-07", "19:00"), null, "", now))
    }

    @Test
    fun runningEntryCannotStartInTheFuture() {
        assertEquals(listOf(EntryProblem.StartsInFuture), validateEntry(at("2026-12-08", "21:00"), null, "", now))
        assertEquals(emptyList(), validateEntry(at("2026-12-08", "19:00"), null, "", now))
    }

    @Test
    fun noteHasAMaximumLength() {
        val start = at("2026-12-08", "09:00")
        val end = at("2026-12-08", "10:00")

        assertEquals(emptyList(), validateEntry(start, end, "a".repeat(140), now))
        assertEquals(listOf(EntryProblem.NoteTooLong), validateEntry(start, end, "a".repeat(141), now))
    }

    @Test
    fun overlapsAreWarningsThatStillAllowSaving() {
        val others = listOf(
            entry(1, at("2026-12-08", "08:00"), at("2026-12-08", "09:30")),
            entry(2, at("2026-12-08", "12:00"), at("2026-12-08", "13:00")),
            // Touching only.
            entry(3, at("2026-12-08", "17:00"), at("2026-12-08", "18:00")),
            // Running, so it extends to now.
            entry(4, at("2026-12-08", "16:30"), end = null),
        )

        val problems = validateEntry(at("2026-12-08", "09:00"), at("2026-12-08", "17:00"), "", now, others)

        assertEquals(
            listOf(EntryProblem.Overlaps(1), EntryProblem.Overlaps(2), EntryProblem.Overlaps(4)),
            problems,
        )
        assertTrue(canSave(problems))
    }

    @Test
    fun entryDoesNotOverlapItself() {
        val existing = entry(7, at("2026-12-08", "09:00"), at("2026-12-08", "17:00"))

        val problems = validateEntry(
            at("2026-12-08", "09:00"),
            at("2026-12-08", "16:00"),
            "",
            now,
            others = listOf(existing),
            entryId = 7,
        )

        assertEquals(emptyList(), problems)
    }

    @Test
    fun blockingProblemsPreventSaving() {
        assertFalse(canSave(listOf(EntryProblem.Overlaps(1), EntryProblem.NoteTooLong)))
    }

    @Test
    fun workDayChecks() {
        val day = DayTiming.DEFAULT_9_TO_5
        val oneHour = day.copy(end = LocalTime(10, 0), breakDuration = 60.minutes)

        assertEquals(emptyList(), validateWorkDay(day, isWorking = true))
        assertEquals(emptyList(), validateWorkDay(day.copy(breakDuration = null), isWorking = true))
        assertEquals(
            listOf(WorkDayProblem.EndNotAfterStart),
            validateWorkDay(day.copy(start = day.end, end = day.start), isWorking = true),
        )
        assertEquals(
            listOf(WorkDayProblem.NegativeBreak),
            validateWorkDay(day.copy(breakDuration = (-5).minutes), isWorking = true),
        )
        assertEquals(listOf(WorkDayProblem.BreakTooLong), validateWorkDay(oneHour, isWorking = true))
        // A day off keeps its times, but its break does not matter.
        assertEquals(emptyList(), validateWorkDay(oneHour, isWorking = false))
    }
}
