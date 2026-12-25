package dev.ridill.bareminimum.core.domain.calc

import dev.ridill.bareminimum.core.model.EntryBreak
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes

/** Breaks and the scheduled break in worked time (Today test plan "Breaks"). */
internal class BreakTimeTest {

    private val schedules = listOf(schedule(1, "2000-01-01"))
    private val wednesday = LocalDate(2026, 12, 9)

    /** T-TODAY-014 · REQ-TODAY-039, REQ-TODAY-038 */
    @Test
    fun tToday014BreakTimeIsNotWorkedTime() {
        for (zoneId in listOf(BERLIN, KOLKATA)) {
            val now = at("2026-12-09", "20:00", zoneId)
            val withOneBreak = entry(1, at("2026-12-09", "13:10", zoneId), at("2026-12-09", "15:20", zoneId), zoneId)
                .copy(breaks = listOf(EntryBreak(at("2026-12-09", "14:00", zoneId), at("2026-12-09", "14:08", zoneId))))
            val withTwoBreaks = entry(2, at("2026-12-09", "16:00", zoneId), at("2026-12-09", "18:00", zoneId), zoneId)
                .copy(
                    breaks = listOf(
                        EntryBreak(at("2026-12-09", "16:30", zoneId), at("2026-12-09", "16:35", zoneId)),
                        EntryBreak(at("2026-12-09", "17:00", zoneId), at("2026-12-09", "17:10", zoneId)),
                    ),
                )

            assertEquals(2.hours + 2.minutes, withOneBreak.workedDuration(now), zoneId)
            assertEquals(2.hours + 2.minutes, summarizeDay(wednesday, listOf(withOneBreak), schedules, now).worked, zoneId)
            assertEquals(15.minutes, withTwoBreaks.breakTime(now), zoneId)
        }
    }

    /** T-TODAY-017 · REQ-TODAY-049 */
    @Test
    fun tToday017TheScheduledBreakNeverChangesWorkedTime() {
        val day = entry(1, at("2026-12-09", "09:00"), at("2026-12-09", "17:00"))

        val summary = summarizeDay(wednesday, listOf(day), schedules, now = at("2026-12-09", "20:00"))

        assertEquals(8.hours, summary.worked)
        assertEquals(7.hours + 30.minutes, summary.expected)
    }
}
