package dev.ridill.bareminimum.core.designsystem.component

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import dev.ridill.bareminimum.core.designsystem.theme.pill
import kotlin.time.Duration

/**
 * Worked vs expected as an 8 dp bar. Below the expected time the fill uses the ink colour; once
 * met it turns primary, and time over expected shows as a segment in the attention (error)
 * colour, after a gap. The bar is decorative: callers show the numbers as text, so colour is never
 * the only signal.
 *
 * With [isWavy] the fill below the expected time is a moving wave; the bar is flat otherwise.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
public fun ProgressMeter(
    worked: Duration,
    expected: Duration,
    modifier: Modifier = Modifier,
    isWavy: Boolean = false,
) {
    val track = MaterialTheme.colorScheme.surfaceContainerHigh
    val progress = MaterialTheme.colorScheme.onSurface
    val met = MaterialTheme.colorScheme.primary
    val over = MaterialTheme.colorScheme.error

    // The wave settles flat and rises again instead of switching at once (UI-TODAY-034).
    val wave by animateFloatAsState(
        targetValue = if (isWavy) 1f else 0f,
        animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
        label = "ProgressMeterWave",
    )
    if ((isWavy || wave > 0f) && worked > Duration.ZERO && worked < expected) {
        val fraction = (worked / expected).toFloat()
        val barStroke = Stroke(width = with(LocalDensity.current) { BarHeight.toPx() }, cap = StrokeCap.Round)
        LinearWavyProgressIndicator(
            progress = { fraction },
            // The meter is one item for a screen reader: the caller's text carries the numbers (A11Y-TODAY-003).
            modifier = modifier.fillMaxWidth().clearAndSetSemantics { },
            color = progress,
            trackColor = track,
            stroke = barStroke,
            trackStroke = barStroke,
            // No gap and no stop dot, so the bar looks the same once it settles flat.
            gapSize = 0.dp,
            stopSize = 0.dp,
            // The default amplitude is 0 below 10% and above 95%, which leaves the ends flat.
            // The wave runs over the whole length (UI-TODAY-029).
            amplitude = { wave },
        )
        return
    }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(BarHeight)
            .clip(MaterialTheme.shapes.pill),
    ) {
        drawRect(track)
        when {
            worked <= Duration.ZERO -> {}
            expected <= Duration.ZERO -> {
                drawRect(over)
            }
            worked < expected -> {
                drawRect(
                    color = progress,
                    size = Size(size.width * (worked / expected).toFloat(), size.height),
                )
            }
            // Equal in whole minutes is "Target met": no over segment (UI-TODAY-011, 013).
            worked.inWholeMinutes <= expected.inWholeMinutes -> {
                drawRect(met)
            }
            else -> {
                val gap = OverGap.toPx()
                val minOver = MinOverWidth.toPx()
                // The red segment is at least MinOverWidth wide, and the met part gives way to it.
                val overWidth = maxOf(size.width * (1 - (expected / worked).toFloat()), minOver)
                val metWidth = (size.width - overWidth - gap).coerceAtLeast(0f)
                drawRect(color = met, size = Size(metWidth, size.height))
                drawRect(
                    color = over,
                    topLeft = Offset(size.width - overWidth, 0f),
                    size = Size(overWidth, size.height),
                )
            }
        }
    }
}

private val BarHeight = 8.dp
private val OverGap = 4.dp
private val MinOverWidth = 8.dp
