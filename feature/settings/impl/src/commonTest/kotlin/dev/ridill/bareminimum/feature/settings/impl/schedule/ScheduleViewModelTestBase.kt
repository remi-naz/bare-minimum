package dev.ridill.bareminimum.feature.settings.impl.schedule

import androidx.lifecycle.SavedStateHandle
import dev.ridill.bareminimum.core.common.time.TimeProvider
import dev.ridill.bareminimum.core.domain.calc.DEFAULT_9_TO_5
import dev.ridill.bareminimum.core.domain.calc.ScheduleDefaults
import dev.ridill.bareminimum.core.model.DayTiming
import dev.ridill.bareminimum.core.model.WorkDay
import dev.ridill.bareminimum.core.model.WorkSchedule
import dev.ridill.bareminimum.feature.settings.impl.FakeSettingsRepository
import dev.ridill.bareminimum.feature.settings.impl.FakeTimeProvider
import dev.ridill.bareminimum.feature.settings.impl.FakeWorkScheduleRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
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
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/**
 * The shared set-up of the Schedule ViewModel tests (DEV-65): Europe/Berlin, now is Thursday
 * 2026-12-10 10:00, week start Monday, so the effective date is Monday 2026-12-07.
 */
@OptIn(ExperimentalCoroutinesApi::class)
internal abstract class ScheduleViewModelTestBase {

    protected val zone: TimeZone = BerlinZone
    protected val time = FakeTimeProvider(instantAt("2026-12-10", "10:00"), zone)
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

    /** A ViewModel whose state is collected for the rest of the test. */
    protected fun TestScope.viewModel(
        savedStateHandle: SavedStateHandle = SavedStateHandle(),
        timeProvider: TimeProvider = time,
    ): ScheduleViewModel {
        val viewModel = ScheduleViewModel(savedStateHandle, schedules, settings, timeProvider)
        backgroundScope.launch { viewModel.state.collect {} }
        runCurrent()
        return viewModel
    }

    /** The events the ViewModel sends from now on, in order. */
    protected fun TestScope.collectEvents(viewModel: ScheduleViewModel): List<ScheduleEvent> {
        val events = mutableListOf<ScheduleEvent>()
        backgroundScope.launch { viewModel.events.collect { events += it } }
        runCurrent()
        return events
    }

    /** Sends the intents in order, then lets the state settle. */
    protected fun TestScope.send(viewModel: ScheduleViewModel, vararg intents: ScheduleIntent) {
        intents.forEach(viewModel::onIntent)
        runCurrent()
    }

    /** Opens [day]'s sheet, applies [edits] and closes the sheet again. */
    protected fun TestScope.edit(viewModel: ScheduleViewModel, day: DayOfWeek, vararg edits: ScheduleIntent) {
        send(viewModel, ScheduleIntent.OnDayTimingClick(day), *edits, ScheduleIntent.OnDayTimingEditDismiss)
    }

    protected fun TestScope.toggle(viewModel: ScheduleViewModel, day: DayOfWeek, on: Boolean) {
        send(viewModel, ScheduleIntent.OnWorkingDayToggle(day, on))
    }
}

internal val BerlinZone: TimeZone = TimeZone.of("Europe/Berlin")
internal val KolkataZone: TimeZone = TimeZone.of("Asia/Kolkata")

internal val DefaultHours: DayTiming = DayTiming.DEFAULT_9_TO_5

/** The "short week" working hours: 08:00 to 12:00 with a 15 minute break. */
internal val ShortHours = DayTiming(LocalTime(8, 0), LocalTime(12, 0), breakDuration = 15.minutes)

/** The days the screen shows as not off: working, or working with a problem. */
internal val ScheduleState.workingDays: Set<DayOfWeek>
    get() = dayStatus.filterValues { it != DayStatus.Off }.keys

/** [workingDays] in the order the week is shown. */
internal val ScheduleState.workingDaysInWeekOrder: List<DayOfWeek>
    get() = weekDays.filter { dayTogglePosition[it] != DayTogglePosition.Unchecked }

internal val Weekdays = DayOfWeek.entries.take(5)

internal fun instantAt(date: String, time: String, zone: TimeZone = BerlinZone): Instant =
    LocalDateTime(LocalDate.parse(date), LocalTime.parse(time)).toInstant(zone)

internal fun setStart(time: String) = ScheduleIntent.OnTimeChange(DayField.Start, LocalTime.parse(time))

internal fun setEnd(time: String) = ScheduleIntent.OnTimeChange(DayField.End, LocalTime.parse(time))

internal fun setBreak(minutes: Int) = ScheduleIntent.OnBreakChange(minutes)

/**
 * The "short week" version effective 2026-11-02: Monday to Thursday 08:00 to 12:00 with a 15 minute
 * break, Friday off with day hours 08:00 to 11:00 and a 15 minute break, weekend off.
 */
internal fun shortWeek(id: Long = 2, effectiveFrom: LocalDate = LocalDate(2026, 11, 2)): WorkSchedule =
    WorkSchedule(
        id = id,
        effectiveFrom = effectiveFrom,
        days = DayOfWeek.entries.associateWith { day ->
            WorkDay(
                dayOfWeek = day,
                isWorking = day <= DayOfWeek.THURSDAY,
                start = LocalTime(8, 0),
                end = if (day == DayOfWeek.FRIDAY) LocalTime(11, 0) else LocalTime(12, 0),
                breakMinutes = 15,
            )
        },
    )

internal fun defaultWeek(id: Long, effectiveFrom: LocalDate): WorkSchedule =
    WorkSchedule(id = id, effectiveFrom = effectiveFrom, days = ScheduleDefaults.days())
