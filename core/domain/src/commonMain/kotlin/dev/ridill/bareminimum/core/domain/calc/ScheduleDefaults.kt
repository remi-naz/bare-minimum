package dev.ridill.bareminimum.core.domain.calc

import dev.ridill.bareminimum.core.model.DayTiming
import dev.ridill.bareminimum.core.model.WorkDay
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlin.time.Duration.Companion.minutes

/** The schedule inserted on first launch. */
public object ScheduleDefaults {
    /** Early enough that the first version covers every entry the user can add. */
    public val EffectiveFrom: LocalDate = LocalDate(2000, 1, 1)

    public val Start: LocalTime = LocalTime(9, 0)
    public val End: LocalTime = LocalTime(17, 0)
    public const val BREAK_MINUTES: Int = 30

    /** Monday to Friday, 09:00 to 17:00 with a 30 minute break; weekend off. */
    public fun days(): Map<DayOfWeek, WorkDay> = DayOfWeek.entries.associateWith { day ->
        WorkDay(
            dayOfWeek = day,
            isWorking = day != DayOfWeek.SATURDAY && day != DayOfWeek.SUNDAY,
            start = Start,
            end = End,
            breakMinutes = BREAK_MINUTES,
        )
    }
}

/** The hours of a working day in the default schedule. */
public val DayTiming.Companion.DEFAULT_9_TO_5: DayTiming
    get() = DayTiming(
        start = ScheduleDefaults.Start,
        end = ScheduleDefaults.End,
        breakDuration = ScheduleDefaults.BREAK_MINUTES.minutes,
    )
