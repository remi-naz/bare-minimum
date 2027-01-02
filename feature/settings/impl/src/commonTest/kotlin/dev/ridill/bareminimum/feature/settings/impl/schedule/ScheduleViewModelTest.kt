package dev.ridill.bareminimum.feature.settings.impl.schedule

import dev.ridill.bareminimum.core.domain.calc.WorkDayProblem
import dev.ridill.bareminimum.core.domain.calc.expectedDuration
import dev.ridill.bareminimum.core.model.DayTiming
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes

/** Working days, day order, day hours and "Copy to…" in [ScheduleViewModel]. */
@OptIn(ExperimentalCoroutinesApi::class)
internal class ScheduleViewModelTest : ScheduleViewModelTestBase() {

    private val monday = DayOfWeek.MONDAY
    private val tuesday = DayOfWeek.TUESDAY
    private val wednesday = DayOfWeek.WEDNESDAY
    private val friday = DayOfWeek.FRIDAY
    private val saturday = DayOfWeek.SATURDAY
    private val sunday = DayOfWeek.SUNDAY

    // Working days

    /** T-SCHED-006 · REQ-SCHED-004 */
    @Test
    fun tSched006AWeekdayToggleSwitchesWorkingAndDayOffWithoutOpeningTheSheet() = runTest {
        val viewModel = viewModel()

        toggle(viewModel, saturday, on = true)
        toggle(viewModel, monday, on = false)

        val state = viewModel.state.value
        assertEquals(DayOfWeek.entries.subList(1, 6).toSet(), state.workingDays)
        assertNull(state.editingDayTimingEntry)
    }

    /** T-SCHED-007 · REQ-SCHED-005 */
    @Test
    fun tSched007ADayTurnedOffAndOnAgainKeepsItsDayHours() = runTest {
        val viewModel = viewModel()
        edit(viewModel, friday, setEnd("13:00"))

        toggle(viewModel, friday, on = false)
        toggle(viewModel, friday, on = true)

        val timing = viewModel.state.value.dayTiming.getValue(friday)
        assertEquals(DayTiming(LocalTime(9, 0), LocalTime(13, 0), breakDuration = 30.minutes), timing)
        assertEquals(3.hours + 30.minutes, timing.expectedDuration)
    }

    /** T-SCHED-008 · REQ-SCHED-006, REQ-SCHED-001 */
    @Test
    fun tSched008ADayWithNoDayHoursGetsTheHoursSharedByTheMostWorkingDays() = runTest {
        val eightToTwelve = DayTiming(LocalTime(8, 0), LocalTime(12, 0), breakDuration = null)
        val viewModel = viewModel()
        listOf(monday, tuesday, wednesday).forEach {
            edit(viewModel, it, setStart("08:00"), setEnd("12:00"), setBreak(0))
        }

        toggle(viewModel, saturday, on = true)

        assertEquals(eightToTwelve, viewModel.state.value.dayTiming[saturday])
    }

    /** T-SCHED-008 · REQ-SCHED-006 (tie case: the first of the tied days in week order) */
    @Test
    fun tSched008TieBetweenSharedHoursUsesTheFirstDayInWeekOrder() = runTest {
        val eightToTwelve = DayTiming(LocalTime(8, 0), LocalTime(12, 0), breakDuration = null)
        fun TestScope.tiedDraft(): ScheduleViewModel {
            val viewModel = viewModel()
            listOf(monday, tuesday).forEach {
                edit(viewModel, it, setStart("08:00"), setEnd("12:00"), setBreak(0))
            }
            toggle(viewModel, wednesday, on = false)
            return viewModel
        }

        val weekStartMonday = tiedDraft()
        toggle(weekStartMonday, saturday, on = true)
        assertEquals(eightToTwelve, weekStartMonday.state.value.dayTiming[saturday])

        settings.setWeekStart(DayOfWeek.THURSDAY)
        val weekStartThursday = tiedDraft()
        toggle(weekStartThursday, saturday, on = true)
        assertEquals(DefaultHours, weekStartThursday.state.value.dayTiming[saturday])
    }

    /** T-SCHED-009 · REQ-SCHED-006 */
    @Test
    fun tSched009WithNoWorkingDayADayWithNoDayHoursGetsNineToFive() = runTest {
        schedules.schedules.update { emptyList() }
        val viewModel = viewModel()
        Weekdays.forEach { toggle(viewModel, it, on = false) }

        toggle(viewModel, saturday, on = true)

        assertEquals(DefaultHours, viewModel.state.value.dayTiming[saturday])
    }

    // Day order

    /** T-SCHED-010 · REQ-SCHED-034 */
    @Test
    fun tSched010WeekdayListsStartFromTheWeekStart() = runTest {
        val cases = mapOf(
            DayOfWeek.MONDAY to listOf("MONDAY", "TUESDAY", "WEDNESDAY", "THURSDAY", "FRIDAY", "SATURDAY", "SUNDAY"),
            DayOfWeek.SUNDAY to listOf("SUNDAY", "MONDAY", "TUESDAY", "WEDNESDAY", "THURSDAY", "FRIDAY", "SATURDAY"),
            DayOfWeek.SATURDAY to listOf("SATURDAY", "SUNDAY", "MONDAY", "TUESDAY", "WEDNESDAY", "THURSDAY", "FRIDAY"),
        )
        cases.forEach { [weekStart, names] ->
            val expected = names.map(DayOfWeek::valueOf)
            settings.setWeekStart(weekStart)
            val viewModel = viewModel()

            send(viewModel, ScheduleIntent.OnDayTimingClick(wednesday), ScheduleIntent.OnCopyToClick)

            val state = viewModel.state.value
            assertEquals(expected, state.weekDays, "week start $weekStart")
            assertEquals(expected - wednesday, state.copyTargetDays, "copy targets, week start $weekStart")
        }
    }

    /** T-SCHED-011 · REQ-SCHED-038 */
    @Test
    fun tSched011AWeekStartChangeWhileOpenReordersAndMovesTheDateKeepingTheDraft() = runTest {
        val viewModel = viewModel()
        toggle(viewModel, saturday, on = true)

        settings.setWeekStart(sunday)
        runCurrent()

        val state = viewModel.state.value
        assertEquals(sunday, state.weekDays.firstOrNull())
        assertEquals(LocalDate(2026, 12, 6), state.effectiveFrom)
        assertTrue(saturday in state.workingDays)
    }

    // Day hours

    /** T-SCHED-012 · REQ-SCHED-007, STATE-SCHED-011, UI-SCHED-011 */
    @Test
    fun tSched012TappingAWorkingRowOpensItsDaySheet() = runTest {
        val viewModel = viewModel()

        send(viewModel, ScheduleIntent.OnDayTimingClick(wednesday))

        val sheet = viewModel.state.value.editingDayTimingEntry
        assertEquals(wednesday, sheet?.key)
        assertEquals(DefaultHours, sheet?.value)
    }

    /** T-SCHED-013 · UI-SCHED-009 */
    @Test
    fun tSched013TappingADayOffOpensNothing() = runTest {
        val viewModel = viewModel()

        send(viewModel, ScheduleIntent.OnDayTimingClick(sunday))

        assertNull(viewModel.state.value.editingDayTimingEntry)
    }

    /** T-SCHED-014 · REQ-SCHED-008 */
    @Test
    fun tSched014SettingStartOrEndChangesTheDraft() = runTest {
        val viewModel = viewModel()

        send(viewModel, ScheduleIntent.OnDayTimingClick(tuesday), setStart("08:00"), setEnd("16:30"))

        val expected = DayTiming(LocalTime(8, 0), LocalTime(16, 30), breakDuration = 30.minutes)
        val state = viewModel.state.value
        assertEquals(expected, state.editingDayTimingEntry?.value)
        assertEquals(expected, state.dayTiming[tuesday])
        assertEquals(8.hours, expected.expectedDuration)
        assertEquals(38.hours, state.weekTotal)
    }

    /** T-SCHED-015 · REQ-SCHED-009, REQ-SCHED-010 */
    @Test
    fun tSched015SettingTheBreakChangesTheDraftAndZeroIsStoredAsNoBreak() = runTest {
        val thursday = DayOfWeek.THURSDAY
        val viewModel = viewModel()
        send(viewModel, ScheduleIntent.OnDayTimingClick(thursday))

        send(viewModel, setBreak(45))
        assertEquals(7.hours + 15.minutes, viewModel.state.value.dayTiming.getValue(thursday).expectedDuration)

        send(viewModel, setBreak(0))
        val draft = viewModel.state.value.dayTiming.getValue(thursday)
        assertNull(draft.breakDuration)
        assertEquals(8.hours, draft.expectedDuration)

        send(viewModel, ScheduleIntent.OnSaveClick)
        assertEquals(0, schedules.schedules.value.last().days.getValue(thursday).breakMinutes)
    }

    /** T-SCHED-016 · STATE-SCHED-012 */
    @Test
    fun tSched016DismissingTheDaySheetClosesIt() = runTest {
        val viewModel = viewModel()
        send(viewModel, ScheduleIntent.OnDayTimingClick(monday))

        send(viewModel, ScheduleIntent.OnDayTimingEditDismiss)

        assertNull(viewModel.state.value.editingDayTimingEntry)
        assertFalse(viewModel.state.value.hasChanges)
    }

    // Copy to

    /** T-SCHED-017 · REQ-SCHED-011 */
    @Test
    fun tSched017CopyToOpensTheCopyDialogForTheSheetsDay() = runTest {
        val viewModel = viewModel()
        send(viewModel, ScheduleIntent.OnDayTimingClick(wednesday))

        send(viewModel, ScheduleIntent.OnCopyToClick)

        val state = viewModel.state.value
        assertTrue(state.isCopyDialogVisible)
        assertEquals(wednesday, state.editingDayTimingEntry?.key)
    }

    /** T-SCHED-018 · REQ-SCHED-012, UI-SCHED-017 */
    @Test
    fun tSched018TheCopyDialogOffersTheOtherSixDaysInWeekOrder() = runTest {
        settings.setWeekStart(sunday)
        val viewModel = viewModel()

        send(viewModel, ScheduleIntent.OnDayTimingClick(monday), ScheduleIntent.OnCopyToClick)

        assertEquals(
            listOf(sunday, tuesday, wednesday, DayOfWeek.THURSDAY, friday, saturday),
            viewModel.state.value.copyTargetDays,
        )
    }

    /** T-SCHED-019 · REQ-SCHED-013 */
    @Test
    fun tSched019CopyGivesThePickedDaysTheSourceHoursAndMakesThemWorkingDays() = runTest {
        val viewModel = viewModel()
        send(viewModel, ScheduleIntent.OnDayTimingClick(monday), setStart("08:00"), setEnd("16:30"), setBreak(45))
        send(viewModel, ScheduleIntent.OnCopyToClick)

        send(
            viewModel,
            ScheduleIntent.OnCopyDayToggle(tuesday, checked = true),
            ScheduleIntent.OnCopyDayToggle(saturday, checked = true),
            ScheduleIntent.OnCopyConfirm,
        )

        val copied = DayTiming(LocalTime(8, 0), LocalTime(16, 30), breakDuration = 45.minutes)
        val state = viewModel.state.value
        assertEquals(DayOfWeek.entries.toSet() - sunday, state.workingDays)
        assertEquals(copied, state.dayTiming[tuesday])
        assertEquals(copied, state.dayTiming[saturday])
        listOf(wednesday, DayOfWeek.THURSDAY, friday).forEach { assertEquals(DefaultHours, state.dayTiming[it], "$it") }
    }

    /** T-SCHED-020 · REQ-SCHED-014 */
    @Test
    fun tSched020AfterCopyTheDialogAndTheSheetClose() = runTest {
        val viewModel = viewModel()
        send(viewModel, ScheduleIntent.OnDayTimingClick(monday), ScheduleIntent.OnCopyToClick)

        send(viewModel, ScheduleIntent.OnCopyDayToggle(friday, checked = true), ScheduleIntent.OnCopyConfirm)

        val state = viewModel.state.value
        assertFalse(state.isCopyDialogVisible)
        assertNull(state.editingDayTimingEntry)
    }

    /** T-SCHED-021 · REQ-SCHED-015 */
    @Test
    fun tSched021CancelClosesTheCopyDialogAndChangesNothing() = runTest {
        val viewModel = viewModel()
        send(viewModel, ScheduleIntent.OnDayTimingClick(monday), setBreak(60), ScheduleIntent.OnCopyToClick)

        send(viewModel, ScheduleIntent.OnCopyDialogDismiss)

        val state = viewModel.state.value
        assertFalse(state.isCopyDialogVisible)
        assertEquals(monday, state.editingDayTimingEntry?.key)
        assertEquals(30.minutes, state.dayTiming.getValue(tuesday).breakDuration)
    }

    // Added in v0.2

    /** T-SCHED-055 · REQ-SCHED-042 */
    @Test
    fun tSched055AnInvalidDayCannotBeCopied() = runTest {
        val viewModel = viewModel()
        send(viewModel, ScheduleIntent.OnDayTimingClick(wednesday), setEnd("08:00"))
        assertFalse(viewModel.state.value.isCopyAllowed)

        send(viewModel, ScheduleIntent.OnCopyToClick)
        assertFalse(viewModel.state.value.isCopyDialogVisible)

        send(viewModel, setEnd("17:00"))
        assertTrue(viewModel.state.value.isCopyAllowed)

        // A break as long as the 8h shift fails VAL-SCHED-005 the same way.
        send(viewModel, setBreak(480))
        assertFalse(viewModel.state.value.isCopyAllowed)
        send(viewModel, ScheduleIntent.OnCopyToClick)
        assertFalse(viewModel.state.value.isCopyDialogVisible)
    }

    @Test
    fun workingDaysAreListedInWeekOrder() = runTest {
        settings.setWeekStart(sunday)
        val viewModel = viewModel()

        toggle(viewModel, saturday, on = true)
        toggle(viewModel, sunday, on = true)
        toggle(viewModel, wednesday, on = false)

        assertEquals(
            listOf(sunday, monday, tuesday, DayOfWeek.THURSDAY, friday, saturday),
            viewModel.state.value.workingDaysInWeekOrder,
        )
    }

    @Test
    fun theOpenSheetShowsOnlyItsOwnDaysProblem() = runTest {
        val viewModel = viewModel()
        edit(viewModel, monday, setEnd("08:00"))

        send(viewModel, ScheduleIntent.OnDayTimingClick(tuesday))
        assertNull(viewModel.state.value.editingDayProblem)

        send(viewModel, ScheduleIntent.OnDayTimingClick(monday))
        assertEquals(WorkDayProblem.EndNotAfterStart, viewModel.state.value.editingDayProblem)
    }

    @Test
    fun theCopyDialogIsNeverShownWithoutTheDaySheet() = runTest {
        val viewModel = viewModel()
        send(viewModel, ScheduleIntent.OnDayTimingClick(monday), ScheduleIntent.OnCopyToClick)

        send(viewModel, ScheduleIntent.OnDayTimingEditDismiss)

        assertFalse(viewModel.state.value.isCopyDialogVisible)
    }

    @Test
    fun theWorkingDaysFormOneConnectedGroupOfToggles() = runTest {
        settings.setWeekStart(sunday)
        val viewModel = viewModel()

        toggle(viewModel, saturday, on = true)
        toggle(viewModel, sunday, on = true)
        toggle(viewModel, wednesday, on = false)

        // Week order from Sunday; Wednesday is off.
        assertEquals(
            mapOf(
                sunday to DayTogglePosition.Leading,
                monday to DayTogglePosition.Middle,
                tuesday to DayTogglePosition.Middle,
                wednesday to DayTogglePosition.Unchecked,
                DayOfWeek.THURSDAY to DayTogglePosition.Middle,
                friday to DayTogglePosition.Middle,
                saturday to DayTogglePosition.Trailing,
            ),
            viewModel.state.value.dayTogglePosition,
        )
    }

    @Test
    fun aSingleWorkingDayLeadsItsGroup() = runTest {
        val viewModel = viewModel()
        DayOfWeek.entries.filter { it != monday }.forEach { toggle(viewModel, it, on = false) }

        assertEquals(DayTogglePosition.Leading, viewModel.state.value.dayTogglePosition[monday])
        assertEquals(DayTogglePosition.Unchecked, viewModel.state.value.dayTogglePosition[tuesday])
    }

    @Test
    fun eachTimelineRowShowsItsDaysStatus() = runTest {
        val viewModel = viewModel()
        edit(viewModel, monday, setEnd("08:00"))

        val status = viewModel.state.value.dayStatus
        assertEquals(DayStatus.Problem, status[monday])
        assertEquals(DayStatus.Working, status[tuesday])
        assertEquals(DayStatus.Off, status[saturday])
    }
}
