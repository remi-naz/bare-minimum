package dev.ridill.bareminimum.feature.timer.impl.today

import dev.ridill.bareminimum.core.domain.repository.TimeEntryError
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

/** The note field in [TodayViewModel] (test plan "Note"). */
@OptIn(ExperimentalCoroutinesApi::class)
internal class TodayViewModelNoteTest : TodayViewModelTestBase() {

    private fun TodayViewModel.noteText(): String = noteState.text.toString()

    private fun FakeTimeEntryRepository.noteSaves(): List<String> =
        calls.filterIsInstance<EntryCall.UpdateRunningNote>().map { it.note }

    /** T-TODAY-029 · REQ-TODAY-010 */
    @Test
    fun tToday029TheNoteIsSaved500MsAfterTheLastKeystrokeTrimmed() = runTest {
        entries.add(at("2026-12-09", "13:00"), null, zone)
        val viewModel = viewModel()

        type(viewModel, "Fix")
        advance(300.milliseconds)
        type(viewModel, "Fix bug ")
        advance(499.milliseconds)
        assertEquals(emptyList(), entries.noteSaves())

        advance(1.milliseconds)
        assertEquals(listOf("Fix bug"), entries.noteSaves())
        assertEquals("Fix bug ", viewModel.noteText())
    }

    /** T-TODAY-030 · REQ-TODAY-011 */
    @Test
    fun tToday030ClockOutSavesTheNotesCurrentTextAtOnce() = runTest {
        entries.add(at("2026-12-09", "09:00"), null, zone, note = "Planning")
        val viewModel = viewModel()
        type(viewModel, "Wrap up")
        advance(100.milliseconds)

        send(viewModel, TodayIntent.OnClockOutClick)
        advance(1.seconds)

        assertEquals(
            listOf(EntryCall.ClockOut(time.current - 1.seconds, "Wrap up")),
            entries.calls.filterIsInstance<EntryCall.ClockOut>(),
        )
        assertEquals(emptyList(), entries.noteSaves())
    }

    /** T-TODAY-031 · REQ-TODAY-014 */
    @Test
    fun tToday031TheFieldShowsTheStoredNoteOrNewerTypedText() = runTest {
        val id = entries.add(at("2026-12-09", "09:00"), null, zone, note = "Planning")
        val viewModel = viewModel()
        assertEquals("Planning", viewModel.noteText())

        type(viewModel, "Planning v2")
        assertEquals("Planning v2", viewModel.noteText())

        entries.change(id) { it.copy(note = "Changed elsewhere") }
        advance(100.milliseconds)
        assertEquals("Planning v2", viewModel.noteText())
    }

    /** T-TODAY-032 · REQ-TODAY-054 */
    @Test
    fun tToday032TheLatestNoteChangeWins() = runTest {
        val id = entries.add(at("2026-12-09", "09:00"), null, zone)
        val viewModel = viewModel()
        type(viewModel, "A")
        advance(500.milliseconds)
        assertEquals(listOf("A"), entries.noteSaves())

        entries.change(id) { it.copy(note = "B") }
        advance(100.milliseconds)
        assertEquals("B", viewModel.noteText())

        send(viewModel, TodayIntent.OnClockOutClick)
        val clockOutNote = entries.calls.filterIsInstance<EntryCall.ClockOut>().single().note
        assertTrue(clockOutNote == "B" || clockOutNote == null, "Clock out saved the note \"$clockOutNote\"")
        assertNotEquals("A", entries.entries.value.single().note)

        // After the outside change, the user types again and that wins.
        val again = FakeTimeEntryRepository()
        val againId = again.add(at("2026-12-09", "09:00"), null, zone)
        val second = viewModel(entryRepository = again)
        type(second, "A")
        advance(500.milliseconds)
        again.change(againId) { it.copy(note = "B") }
        advance(100.milliseconds)
        type(second, "C")
        advance(500.milliseconds)
        assertEquals("C", again.entries.value.single().note)
    }

    /** T-TODAY-033 · REQ-TODAY-055, STATE-TODAY-015 */
    @Test
    fun tToday033TheNoteFieldEmptiesWhenTheEntryEndsElsewhere() = runTest {
        val endedId = entries.add(at("2026-12-09", "09:00"), null, zone)
        val ended = viewModel()
        type(ended, "Draft")
        assertEquals(ClockStatus.OnTheClock, state(ended).clockStatus)

        entries.change(endedId) { it.copy(end = time.current) }
        advance(100.milliseconds)

        assertEquals(ClockStatus.OffTheClock, state(ended).clockStatus)
        assertEquals("", ended.noteText())

        val deletedEntries = FakeTimeEntryRepository()
        val deletedId = deletedEntries.add(at("2026-12-09", "09:00"), null, zone)
        val deleted = viewModel(entryRepository = deletedEntries)
        type(deleted, "Draft")

        deletedEntries.delete(deletedId, time.current)
        advance(100.milliseconds)

        assertEquals(ClockStatus.OffTheClock, state(deleted).clockStatus)
        assertEquals("", deleted.noteText())
    }

    /** T-TODAY-034 · REQ-TODAY-060, ERR-TODAY-006 */
    @Test
    fun tToday034AWaitingNoteIsSavedBeforeTheEditorOpens() = runTest {
        val id = entries.add(at("2026-12-09", "09:00"), null, zone)
        val viewModel = viewModel()
        val events = collectEventsWithCalls(viewModel)
        type(viewModel, "Draft")
        advance(200.milliseconds)

        send(viewModel, TodayIntent.OnEntryClick(id))

        val (event, callsBefore) = events.single()
        assertEquals(TodayEvent.OpenEntry(id), event)
        assertEquals(listOf<EntryCall>(EntryCall.UpdateRunningNote("Draft")), callsBefore)

        // The save fails: the error shows, then the editor still opens.
        val failing = FakeTimeEntryRepository()
        val failingId = failing.add(at("2026-12-09", "09:00"), null, zone)
        failing.nextError[EntryWrite.UpdateRunningNote] = TimeEntryError.Storage
        val second = viewModel(entryRepository = failing)
        val secondEvents = collectEvents(second)
        type(second, "Draft")
        advance(200.milliseconds)

        send(second, TodayIntent.OnEntryClick(failingId))

        assertEquals(
            listOf(TodayEvent.SaveFailed(TodayAction.SaveNote), TodayEvent.OpenEntry(failingId)),
            secondEvents,
        )
        assertEquals("Draft", second.noteText())
    }

    /** T-TODAY-035 · UI-TODAY-009 */
    @Test
    fun tToday035TheNoteCounterShowsFrom120Characters() = runTest {
        val viewModel = viewModel()

        type(viewModel, "x".repeat(119))
        assertFalse(state(viewModel).isNoteCounterVisible)

        type(viewModel, "x".repeat(120))
        assertTrue(state(viewModel).isNoteCounterVisible)
    }

    /** T-TODAY-082 · REQ-TODAY-063, REQ-TODAY-014 */
    @Test
    fun tToday082TextTypedOffTheClockIsSavedWhenAnEntryAppears() = runTest {
        val viewModel = viewModel()
        type(viewModel, "Plan")
        advance(600.milliseconds)

        entries.add(at("2026-12-09", "13:00"), null, zone, note = "")
        runCurrent()
        advance(500.milliseconds)

        assertEquals(listOf("Plan"), entries.noteSaves())
        assertEquals("Plan", viewModel.noteText())

        // Spaces around the text are trimmed in the save.
        val spaced = FakeTimeEntryRepository()
        val second = viewModel(entryRepository = spaced)
        type(second, " Plan ")
        advance(600.milliseconds)

        spaced.add(at("2026-12-09", "13:00"), null, zone, note = "")
        runCurrent()
        advance(500.milliseconds)

        assertEquals(listOf("Plan"), spaced.noteSaves())
    }

    /** T-TODAY-083 · REQ-TODAY-063 */
    @Test
    fun tToday083AnEmptyFieldSavesNothingWhenAnEntryAppears() = runTest {
        val viewModel = viewModel()

        entries.add(at("2026-12-09", "13:00"), null, zone, note = "Standup")
        runCurrent()
        advance(1.seconds)

        assertEquals(emptyList(), entries.noteSaves())
        assertEquals("Standup", viewModel.noteText())
    }

    /** T-TODAY-084 · REQ-TODAY-054 */
    @Test
    fun tToday084AFailedSaveDoesNotBringBackAnOlderNote() = runTest {
        val id = entries.add(at("2026-12-09", "09:00"), null, zone, note = "Old")
        val viewModel = viewModel()
        entries.nextError[EntryWrite.UpdateRunningNote] = TimeEntryError.Storage
        type(viewModel, "New")
        advance(500.milliseconds)

        entries.change(id) { it.copy(note = "Edited") }
        advance(100.milliseconds)
        send(viewModel, TodayIntent.OnClockOutClick)

        // The plan names a null note; the stored "Edited" is also what the field shows by now, so
        // either keeps it. What must never be saved is the failed "New".
        val clockOutNote = entries.calls.filterIsInstance<EntryCall.ClockOut>().single().note
        assertTrue(clockOutNote == null || clockOutNote == "Edited", "Clock out saved the note \"$clockOutNote\"")
        assertEquals("Edited", entries.entries.value.single().note)

        // With nothing changed elsewhere, the failed text is the one to save.
        val untouched = FakeTimeEntryRepository()
        untouched.add(at("2026-12-09", "09:00"), null, zone, note = "Old")
        val second = viewModel(entryRepository = untouched)
        untouched.nextError[EntryWrite.UpdateRunningNote] = TimeEntryError.Storage
        type(second, "New")
        advance(500.milliseconds)

        send(second, TodayIntent.OnClockOutClick)

        assertEquals("New", untouched.calls.filterIsInstance<EntryCall.ClockOut>().single().note)
    }

    /** T-TODAY-085 · REQ-TODAY-060, ERR-TODAY-006 */
    @Test
    fun tToday085AFailedNoteSaveStillOpensTheEditorForFixEndTimeAndClockOutAfter24Hours() = runTest {
        val fixRepository = FakeTimeEntryRepository()
        val fixId = fixRepository.add(at("2026-12-08", "21:00"), null, zone)
        val fix = viewModel(entryRepository = fixRepository)
        val fixEvents = collectEvents(fix)
        type(fix, "Draft")
        advance(200.milliseconds)
        fixRepository.nextError[EntryWrite.UpdateRunningNote] = TimeEntryError.Storage

        send(fix, TodayIntent.OnFixEndTimeClick)

        assertEquals(listOf(TodayEvent.SaveFailed(TodayAction.SaveNote), TodayEvent.OpenEntry(fixId)), fixEvents)
        assertEquals("Draft", fix.noteText())

        val clockOutRepository = FakeTimeEntryRepository()
        val clockOutId = clockOutRepository.add(at("2026-12-08", "13:59:59"), null, zone)
        val clockOut = viewModel(entryRepository = clockOutRepository)
        val clockOutEvents = collectEvents(clockOut)
        type(clockOut, "Draft")
        advance(200.milliseconds)
        clockOutRepository.nextError[EntryWrite.UpdateRunningNote] = TimeEntryError.Storage

        send(clockOut, TodayIntent.OnClockOutClick)

        assertEquals(
            listOf(TodayEvent.SaveFailed(TodayAction.SaveNote), TodayEvent.OpenEntry(clockOutId)),
            clockOutEvents,
        )
        assertEquals("Draft", clockOut.noteText())
    }
}
