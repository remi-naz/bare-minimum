package dev.ridill.bareminimum.feature.timer.impl.today

import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.snapshots.Snapshot
import androidx.lifecycle.SavedStateHandle
import dev.ridill.bareminimum.core.domain.calc.ScheduleDefaults
import dev.ridill.bareminimum.core.model.EntryBreak
import dev.ridill.bareminimum.core.model.WorkDay
import dev.ridill.bareminimum.core.model.WorkSchedule
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

/**
 * The shared set-up of the Today ViewModel tests (test plan "Shared test data", DEV-65):
 * Europe/Berlin, now is Wednesday 2026-12-09 14:00, week start Monday, so the week is Monday
 * 2026-12-07 to Sunday 2026-12-13. The schedule is the default week: Monday to Friday 09:00 to
 * 17:00 with a 30 minute break (7h 30m a day), weekend off.
 */
@OptIn(ExperimentalCoroutinesApi::class)
internal abstract class TodayViewModelTestBase {

    protected val zone: TimeZone = BerlinZone
    protected val time = FakeTimeProvider(at("2026-12-09", "14:00"), zone)
    protected val entries = FakeTimeEntryRepository()
    protected val schedules = FakeWorkScheduleRepository()
    protected val settings = FakeSettingsRepository()

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    /**
     * A ViewModel whose state is collected for the rest of the test. A test with several separate
     * cases passes its own [entryRepository] for each.
     */
    protected fun TestScope.viewModel(
        savedStateHandle: SavedStateHandle = SavedStateHandle(),
        entryRepository: FakeTimeEntryRepository = entries,
    ): TodayViewModel {
        val viewModel = newViewModel(savedStateHandle, entryRepository)
        backgroundScope.launch { viewModel.state.collect {} }
        runCurrent()
        return viewModel
    }

    /** A ViewModel nobody collects yet. */
    protected fun newViewModel(
        savedStateHandle: SavedStateHandle = SavedStateHandle(),
        entryRepository: FakeTimeEntryRepository = entries,
    ): TodayViewModel = TodayViewModel(savedStateHandle, entryRepository, schedules, settings, time)

    /** The events the ViewModel sends from now on, in order. */
    protected fun TestScope.collectEvents(viewModel: TodayViewModel): List<TodayEvent> {
        val events = mutableListOf<TodayEvent>()
        backgroundScope.launch { viewModel.events.collect { events += it } }
        runCurrent()
        return events
    }

    /**
     * The events the ViewModel sends from now on, each with the writes [entryRepository] had
     * recorded when it came, to check a write happened before an event.
     */
    protected fun TestScope.collectEventsWithCalls(
        viewModel: TodayViewModel,
        entryRepository: FakeTimeEntryRepository = entries,
    ): List<Pair<TodayEvent, List<EntryCall>>> {
        val events = mutableListOf<Pair<TodayEvent, List<EntryCall>>>()
        backgroundScope.launch { viewModel.events.collect { events += it to entryRepository.calls.toList() } }
        runCurrent()
        return events
    }

    /** Sets the clock to one second before [instant], then lets one second pass, so a tick comes at [instant]. */
    protected fun TestScope.jumpTo(instant: Instant) {
        time.current = instant - 1.seconds
        advance(1.seconds)
    }

    /** Sends the intents in order, then lets the state settle. */
    protected fun TestScope.send(viewModel: TodayViewModel, vararg intents: TodayIntent) {
        intents.forEach(viewModel::onIntent)
        runCurrent()
    }

    /** Types [text] into the note field, replacing what was there (ARCH-105). */
    protected fun TestScope.type(viewModel: TodayViewModel, text: String) {
        viewModel.noteState.setTextAndPlaceCursorAtEnd(text)
        Snapshot.sendApplyNotifications()
        runCurrent()
    }

    /** Moves the fake clock and virtual time forward together, then runs what is due. */
    protected fun TestScope.advance(by: Duration) {
        time.current += by
        advanceTimeBy(by)
        runCurrent()
    }

    protected fun state(viewModel: TodayViewModel): TodayState = viewModel.state.value

    protected fun at(date: String, time: String, zone: TimeZone = BerlinZone): Instant = instantAt(date, time, zone)
}

internal val BerlinZone: TimeZone = TimeZone.of("Europe/Berlin")
internal val KolkataZone: TimeZone = TimeZone.of("Asia/Kolkata")

internal fun instantAt(date: String, time: String, zone: TimeZone = BerlinZone): Instant =
    LocalDateTime(LocalDate.parse(date), LocalTime.parse(time)).toInstant(zone)

internal fun localTime(text: String): LocalTime = LocalTime.parse(text)

internal fun closedBreak(start: Instant, end: Instant) = EntryBreak(start, end)

internal fun openBreak(start: Instant) = EntryBreak(start, null)

/** A schedule version with the default week, except [days] which replace those weekdays. */
internal fun version(id: Long, effectiveFrom: LocalDate, days: Map<DayOfWeek, WorkDay> = emptyMap()): WorkSchedule =
    WorkSchedule(id = id, effectiveFrom = effectiveFrom, days = ScheduleDefaults.days() + days)

internal fun workDay(day: DayOfWeek, start: String, end: String, breakMinutes: Int = 0, isWorking: Boolean = true) =
    WorkDay(day, isWorking, LocalTime.parse(start), LocalTime.parse(end), breakMinutes)
