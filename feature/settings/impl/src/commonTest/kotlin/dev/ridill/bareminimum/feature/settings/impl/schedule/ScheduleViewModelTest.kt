package dev.ridill.bareminimum.feature.settings.impl.schedule

import dev.ridill.bareminimum.core.domain.calc.ScheduleDefaults
import dev.ridill.bareminimum.core.domain.calc.WorkDayProblem
import dev.ridill.bareminimum.core.model.WorkSchedule
import dev.ridill.bareminimum.feature.settings.impl.FakeSettingsRepository
import dev.ridill.bareminimum.feature.settings.impl.FakeTimeProvider
import dev.ridill.bareminimum.feature.settings.impl.FakeWorkScheduleRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.times

@OptIn(ExperimentalCoroutinesApi::class)
internal class ScheduleViewModelTest {

    private val zone = TimeZone.of("Europe/Berlin")
    private val today = LocalDate(2026, 12, 10) // Thursday
    private val time = FakeTimeProvider(LocalDateTime(today, LocalTime(10, 0)).toInstant(zone), zone)
    private val schedules = FakeWorkScheduleRepository()
    private val settings = FakeSettingsRepository()

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun TestScope.viewModel(): ScheduleViewModel {
        val viewModel = ScheduleViewModel(schedules, settings, time)
        backgroundScope.launch { viewModel.uiState.collect {} }
        runCurrent()
        return viewModel
    }

    private fun ScheduleViewModel.day(day: DayOfWeek): ScheduleDayUi =
        uiState.value.days.first { it.dayOfWeek == day }

    @Test
    fun showsTheDefaultScheduleFromTheWeekStart() = runTest {
        val state = viewModel().uiState.value

        assertFalse(state.isLoading)
        assertEquals(DayOfWeek.entries, state.days.map { it.dayOfWeek })
        assertEquals(7.hours + 30.minutes, state.days.first().expected)
        assertFalse(state.days.last().isWorking)
        assertEquals(Duration.ZERO, state.days.last().expected)
        assertEquals(37.hours + 30.minutes, state.weekTotal)
        assertFalse(state.hasChanges)
        assertFalse(state.canSave)
    }

    @Test
    fun rowsFollowTheWeekStart() = runTest {
        settings.settings.value = settings.settings.value.copy(weekStart = DayOfWeek.SUNDAY)

        val days = viewModel().uiState.value.days.map { it.dayOfWeek }

        assertEquals(DayOfWeek.SUNDAY, days.first())
        assertEquals(DayOfWeek.SATURDAY, days.last())
    }

    @Test
    fun startsFromTheVersionInForceToday() = runTest {
        val shortFridays = ScheduleDefaults.days().let { days ->
            days + (DayOfWeek.FRIDAY to days.getValue(DayOfWeek.FRIDAY).copy(end = LocalTime(13, 0), breakMinutes = 0))
        }
        schedules.schedules.value = schedules.schedules.value +
            WorkSchedule(id = 2, effectiveFrom = LocalDate(2026, 11, 2), days = shortFridays) +
            // A version starting after today does not apply yet.
            WorkSchedule(id = 3, effectiveFrom = LocalDate(2027, 1, 4), days = ScheduleDefaults.days())

        val viewModel = viewModel()

        assertEquals(4.hours, viewModel.day(DayOfWeek.FRIDAY).expected)
        assertEquals(34.hours, viewModel.uiState.value.weekTotal)
    }

    @Test
    fun editsRecomputeHoursAndTotal() = runTest {
        val viewModel = viewModel()

        viewModel.onEvent(ScheduleEvent.SetEnd(DayOfWeek.FRIDAY, LocalTime(13, 0)))
        viewModel.onEvent(ScheduleEvent.SetBreak(DayOfWeek.FRIDAY, "0"))
        viewModel.onEvent(ScheduleEvent.SetWorking(DayOfWeek.SATURDAY, true))
        viewModel.onEvent(ScheduleEvent.SetStart(DayOfWeek.SATURDAY, LocalTime(10, 0)))

        assertEquals(4.hours, viewModel.day(DayOfWeek.FRIDAY).expected)
        assertEquals(6.hours + 30.minutes, viewModel.day(DayOfWeek.SATURDAY).expected)
        assertEquals(30.hours + 6.hours + 30.minutes + 4.hours, viewModel.uiState.value.weekTotal)
        assertTrue(viewModel.uiState.value.hasChanges)
        assertTrue(viewModel.uiState.value.canSave)
    }

    @Test
    fun breakFieldKeepsDigitsOnlyAndEmptyCountsAsZero() = runTest {
        val viewModel = viewModel()

        viewModel.onEvent(ScheduleEvent.SetBreak(DayOfWeek.MONDAY, "4a5-"))
        assertEquals("45", viewModel.day(DayOfWeek.MONDAY).breakText)

        viewModel.onEvent(ScheduleEvent.SetBreak(DayOfWeek.MONDAY, "12345"))
        assertEquals("123", viewModel.day(DayOfWeek.MONDAY).breakText)

        viewModel.onEvent(ScheduleEvent.SetBreak(DayOfWeek.MONDAY, ""))
        assertEquals("", viewModel.day(DayOfWeek.MONDAY).breakText)
        assertEquals(8.hours, viewModel.day(DayOfWeek.MONDAY).expected)
    }

    @Test
    fun undoingAnEditClearsChanges() = runTest {
        val viewModel = viewModel()

        viewModel.onEvent(ScheduleEvent.SetBreak(DayOfWeek.MONDAY, "45"))
        assertTrue(viewModel.uiState.value.hasChanges)
        viewModel.onEvent(ScheduleEvent.SetBreak(DayOfWeek.MONDAY, "030"))

        assertFalse(viewModel.uiState.value.hasChanges)
    }

    @Test
    fun invalidDaysShowProblemsAndBlockSaving() = runTest {
        val viewModel = viewModel()

        viewModel.onEvent(ScheduleEvent.SetStart(DayOfWeek.MONDAY, LocalTime(18, 0)))
        viewModel.onEvent(ScheduleEvent.SetBreak(DayOfWeek.TUESDAY, "480"))

        assertEquals(listOf(WorkDayProblem.EndNotAfterStart), viewModel.day(DayOfWeek.MONDAY).problems)
        assertEquals(listOf(WorkDayProblem.BreakTooLong), viewModel.day(DayOfWeek.TUESDAY).problems)
        assertTrue(viewModel.uiState.value.hasChanges)
        assertFalse(viewModel.uiState.value.canSave)

        viewModel.onEvent(ScheduleEvent.Save)
        runCurrent()
        assertEquals(1, schedules.schedules.value.size)
    }

    @Test
    fun aDayOffWithBrokenTimesStillShowsThem() = runTest {
        val viewModel = viewModel()

        viewModel.onEvent(ScheduleEvent.SetEnd(DayOfWeek.MONDAY, LocalTime(8, 0)))
        viewModel.onEvent(ScheduleEvent.SetWorking(DayOfWeek.MONDAY, false))

        val monday = viewModel.day(DayOfWeek.MONDAY)
        assertEquals(listOf(WorkDayProblem.EndNotAfterStart), monday.problems)
        assertTrue(monday.showTimes)
        assertFalse(viewModel.day(DayOfWeek.SUNDAY).showTimes)
    }

    @Test
    fun onlyTheFirstWorkingDayOffersCopy() = runTest {
        val viewModel = viewModel()
        assertEquals(DayOfWeek.MONDAY, viewModel.uiState.value.copySource)

        // Another day can't open the dialog.
        viewModel.onEvent(ScheduleEvent.OpenCopy(DayOfWeek.WEDNESDAY))
        assertNull(viewModel.uiState.value.copyDialog)

        // With Monday off, Tuesday is the first working day.
        viewModel.onEvent(ScheduleEvent.SetWorking(DayOfWeek.MONDAY, false))
        assertEquals(DayOfWeek.TUESDAY, viewModel.uiState.value.copySource)
    }

    @Test
    fun copySourceFollowsTheWeekStart() = runTest {
        settings.settings.value = settings.settings.value.copy(weekStart = DayOfWeek.SATURDAY)
        val viewModel = viewModel()
        // Saturday and Sunday are off, so the first working day is still Monday.
        assertEquals(DayOfWeek.MONDAY, viewModel.uiState.value.copySource)

        viewModel.onEvent(ScheduleEvent.SetWorking(DayOfWeek.SUNDAY, true))
        assertEquals(DayOfWeek.SUNDAY, viewModel.uiState.value.copySource)
    }

    @Test
    fun noCopyWhileTheFirstWorkingDayIsInvalid() = runTest {
        val viewModel = viewModel()
        viewModel.onEvent(ScheduleEvent.OpenCopy(DayOfWeek.MONDAY))
        assertNotNull(viewModel.uiState.value.copyDialog)

        viewModel.onEvent(ScheduleEvent.SetStart(DayOfWeek.MONDAY, LocalTime(18, 0)))

        assertNull(viewModel.uiState.value.copySource)
        assertNull(viewModel.uiState.value.copyDialog)
        viewModel.onEvent(ScheduleEvent.OpenCopy(DayOfWeek.MONDAY))
        assertNull(viewModel.uiState.value.copyDialog)
    }

    @Test
    fun noCopyWithoutWorkingDays() = runTest {
        val viewModel = viewModel()
        DayOfWeek.entries.forEach { viewModel.onEvent(ScheduleEvent.SetWorking(it, false)) }

        assertNull(viewModel.uiState.value.copySource)
    }

    @Test
    fun openingCopyTicksTheOtherWorkingDays() = runTest {
        val viewModel = viewModel()

        viewModel.onEvent(ScheduleEvent.OpenCopy(DayOfWeek.MONDAY))

        val dialog = assertNotNull(viewModel.uiState.value.copyDialog)
        assertEquals(DayOfWeek.MONDAY, dialog.source)
        assertEquals(DayOfWeek.entries - DayOfWeek.MONDAY, dialog.targets)
        assertEquals(setOf(DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY, DayOfWeek.FRIDAY), dialog.selected)
        assertTrue(dialog.canCopy)
    }

    @Test
    fun copyTargetsFollowTheWeekStart() = runTest {
        settings.settings.value = settings.settings.value.copy(weekStart = DayOfWeek.SUNDAY)
        val viewModel = viewModel()

        viewModel.onEvent(ScheduleEvent.OpenCopy(DayOfWeek.MONDAY))

        val targets = assertNotNull(viewModel.uiState.value.copyDialog).targets
        assertEquals(DayOfWeek.SUNDAY, targets.first())
        assertEquals(DayOfWeek.SATURDAY, targets.last())
    }

    @Test
    fun copiesTheSourceRowToTheTickedDaysOnly() = runTest {
        val viewModel = viewModel()
        viewModel.onEvent(ScheduleEvent.SetStart(DayOfWeek.MONDAY, LocalTime(8, 0)))
        viewModel.onEvent(ScheduleEvent.SetEnd(DayOfWeek.MONDAY, LocalTime(16, 30)))
        viewModel.onEvent(ScheduleEvent.SetBreak(DayOfWeek.MONDAY, "45"))

        viewModel.onEvent(ScheduleEvent.OpenCopy(DayOfWeek.MONDAY))
        viewModel.onEvent(ScheduleEvent.SetCopyTarget(DayOfWeek.FRIDAY, false))
        viewModel.onEvent(ScheduleEvent.SetCopyTarget(DayOfWeek.SATURDAY, true))
        viewModel.onEvent(ScheduleEvent.ConfirmCopy)

        assertNull(viewModel.uiState.value.copyDialog)
        listOf(DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY, DayOfWeek.SATURDAY).forEach { day ->
            val row = viewModel.day(day)
            assertTrue(row.isWorking, "$day")
            assertEquals(LocalTime(8, 0), row.start, "$day")
            assertEquals(LocalTime(16, 30), row.end, "$day")
            assertEquals("45", row.breakText, "$day")
        }
        assertEquals(LocalTime(17, 0), viewModel.day(DayOfWeek.FRIDAY).end)
        assertFalse(viewModel.day(DayOfWeek.SUNDAY).isWorking)
        assertEquals(5 * (7.hours + 45.minutes) + 7.hours + 30.minutes, viewModel.uiState.value.weekTotal)
        assertTrue(viewModel.uiState.value.hasChanges)
    }

    @Test
    fun presetsReplaceTheTickedDaysAndSkipTheSource() = runTest {
        val viewModel = viewModel()
        viewModel.onEvent(ScheduleEvent.OpenCopy(DayOfWeek.MONDAY))

        viewModel.onEvent(ScheduleEvent.SelectCopyPreset(CopyPreset.AllDays))
        assertEquals(
            (DayOfWeek.entries - DayOfWeek.MONDAY).toSet(),
            assertNotNull(viewModel.uiState.value.copyDialog).selected,
        )

        viewModel.onEvent(ScheduleEvent.SelectCopyPreset(CopyPreset.Weekdays))
        assertEquals(
            setOf(DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY, DayOfWeek.FRIDAY),
            assertNotNull(viewModel.uiState.value.copyDialog).selected,
        )

        // The source day can't be ticked.
        viewModel.onEvent(ScheduleEvent.SetCopyTarget(DayOfWeek.MONDAY, true))
        assertFalse(DayOfWeek.MONDAY in assertNotNull(viewModel.uiState.value.copyDialog).selected)
    }

    @Test
    fun dismissingCopyChangesNothing() = runTest {
        val viewModel = viewModel()
        viewModel.onEvent(ScheduleEvent.SetBreak(DayOfWeek.MONDAY, "60"))
        viewModel.onEvent(ScheduleEvent.OpenCopy(DayOfWeek.MONDAY))

        viewModel.onEvent(ScheduleEvent.DismissCopy)

        assertNull(viewModel.uiState.value.copyDialog)
        assertEquals("30", viewModel.day(DayOfWeek.TUESDAY).breakText)
    }

    @Test
    fun copyingWithNothingTickedChangesNothing() = runTest {
        val viewModel = viewModel()
        viewModel.onEvent(ScheduleEvent.OpenCopy(DayOfWeek.MONDAY))
        DayOfWeek.entries.forEach { viewModel.onEvent(ScheduleEvent.SetCopyTarget(it, false)) }
        assertFalse(assertNotNull(viewModel.uiState.value.copyDialog).canCopy)

        viewModel.onEvent(ScheduleEvent.ConfirmCopy)

        assertNull(viewModel.uiState.value.copyDialog)
        assertFalse(viewModel.uiState.value.hasChanges)
    }

    @Test
    fun saveAddsAVersionEffectiveFromTheWeekStartAndCloses() = runTest {
        val viewModel = viewModel()
        val close = async { viewModel.effects.first() }
        viewModel.onEvent(ScheduleEvent.SetEnd(DayOfWeek.FRIDAY, LocalTime(13, 0)))

        viewModel.onEvent(ScheduleEvent.Save)
        runCurrent()

        assertEquals(ScheduleEffect.Close, close.await())
        val versions = schedules.schedules.value
        assertEquals(2, versions.size)
        assertEquals(ScheduleDefaults.EffectiveFrom, versions.first().effectiveFrom)
        assertEquals(ScheduleDefaults.days(), versions.first().days)
        assertEquals(LocalDate(2026, 12, 7), versions.last().effectiveFrom) // Monday of this week
        assertEquals(LocalTime(13, 0), versions.last().days.getValue(DayOfWeek.FRIDAY).end)
        assertFalse(viewModel.uiState.value.hasChanges)
    }

    @Test
    fun saveFollowsTheWeekStartSetting() = runTest {
        settings.setWeekStart(DayOfWeek.SUNDAY)
        val viewModel = viewModel()
        viewModel.onEvent(ScheduleEvent.SetBreak(DayOfWeek.MONDAY, "60"))

        viewModel.onEvent(ScheduleEvent.Save)
        runCurrent()

        assertEquals(LocalDate(2026, 12, 6), schedules.schedules.value.last().effectiveFrom)
    }

    @Test
    fun aFailedSaveKeepsTheEditsAndReportsIt() = runTest {
        val viewModel = viewModel()
        val failed = async { viewModel.effects.first() }
        schedules.failNextSave = true
        viewModel.onEvent(ScheduleEvent.SetBreak(DayOfWeek.MONDAY, "60"))

        viewModel.onEvent(ScheduleEvent.Save)
        runCurrent()

        assertEquals(ScheduleEffect.SaveFailed, failed.await())
        assertTrue(viewModel.uiState.value.hasChanges)
        assertFalse(viewModel.uiState.value.isSaving)
    }

    @Test
    fun backWithoutChangesCloses() = runTest {
        val viewModel = viewModel()
        val close = async { viewModel.effects.first() }

        viewModel.onEvent(ScheduleEvent.Back)
        runCurrent()

        assertEquals(ScheduleEffect.Close, close.await())
        assertFalse(viewModel.uiState.value.showDiscardDialog)
    }

    @Test
    fun backWithChangesAsksFirst() = runTest {
        val viewModel = viewModel()
        viewModel.onEvent(ScheduleEvent.SetWorking(DayOfWeek.SUNDAY, true))

        viewModel.onEvent(ScheduleEvent.Back)
        assertTrue(viewModel.uiState.value.showDiscardDialog)

        viewModel.onEvent(ScheduleEvent.DismissDiscard)
        assertFalse(viewModel.uiState.value.showDiscardDialog)
        assertTrue(viewModel.uiState.value.hasChanges)

        val close = async { viewModel.effects.first() }
        viewModel.onEvent(ScheduleEvent.Back)
        viewModel.onEvent(ScheduleEvent.ConfirmDiscard)
        runCurrent()

        assertEquals(ScheduleEffect.Close, close.await())
        assertFalse(viewModel.uiState.value.hasChanges)
        assertEquals(1, schedules.schedules.value.size)
    }
}
