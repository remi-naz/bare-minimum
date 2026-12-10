package dev.ridill.bareminimum.core.designsystem.component

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.ridill.bareminimum.core.designsystem.generated.resources.Res
import dev.ridill.bareminimum.core.designsystem.generated.resources.entry_edited
import dev.ridill.bareminimum.core.designsystem.generated.resources.entry_ends_next_day
import dev.ridill.bareminimum.core.designsystem.generated.resources.entry_running
import dev.ridill.bareminimum.core.designsystem.generated.resources.entry_time_range
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Duration

/**
 * One time entry: `09:02 – 12:30` (or `Running`, or `+1 day` past midnight), the note, an
 * "Edited by hand" marker, and its duration. Times come formatted from the caller.
 */
@Composable
fun EntryRow(
    start: String,
    end: String?,
    duration: Duration,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    note: String = "",
    endsNextDay: Boolean = false,
    isEdited: Boolean = false,
) {
    val endText = when {
        end == null -> stringResource(Res.string.entry_running)
        endsNextDay -> stringResource(Res.string.entry_ends_next_day, end)
        else -> end
    }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(Res.string.entry_time_range, start, endText),
                style = MaterialTheme.typography.bodyLarge.merge(TabularFigures),
                color = MaterialTheme.colorScheme.onSurface,
            )
            if (note.isNotBlank()) {
                Text(
                    text = note,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (isEdited) {
                Text(
                    text = stringResource(Res.string.entry_edited),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        DurationText(
            duration = duration,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}
