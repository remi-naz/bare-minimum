package dev.ridill.bareminimum.core.common.time

import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals

internal class DateTimeUtilsTest {

    @Test
    fun ceilHourKeepsAFullHour() {
        assertEquals(0, LocalTime(0, 0).ceilHour())
        assertEquals(17, LocalTime(17, 0).ceilHour())
    }

    @Test
    fun ceilHourRoundsUpPastTheFullHour() {
        assertEquals(18, LocalTime(17, 1).ceilHour())
        assertEquals(18, LocalTime(17, 0, 1).ceilHour())
    }

    @Test
    fun ceilHourIs24InTheLastHourOfTheDay() {
        assertEquals(24, LocalTime(23, 30).ceilHour())
    }
}
