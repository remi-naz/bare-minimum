package dev.ridill.bareminimum.core.domain.calc

import dev.ridill.bareminimum.core.model.WorkDay
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime

/** The schedule inserted on first launch. */
object ScheduleDefaults {
    /** Early enough that the first version covers every entry the user can add. */
    val EffectiveFrom: LocalDate = LocalDate(2000, 1, 1)

    val Start: LocalTime = LocalTime(9, 0)
    val End: LocalTime = LocalTime(17, 0)
    const val BREAK_MINUTES: Int = 30

    /** Monday to Friday, 09:00 to 17:00 with a 30 minute break; weekend off. */
    fun days(): Map<DayOfWeek, WorkDay> = DayOfWeek.entries.associateWith { day ->
        WorkDay(
            dayOfWeek = day,
            isWorking = day != DayOfWeek.SATURDAY && day != DayOfWeek.SUNDAY,
            start = Start,
            end = End,
            breakMinutes = BREAK_MINUTES,
        )
    }
}
