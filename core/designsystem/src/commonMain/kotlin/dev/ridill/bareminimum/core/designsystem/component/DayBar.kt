package dev.ridill.bareminimum.core.designsystem.component

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.unit.dp
import kotlin.time.Duration

/**
 * One day in a chart of days: the expected time as an outline and the worked time as a fill,
 * both measured against [scale] (the chart's tallest value, drawn at full height). The fill is
 * ink below the expected time and primary once met; time over expected is drawn in the
 * attention (error) colour. Decorative like [ProgressMeter]: callers give the numbers as text.
 * Size it with [modifier] (the design's bars are at most 30 dp wide). Corners use the theme's
 * extraSmall shape.
 */
@Composable
public fun DayBar(
    worked: Duration,
    expected: Duration,
    scale: Duration,
    modifier: Modifier = Modifier,
) {
    val outline = MaterialTheme.colorScheme.outline
    val empty = MaterialTheme.colorScheme.surfaceContainerHigh
    val progress = MaterialTheme.colorScheme.onSurface
    val met = MaterialTheme.colorScheme.primary
    val over = MaterialTheme.colorScheme.error
    val corner = MaterialTheme.shapes.extraSmall.topStart

    Canvas(modifier = modifier.then(Modifier.fillMaxSize())) {
        if (scale <= Duration.ZERO) return@Canvas
        val radius = CornerRadius(corner.toPx(size, this).coerceAtMost(size.width / 2))
        fun heightOf(duration: Duration): Float =
            (size.height * (duration / scale).toFloat()).coerceIn(0f, size.height)

        val expectedHeight = heightOf(expected)
        val workedHeight = heightOf(worked)

        // A short empty stub keeps a day with nothing expected or worked visible on the axis.
        if (expectedHeight <= 0f && workedHeight <= 0f) {
            val stub = 4.dp.toPx().coerceAtMost(size.height)
            drawRoundRect(
                color = empty,
                topLeft = Offset(0f, size.height - stub),
                size = Size(size.width, stub),
                cornerRadius = CornerRadius(stub / 2),
            )
            return@Canvas
        }

        if (workedHeight > 0f) {
            val top = size.height - workedHeight
            val bar = Path().apply {
                addRoundRect(
                    RoundRect(
                        left = 0f,
                        top = top,
                        right = size.width,
                        bottom = size.height,
                        cornerRadius = radius,
                    ),
                )
            }
            clipPath(bar) {
                when {
                    worked < expected -> drawRect(progress, Offset(0f, top), Size(size.width, workedHeight))
                    else -> {
                        // Met up to the expected line, over above it.
                        drawRect(met, Offset(0f, size.height - expectedHeight), Size(size.width, expectedHeight))
                        drawRect(over, Offset(0f, top), Size(size.width, workedHeight - expectedHeight))
                    }
                }
            }
        }

        if (expectedHeight > 0f) {
            val stroke = 1.5.dp.toPx()
            drawRoundRect(
                color = outline,
                topLeft = Offset(stroke / 2, size.height - expectedHeight + stroke / 2),
                size = Size(size.width - stroke, expectedHeight - stroke),
                cornerRadius = radius,
                style = Stroke(width = stroke),
            )
        }
    }
}
