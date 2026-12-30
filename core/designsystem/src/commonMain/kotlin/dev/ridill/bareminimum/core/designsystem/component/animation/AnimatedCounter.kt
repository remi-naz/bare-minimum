package dev.ridill.bareminimum.core.designsystem.component.animation

import androidx.compose.foundation.layout.Row
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.tooling.preview.PreviewLightDark
import dev.ridill.bareminimum.core.designsystem.component.TabularFigures
import dev.ridill.bareminimum.core.designsystem.theme.BareMinimumTheme
import kotlinx.coroutines.delay
import kotlin.math.absoluteValue
import kotlin.time.Duration.Companion.seconds

/**
 * Shows [count] with each digit spinning on its own, so only the digits that change move: 41 to 42
 * moves the ones digit, 49 to 50 moves both. Digits slide up while the count rises and down while it
 * falls, as in [VerticalNumberSpinnerContent]. Read out as the whole number.
 *
 * [minDigits] pads with leading zeros (`05` for 5 with 2), so a ticking value keeps its width; a
 * longer number still shows every digit. A negative count shows a minus sign and is not padded.
 */
@Composable
public fun AnimatedCounter(
    count: Int,
    modifier: Modifier = Modifier,
    style: TextStyle = LocalTextStyle.current,
    color: Color = Color.Unspecified,
    minDigits: Int = 1,
) {
    AnimatedCounter(count = count.toLong(), modifier = modifier, style = style, color = color, minDigits = minDigits)
}

/** [AnimatedCounter] for a `Long` count, such as the hours of a long-running clock. */
@Composable
public fun AnimatedCounter(
    count: Long,
    modifier: Modifier = Modifier,
    style: TextStyle = LocalTextStyle.current,
    color: Color = Color.Unspecified,
    minDigits: Int = 1,
) {
    require(minDigits >= 1) { "minDigits must be at least 1, was $minDigits" }
    val magnitude = count.absoluteValue
    val spoken = count.toString()
    Row(modifier = modifier.clearAndSetSemantics { contentDescription = spoken }) {
        if (count < 0) {
            Text(text = "-", style = style.merge(TabularFigures), color = color, softWrap = false)
        }
        for (place in displayedPlaces(magnitude, minDigits) - 1 downTo 0) {
            // Keyed by place, not by position: when 99 becomes 100 the old digits keep their state
            // and stay in place, and only the new leading digit is added.
            key(place) {
                // The spinner follows the number left of this digit, not the digit: 9 rolling over to 0
                // is still an increase, so it slides up like every other step.
                VerticalNumberSpinnerContent(number = magnitude.numberUpTo(place)) { shown ->
                    Text(
                        text = (shown % 10).toString(),
                        style = style.merge(TabularFigures),
                        color = color,
                        softWrap = false,
                    )
                }
            }
        }
    }
}

/**
 * The value of the digits from the left down to [place], where 0 is the ones digit: `numberUpTo(1)`
 * of 1234 is 123. It changes exactly when that digit or one to its left changes.
 */
internal fun Long.numberUpTo(place: Int): Long {
    var rest = this
    repeat(place) { rest /= 10 }
    return rest
}

/** How many digits show: those of [magnitude], padded with zeros up to [minDigits]. */
internal fun displayedPlaces(magnitude: Long, minDigits: Int): Int = maxOf(magnitude.placeCount(), minDigits)

/** How many digits a non-negative number has; zero has one. */
internal fun Long.placeCount(): Int = toString().length

@Composable
private fun CountingUp() {
    var count by remember { mutableIntStateOf(7) }
    LaunchedEffect(Unit) {
        // Passes 9 to 10, 99 to 100 and zero, so the preview shows digits appearing and rolling over.
        while (true) {
            delay(1.seconds)
            count = if (count >= 101) -3 else count + 1
        }
    }
    AnimatedCounter(
        count = count,
        style = MaterialTheme.typography.displayLarge,
        color = MaterialTheme.colorScheme.onSurface,
    )
}

@PreviewLightDark
@Composable
private fun AnimatedCounterPreview() {
    BareMinimumTheme { CountingUp() }
}
