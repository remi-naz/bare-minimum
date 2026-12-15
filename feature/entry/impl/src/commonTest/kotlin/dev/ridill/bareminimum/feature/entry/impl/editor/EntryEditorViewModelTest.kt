package dev.ridill.bareminimum.feature.entry.impl.editor

import dev.ridill.bareminimum.core.domain.calc.EntryProblem
import dev.ridill.bareminimum.core.domain.calc.ScheduleDefaults
import dev.ridill.bareminimum.core.model.EntrySource
import dev.ridill.bareminimum.core.model.WorkSchedule
import dev.ridill.bareminimum.feature.entry.api.EntryEditorRoute
import dev.ridill.bareminimum.feature.entry.impl.FakeTimeEntryRepository
import dev.ridill.bareminimum.feature.entry.impl.FakeTimeProvider
import dev.ridill.bareminimum.feature.entry.impl.FakeWorkScheduleRepository
import dev.ridill.bareminimum.feature.entry.impl.undo.EntryDeletions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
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
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
internal class EntryEditorViewModelTest {

    private val zone = TimeZone.of("Europe/Berlin")
    private val time = FakeTimeProvider(at("2026-12-09", "14:00"), zone) // Wednesday
    private val entries = FakeTimeEntryRepository()
    private val schedules = FakeWorkScheduleRepository()
    private val deletions = EntryDeletions()

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun at(date: String, time: String, zone: TimeZone = this.zone): Instant =
        LocalDateTime(LocalDate.parse(date), LocalTime.parse(time)).toInstant(zone)

    private class Collected(val viewModel: EntryEditorViewModel, val effects: List<EntryEditorEffect>)

    /** A ViewModel whose state and effects are collected for the rest of the test. */
    private fun TestScope.editor(route: EntryEditorRoute): Collected {
        val viewModel = EntryEditorViewModel(route, entries, schedules, deletions, time)
        val effects = mutableListOf<EntryEditorEffect>()
        backgroundScope.launch { viewModel.uiState.collect {} }
        backgroundScope.launch { viewModel.effects.collect { effects += it } }
        runCurrent()
        return Collected(viewModel, effects)
    }

    @Test
    fun editShowsTheEntryInItsOwnZone() = runTest {
        val kolkata = TimeZone.of("Asia/Kolkata")
        val id = entries.add(at("2026-12-08", "09:00", kolkata), at("2026-12-08", "12:30", kolkata), kolkata, "Planning")

        val state = editor(EntryEditorRoute(entryId = id)).viewModel.uiState.value

        assertFalse(state.isLoading)
        assertFalse(state.isNew)
        assertEquals(LocalDate(2026, 12, 8), state.date)
        assertEquals(LocalTime(9, 0), state.start)
        assertEquals(LocalTime(12, 30), state.end)
        assertEquals("Planning", state.note)
        assertEquals(3.hours + 30.minutes, state.worked)
        assertFalse(state.hasChanges)
        assertFalse(state.canSave)
        assertFalse(state.isEdited)
    }

    @Test
    fun savingAnEditKeepsTheZoneAndMarksItEdited() = runTest {
        val id = entries.add(at("2026-12-09", "09:00"), at("2026-12-09", "12:00"), zone)
        val (viewModel, effects) = editor(EntryEditorRoute(entryId = id)).let { it.viewModel to it.effects }

        viewModel.onEvent(EntryEditorEvent.SetEnd(LocalTime(12, 45)))
        viewModel.onEvent(EntryEditorEvent.NoteChanged("  Review  "))
        assertTrue(viewModel.uiState.value.canSave)
        viewModel.onEvent(EntryEditorEvent.Save)
        runCurrent()

        val saved = assertNotNull(entries.get(id))
        assertEquals(at("2026-12-09", "09:00"), saved.start)
        assertEquals(at("2026-12-09", "12:45"), saved.end)
        assertEquals("Review", saved.note)
        assertEquals(zone.id, saved.zoneId)
        assertNotNull(saved.editedAt)
        assertEquals(listOf<EntryEditorEffect>(EntryEditorEffect.Close), effects)
    }

    @Test
    fun addStartsFromTheScheduledHoursOfThatDay() = runTest {
        schedules.schedules.update { list ->
            val days = ScheduleDefaults.days().toMutableMap()
            days[DayOfWeek.MONDAY] = days.getValue(DayOfWeek.MONDAY).copy(start = LocalTime(8, 0), end = LocalTime(16, 30))
            list + WorkSchedule(id = 2, effectiveFrom = LocalDate(2026, 12, 1), days = days)
        }
        val collected = editor(EntryEditorRoute(date = "2026-12-07")) // Monday
        val viewModel = collected.viewModel

        val state = viewModel.uiState.value
        assertTrue(state.isNew)
        assertEquals(LocalDate(2026, 12, 7), state.date)
        assertEquals(LocalTime(8, 0), state.start)
        assertEquals(LocalTime(16, 30), state.end)
        assertTrue(state.canSave)

        viewModel.onEvent(EntryEditorEvent.Save)
        runCurrent()

        val added = entries.entries.value.single()
        assertEquals(at("2026-12-07", "08:00"), added.start)
        assertEquals(at("2026-12-07", "16:30"), added.end)
        assertEquals(EntrySource.MANUAL, added.source)
        assertEquals(listOf<EntryEditorEffect>(EntryEditorEffect.Close), collected.effects)
    }

    @Test
    fun addWithoutADateUsesToday() = runTest {
        val state = editor(EntryEditorRoute()).viewModel.uiState.value

        assertEquals(LocalDate(2026, 12, 9), state.date)
        assertEquals(LocalTime(9, 0), state.start)
        assertEquals(LocalTime(17, 0), state.end)
    }

    @Test
    fun endBeforeStartOffersEndsNextDay() = runTest {
        val viewModel = editor(EntryEditorRoute(date = "2026-12-08")).viewModel

        viewModel.onEvent(EntryEditorEvent.SetStart(LocalTime(22, 0)))
        viewModel.onEvent(EntryEditorEvent.SetEnd(LocalTime(2, 0)))
        var state = viewModel.uiState.value
        assertEquals(listOf<EntryProblem>(EntryProblem.EndBeforeStart), state.problems)
        assertTrue(state.showEndsNextDay)
        assertFalse(state.canSave)

        viewModel.onEvent(EntryEditorEvent.SetEndsNextDay(true))
        state = viewModel.uiState.value
        assertTrue(state.problems.isEmpty())
        assertEquals(4.hours, state.worked)
        assertTrue(state.canSave)

        viewModel.onEvent(EntryEditorEvent.Save)
        runCurrent()
        val added = entries.entries.value.single()
        assertEquals(at("2026-12-09", "02:00"), added.end)
    }

    @Test
    fun endsNextDayTurnsOffOnceTheEndIsAfterTheStart() = runTest {
        val viewModel = editor(EntryEditorRoute(date = "2026-12-08")).viewModel
        viewModel.onEvent(EntryEditorEvent.SetStart(LocalTime(22, 0)))
        viewModel.onEvent(EntryEditorEvent.SetEnd(LocalTime(2, 0)))
        viewModel.onEvent(EntryEditorEvent.SetEndsNextDay(true))

        viewModel.onEvent(EntryEditorEvent.SetEnd(LocalTime(23, 0)))

        val state = viewModel.uiState.value
        assertFalse(state.endsNextDay)
        assertFalse(state.showEndsNextDay)
        assertEquals(1.hours, state.worked)
    }

    @Test
    fun runningLongerThan24HoursBlocksSavingUntilItHasAnEnd() = runTest {
        val id = entries.add(at("2026-12-08", "09:00"), null, zone) // 29 hours by now
        val viewModel = editor(EntryEditorRoute(entryId = id)).viewModel

        viewModel.onEvent(EntryEditorEvent.NoteChanged("Forgot to clock out"))
        var state = viewModel.uiState.value
        assertEquals(listOf<EntryProblem>(EntryProblem.TooLong), state.problems)
        assertFalse(state.canSave)

        viewModel.onEvent(EntryEditorEvent.SetEnd(LocalTime(17, 30)))
        state = viewModel.uiState.value
        assertTrue(state.problems.isEmpty())
        assertTrue(state.canSave)
    }

    @Test
    fun overlapIsAWarningThatStillAllowsSaving() = runTest {
        val other = entries.add(at("2026-12-08", "08:00"), at("2026-12-08", "10:00"), zone)
        val viewModel = editor(EntryEditorRoute(date = "2026-12-08")).viewModel

        viewModel.onEvent(EntryEditorEvent.SetStart(LocalTime(9, 30)))

        val state = viewModel.uiState.value
        assertTrue(state.problems.isEmpty())
        assertEquals(listOf(OverlapUi(other, LocalTime(8, 0), LocalTime(10, 0), date = null)), state.overlaps)
        assertTrue(state.canSave)
    }

    @Test
    fun overlapWithAnEntryFromTheDayBeforeNamesItsDate() = runTest {
        val other = entries.add(at("2026-12-07", "22:00"), at("2026-12-08", "01:00"), zone)
        val viewModel = editor(EntryEditorRoute(date = "2026-12-08")).viewModel

        viewModel.onEvent(EntryEditorEvent.SetStart(LocalTime(0, 30)))

        assertEquals(
            listOf(OverlapUi(other, LocalTime(22, 0), LocalTime(1, 0), date = LocalDate(2026, 12, 7))),
            viewModel.uiState.value.overlaps,
        )
    }

    @Test
    fun fixingTheRunningEntrySetsItsEnd() = runTest {
        time.current = at("2026-12-09", "11:00")
        val id = entries.add(at("2026-12-08", "18:40"), null, zone)
        val viewModel = editor(EntryEditorRoute(entryId = id)).viewModel

        var state = viewModel.uiState.value
        assertNull(state.end)
        assertTrue(state.canBeRunning)
        assertEquals(16.hours + 20.minutes, state.worked)

        viewModel.onEvent(EntryEditorEvent.SetEnd(LocalTime(19, 30)))
        state = viewModel.uiState.value
        assertTrue(state.canSave)
        viewModel.onEvent(EntryEditorEvent.Save)
        runCurrent()

        assertEquals(at("2026-12-08", "19:30"), entries.get(id)?.end)
    }

    @Test
    fun keepRunningClearsTheEndAgain() = runTest {
        val id = entries.add(at("2026-12-09", "09:00"), null, zone)
        val viewModel = editor(EntryEditorRoute(entryId = id)).viewModel

        viewModel.onEvent(EntryEditorEvent.SetEnd(LocalTime(12, 0)))
        viewModel.onEvent(EntryEditorEvent.ClearEnd)

        val state = viewModel.uiState.value
        assertNull(state.end)
        assertFalse(state.hasChanges)
    }

    @Test
    fun runningEntryCannotStartInTheFuture() = runTest {
        val id = entries.add(at("2026-12-09", "09:00"), null, zone)
        val viewModel = editor(EntryEditorRoute(entryId = id)).viewModel

        viewModel.onEvent(EntryEditorEvent.SetStart(LocalTime(15, 0)))

        val state = viewModel.uiState.value
        assertEquals(listOf<EntryProblem>(EntryProblem.StartsInFuture), state.problems)
        assertFalse(state.canSave)
    }

    @Test
    fun finishedEntryCannotBeMadeRunning() = runTest {
        val id = entries.add(at("2026-12-09", "09:00"), at("2026-12-09", "10:00"), zone)
        val viewModel = editor(EntryEditorRoute(entryId = id)).viewModel

        viewModel.onEvent(EntryEditorEvent.ClearEnd)

        assertEquals(LocalTime(10, 0), viewModel.uiState.value.end)
    }

    @Test
    fun deleteSoftDeletesReportsItForUndoAndCloses() = runTest {
        val id = entries.add(at("2026-12-09", "09:00"), at("2026-12-09", "10:00"), zone)
        val reported = MutableStateFlow<Long?>(null)
        backgroundScope.launch { deletions.deleted.collect { reported.value = it } }
        val collected = editor(EntryEditorRoute(entryId = id))

        collected.viewModel.onEvent(EntryEditorEvent.Delete)
        runCurrent()

        assertNull(entries.get(id))
        assertEquals(listOf(id), entries.deleted.map { it.id })
        assertEquals(id, reported.value)
        assertEquals(listOf<EntryEditorEffect>(EntryEditorEffect.Close), collected.effects)
    }

    @Test
    fun failedSaveKeepsTheEditsAndReportsIt() = runTest {
        val id = entries.add(at("2026-12-09", "09:00"), at("2026-12-09", "10:00"), zone)
        val collected = editor(EntryEditorRoute(entryId = id))
        entries.failWrites = true

        collected.viewModel.onEvent(EntryEditorEvent.SetEnd(LocalTime(11, 0)))
        collected.viewModel.onEvent(EntryEditorEvent.Save)
        runCurrent()

        assertEquals(listOf<EntryEditorEffect>(EntryEditorEffect.SaveFailed), collected.effects)
        val state = collected.viewModel.uiState.value
        assertEquals(LocalTime(11, 0), state.end)
        assertFalse(state.isSaving)
    }

    @Test
    fun backWithChangesAsksToDiscard() = runTest {
        val id = entries.add(at("2026-12-09", "09:00"), at("2026-12-09", "10:00"), zone)
        val collected = editor(EntryEditorRoute(entryId = id))
        val viewModel = collected.viewModel

        viewModel.onEvent(EntryEditorEvent.NoteChanged("Changed"))
        viewModel.onEvent(EntryEditorEvent.Back)
        assertTrue(viewModel.uiState.value.showDiscardDialog)
        assertTrue(collected.effects.isEmpty())

        viewModel.onEvent(EntryEditorEvent.DismissDiscard)
        assertFalse(viewModel.uiState.value.showDiscardDialog)

        viewModel.onEvent(EntryEditorEvent.Back)
        viewModel.onEvent(EntryEditorEvent.ConfirmDiscard)
        runCurrent()
        assertEquals(listOf<EntryEditorEffect>(EntryEditorEffect.Close), collected.effects)
        assertEquals("", entries.get(id)?.note)
    }

    @Test
    fun backWithoutChangesCloses() = runTest {
        val collected = editor(EntryEditorRoute())

        collected.viewModel.onEvent(EntryEditorEvent.Back)
        runCurrent()

        assertEquals(listOf<EntryEditorEffect>(EntryEditorEffect.Close), collected.effects)
    }

    @Test
    fun noteIsCappedAt140Characters() = runTest {
        val viewModel = editor(EntryEditorRoute()).viewModel

        viewModel.onEvent(EntryEditorEvent.NoteChanged("x".repeat(200)))

        assertEquals(140, viewModel.uiState.value.note.length)
    }

    @Test
    fun missingEntryShowsNotFound() = runTest {
        val state = editor(EntryEditorRoute(entryId = 42)).viewModel.uiState.value

        assertFalse(state.isLoading)
        assertTrue(state.notFound)
        assertFalse(state.canSave)
    }
}
