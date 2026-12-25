package dev.ridill.bareminimum.feature.timer.impl.today

import dev.ridill.bareminimum.core.model.EntrySource
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes

/** Today's entries in [TodayViewModel] (test plan "Today's entries"). */
@OptIn(ExperimentalCoroutinesApi::class)
internal class TodayViewModelEntriesTest : TodayViewModelTestBase() {

    /** T-TODAY-050 · REQ-TODAY-025 */
    @Test
    fun tToday050TheListShowsTodaysEntriesInStartOrder() = runTest {
        entries.add(at("2026-12-07", "09:00"), at("2026-12-07", "17:00"), zone)
        entries.add(at("2026-12-08", "23:00"), at("2026-12-09", "01:00"), zone)
        val running = entries.add(at("2026-12-09", "13:10"), null, zone)
        val morning = entries.add(at("2026-12-09", "09:00"), at("2026-12-09", "12:30"), zone)

        val viewModel = viewModel()

        assertEquals(listOf(morning, running), state(viewModel).entries.map { it.id })
    }

    /** T-TODAY-052 · UI-TODAY-016, UI-TODAY-017, UI-TODAY-018, UI-TODAY-019, UI-TODAY-032 */
    @Test
    fun tToday052EachRowsValues() = runTest {
        time.current = at("2026-12-09", "21:00")
        entries.add(
            at("2026-12-09", "09:02"),
            at("2026-12-09", "12:30"),
            zone,
            note = "Planning",
            editedAt = at("2026-12-09", "12:45"),
        )
        entries.add(at("2026-12-09", "13:00"), at("2026-12-09", "13:30"), zone, source = EntrySource.MANUAL)
        entries.add(at("2026-12-09", "23:00", KolkataZone), at("2026-12-10", "00:30", KolkataZone), KolkataZone)
        entries.add(
            at("2026-12-09", "20:00"),
            null,
            zone,
            breaks = listOf(
                closedBreak(at("2026-12-09", "20:10"), at("2026-12-09", "20:18")),
                openBreak(at("2026-12-09", "20:50")),
            ),
        )

        val rows = state(viewModel()).entries

        assertEquals(4, rows.size)
        val (edited, manual, crossing, running) = rows
        assertEquals(localTime("09:02"), edited.start)
        assertEquals(localTime("12:30"), edited.end)
        assertEquals(3.hours + 28.minutes, edited.worked)
        assertEquals("Planning", edited.note)
        assertTrue(edited.isEdited)

        assertTrue(manual.isEdited)

        assertEquals(localTime("23:00"), crossing.start)
        assertEquals(localTime("00:30"), crossing.end)
        assertTrue(crossing.endsNextDay)
        assertFalse(crossing.isEdited)

        assertNull(running.end)
        assertEquals(2, running.breakCount)
        assertEquals(18.minutes, running.breakTime)
        assertEquals(42.minutes, running.worked)
    }

    /** T-TODAY-053 · UI-TODAY-020 */
    @Test
    fun tToday053TheEmptyListsText() = runTest {
        assertEquals(TodayEmptyListText.ClockInToStart, state(viewModel()).emptyListText)

        time.current = at("2026-12-09", "09:00")
        val runningSinceYesterday = FakeTimeEntryRepository().apply { add(at("2026-12-08", "22:00"), null, zone) }
        assertEquals(
            TodayEmptyListText.NoneStartedToday,
            state(viewModel(entryRepository = runningSinceYesterday)).emptyListText,
        )

        val oneToday = FakeTimeEntryRepository().apply { add(at("2026-12-09", "07:00"), at("2026-12-09", "08:00"), zone) }
        assertNull(state(viewModel(entryRepository = oneToday)).emptyListText)
    }

    /** T-TODAY-054 · REQ-TODAY-026 */
    @Test
    fun tToday054TappingAnEntryOpensTheEditorForIt() = runTest {
        val id = entries.add(at("2026-12-09", "09:00"), at("2026-12-09", "12:00"), zone)
        val viewModel = viewModel()
        val events = collectEvents(viewModel)

        send(viewModel, TodayIntent.OnEntryClick(id))

        assertEquals(listOf<TodayEvent>(TodayEvent.OpenEntry(id)), events)
        assertEquals(emptyList(), entries.calls)
    }

    /** T-TODAY-055 · REQ-TODAY-027 */
    @Test
    fun tToday055AddManuallyOpensTheEditorForANewEntry() = runTest {
        val viewModel = viewModel()
        val events = collectEvents(viewModel)

        send(viewModel, TodayIntent.OnAddManuallyClick)

        assertEquals(listOf<TodayEvent>(TodayEvent.AddEntry), events)
    }
}
