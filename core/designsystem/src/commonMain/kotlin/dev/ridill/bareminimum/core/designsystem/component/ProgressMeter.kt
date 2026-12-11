package dev.ridill.bareminimum.core.designsystem.component

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.dp
import dev.ridill.bareminimum.core.designsystem.theme.pill
import kotlin.time.Duration

/**
 * Worked vs expected as an 8 dp bar. Below the expected time the fill uses the ink colour; once
 * met it turns primary, and time over expected shows as a segment in the attention (error)
 * colour. The bar is decorative: callers show the numbers as text, so colour is never the only
 * signal.
 */
@Composable
fun ProgressMeter(
    worked: Duration,
    expected: Duration,
    modifier: Modifier = Modifier,
) {
    val track = MaterialTheme.colorScheme.surfaceContainerHigh
    val progress = MaterialTheme.colorScheme.onSurface
    val met = MaterialTheme.colorScheme.primary
    val over = MaterialTheme.colorScheme.error

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(8.dp)
            .clip(MaterialTheme.shapes.pill),
    ) {
        drawRect(track)
        when {
            worked <= Duration.ZERO -> Unit
            expected <= Duration.ZERO -> drawRect(over)
            worked < expected -> drawRect(
                color = progress,
                size = Size(size.width * (worked / expected).toFloat(), size.height),
            )
            else -> {
                val split = size.width * (expected / worked).toFloat()
                drawRect(color = met, size = Size(split, size.height))
                drawRect(
                    color = over,
                    topLeft = Offset(split, 0f),
                    size = Size(size.width - split, size.height),
                )
            }
        }
    }
}
