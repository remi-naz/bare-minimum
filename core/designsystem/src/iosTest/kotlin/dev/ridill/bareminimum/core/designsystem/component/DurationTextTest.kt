package dev.ridill.bareminimum.core.designsystem.component

import androidx.compose.runtime.Composable
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

/**
 * The duration texts (Today test plan "Formats"). They are composables, because they read string
 * resources, so they run in a composition without a UI ([EffectComposition]), which needs `iosTest`.
 */
@OptIn(ExperimentalCoroutinesApi::class)
internal class DurationTextTest {

    /** The text [content] returns, read once in a composition. */
    private fun TestScope.composed(content: @Composable () -> String): String {
        var text = ""
        EffectComposition(this) { text = content() }.dispose()
        return text
    }

    /** T-TODAY-078 · UI-TODAY-023 */
    @Test
    fun tToday078DurationsShowWholeHoursAndMinutes() = runTest {
        assertEquals("5h 48m", composed { formatDuration(5.hours + 48.minutes + 59.seconds) })
        assertEquals("8h", composed { formatDuration(8.hours) })
        assertEquals("35m", composed { formatDuration(35.minutes) })
        assertEquals("0m", composed { formatDuration(59.seconds) })
    }

    /** T-TODAY-079 · UI-TODAY-005 */
    @Test
    fun tToday079TheWorkedClockShowsTwoDigitParts() = runTest {
        assertEquals("05h:48m:12s", composed { formatClockDuration(5.hours + 48.minutes + 12.seconds) })
        assertEquals("105h:00m:00s", composed { formatClockDuration(105.hours) })
    }

    /** T-TODAY-080 · A11Y-TODAY-002 */
    @Test
    fun tToday080DurationsAreReadInWords() = runTest {
        val duration = 5.hours + 48.minutes + 12.seconds

        assertEquals("5 hours 48 minutes", composed { speakDuration(duration) })
        assertEquals("5 hours 48 minutes 12 seconds", composed { speakClockDuration(duration) })
    }
}
