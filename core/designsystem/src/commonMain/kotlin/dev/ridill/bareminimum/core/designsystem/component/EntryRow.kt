package dev.ridill.bareminimum.core.designsystem.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemColors
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.ListItemShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import dev.ridill.bareminimum.core.designsystem.generated.resources.Res
import dev.ridill.bareminimum.core.designsystem.generated.resources.entry_edited
import dev.ridill.bareminimum.core.designsystem.generated.resources.entry_ends_next_day
import dev.ridill.bareminimum.core.designsystem.generated.resources.entry_note_with_breaks
import dev.ridill.bareminimum.core.designsystem.generated.resources.entry_running
import dev.ridill.bareminimum.core.designsystem.generated.resources.entry_time_range
import dev.ridill.bareminimum.core.designsystem.generated.resources.ic_chevron_right
import dev.ridill.bareminimum.core.designsystem.theme.spacing
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Duration

/**
 * One time entry: `09:02 – 12:30` (or `Running`, or `+1 day` past midnight), the note, an
 * "Edited by hand" marker, and its duration. Times come formatted from the caller.
 *
 * A Material 3 segmented list item. [shapes] come from `ListItemDefaults.segmentedShapes(index,
 * count)` when the entries are stacked as separate cards (Today). By default every state (pressed,
 * focused, hovered, dragged, selected) is a rectangle, for a row that sits inside a container of its
 * own (Timesheet, where a swipe background shows behind the row).
 */
@Composable
public fun EntryRow(
    start: String,
    end: String?,
    duration: Duration,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    shapes: ListItemShapes = flatShapes(),
    colors: ListItemColors = ListItemDefaults.segmentedColors(),
    note: String = "",
    endsNextDay: Boolean = false,
    isEdited: Boolean = false,
    /** The breaks of the entry, already formatted ("1 break, 8m"), shown after the note. */
    breaks: String = "",
    /** [breaks] as it is read out ("1 break, 8 minutes"); defaults to the shown text. */
    breaksSpoken: String = breaks,
    showsChevron: Boolean = false,
) {
    val endText = when {
        end == null -> stringResource(Res.string.entry_running)
        endsNextDay -> stringResource(Res.string.entry_ends_next_day, end)
        else -> end
    }
    val noteLine = when {
        note.isNotBlank() && breaks.isNotBlank() -> stringResource(
            Res.string.entry_note_with_breaks,
            note,
            breaks,
        )

        note.isNotBlank() -> note
        else -> breaks
    }
    val spokenNoteLine = when {
        note.isNotBlank() && breaks.isNotBlank() ->
            stringResource(Res.string.entry_note_with_breaks, note, breaksSpoken)

        note.isNotBlank() -> note
        else -> breaksSpoken
    }
    SegmentedListItem(
        onClick = onClick,
        shapes = shapes,
        modifier = modifier,
        colors = colors,
        trailingContent = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.smallIncreased),
            ) {
                DurationText(
                    duration = duration,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                if (showsChevron) {
                    Icon(
                        painter = painterResource(Res.drawable.ic_chevron_right),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        },
        supportingContent = if (noteLine.isNotBlank() || isEdited) {
            {
                Column {
                    if (noteLine.isNotBlank()) {
                        Text(
                            text = noteLine,
                            modifier = Modifier.semantics { contentDescription = spokenNoteLine },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (isEdited) {
                        Text(
                            text = stringResource(Res.string.entry_edited),
                            style = MaterialTheme.typography.labelSmall,
                        )
                    }
                }
            }
        } else {
            null
        },
    ) {
        Text(
            text = stringResource(Res.string.entry_time_range, start, endText),
            style = MaterialTheme.typography.bodyLarge.merge(TabularFigures),
        )
    }
}

/**
 * Rectangular shapes for every state of a list item. A `ListItemShapes` only replaces the states it
 * is given, so each one is named here; the rest would keep the rounded library defaults.
 */
@Composable
private fun flatShapes(): ListItemShapes = ListItemDefaults.shapes(
    shape = RectangleShape,
    selectedShape = RectangleShape,
    pressedShape = RectangleShape,
    focusedShape = RectangleShape,
    hoveredShape = RectangleShape,
    draggedShape = RectangleShape,
)
