package dev.ridill.bareminimum.feature.entry.impl.editor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import dev.ridill.bareminimum.core.designsystem.format.HourMinuteColonFormat
import dev.ridill.bareminimum.core.designsystem.component.AppSnackbarHost
import dev.ridill.bareminimum.core.designsystem.component.SnackbarType
import dev.ridill.bareminimum.core.designsystem.component.TabularFigures
import dev.ridill.bareminimum.core.designsystem.component.formatDuration
import dev.ridill.bareminimum.core.designsystem.component.rememberSnackbarController
import dev.ridill.bareminimum.core.designsystem.component.speakDuration
import dev.ridill.bareminimum.core.designsystem.theme.BareMinimumTheme
import dev.ridill.bareminimum.core.domain.calc.EntryProblem
import dev.ridill.bareminimum.core.domain.calc.EntryRules
import dev.ridill.bareminimum.feature.entry.api.EntryEditorRoute
import dev.ridill.bareminimum.feature.entry.impl.generated.resources.Res
import dev.ridill.bareminimum.feature.entry.impl.generated.resources.entry_cancel
import dev.ridill.bareminimum.feature.entry.impl.generated.resources.entry_date
import dev.ridill.bareminimum.feature.entry.impl.generated.resources.entry_delete
import dev.ridill.bareminimum.feature.entry.impl.generated.resources.entry_delete_failed
import dev.ridill.bareminimum.feature.entry.impl.generated.resources.entry_discard
import dev.ridill.bareminimum.feature.entry.impl.generated.resources.entry_discard_text
import dev.ridill.bareminimum.feature.entry.impl.generated.resources.entry_discard_title
import dev.ridill.bareminimum.feature.entry.impl.generated.resources.entry_edited_by_hand
import dev.ridill.bareminimum.feature.entry.impl.generated.resources.entry_end
import dev.ridill.bareminimum.feature.entry.impl.generated.resources.entry_end_running
import dev.ridill.bareminimum.feature.entry.impl.generated.resources.entry_ends_next_day
import dev.ridill.bareminimum.feature.entry.impl.generated.resources.entry_error_end_before_start
import dev.ridill.bareminimum.feature.entry.impl.generated.resources.entry_error_note_too_long
import dev.ridill.bareminimum.feature.entry.impl.generated.resources.entry_error_starts_in_future
import dev.ridill.bareminimum.feature.entry.impl.generated.resources.entry_error_too_long
import dev.ridill.bareminimum.feature.entry.impl.generated.resources.entry_keep_editing
import dev.ridill.bareminimum.feature.entry.impl.generated.resources.entry_keep_running
import dev.ridill.bareminimum.feature.entry.impl.generated.resources.entry_not_found
import dev.ridill.bareminimum.feature.entry.impl.generated.resources.entry_note_counter
import dev.ridill.bareminimum.feature.entry.impl.generated.resources.entry_note_label
import dev.ridill.bareminimum.feature.entry.impl.generated.resources.entry_overlap_day_time
import dev.ridill.bareminimum.feature.entry.impl.generated.resources.entry_overlap_running
import dev.ridill.bareminimum.feature.entry.impl.generated.resources.entry_save
import dev.ridill.bareminimum.feature.entry.impl.generated.resources.entry_save_failed
import dev.ridill.bareminimum.feature.entry.impl.generated.resources.entry_start
import dev.ridill.bareminimum.feature.entry.impl.generated.resources.entry_time_cancel
import dev.ridill.bareminimum.feature.entry.impl.generated.resources.entry_time_ok
import dev.ridill.bareminimum.feature.entry.impl.generated.resources.entry_title_add
import dev.ridill.bareminimum.feature.entry.impl.generated.resources.entry_title_edit
import dev.ridill.bareminimum.feature.entry.impl.generated.resources.entry_warning_overlaps
import dev.ridill.bareminimum.feature.entry.impl.generated.resources.entry_worked
import dev.ridill.bareminimum.feature.entry.impl.ui.formatDate
import dev.ridill.bareminimum.feature.entry.impl.ui.formatShortDate
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.format
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/**
 * Gets the ViewModel for [route] and wires its effects. [onClose] leaves the editor. On wide
 * windows the editor is shown in a dialog ([isDialog]), so it gets a size of its own.
 */
@Composable
internal fun EntryEditorDestination(
    route: EntryEditorRoute,
    isDialog: Boolean,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: EntryEditorViewModel = koinViewModel { parametersOf(route) },
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val currentOnClose by rememberUpdatedState(onClose)
    val snackbarController = rememberSnackbarController()
    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                EntryEditorEffect.Close -> currentOnClose()
                EntryEditorEffect.SaveFailed ->
                    snackbarController.showSnackbar(Res.string.entry_save_failed, type = SnackbarType.Error)
                EntryEditorEffect.DeleteFailed ->
                    snackbarController.showSnackbar(Res.string.entry_delete_failed, type = SnackbarType.Error)
            }
        }
    }
    // System back asks before dropping unsaved changes.
    NavigationBackHandler(
        state = rememberNavigationEventState(NavigationEventInfo.None),
        isBackEnabled = uiState.hasChanges,
        onBackCompleted = { viewModel.onEvent(EntryEditorEvent.Back) },
    )
    EntryEditorScreen(
        uiState = uiState,
        onEvent = viewModel::onEvent,
        snackbarHostState = snackbarController.snackbarHostState,
        modifier = if (isDialog) {
            modifier
                .widthIn(max = DialogMaxWidth)
                .heightIn(max = DialogMaxHeight)
        } else {
            modifier
        },
        isDialog = isDialog,
    )
}

/** Add or edit one entry (spec "Entry editor"). Stateless apart from the open picker. */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun EntryEditorScreen(
    uiState: EntryEditorUiState,
    onEvent: (EntryEditorEvent) -> Unit,
    modifier: Modifier = Modifier,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
    isDialog: Boolean = false,
) {
    val containerColor = if (isDialog) {
        MaterialTheme.colorScheme.surfaceContainerLow
    } else {
        MaterialTheme.colorScheme.background
    }
    Surface(
        modifier = modifier,
        shape = if (isDialog) MaterialTheme.shapes.extraLarge else RectangleShape,
        color = containerColor,
    ) {
        Scaffold(
            containerColor = containerColor,
            snackbarHost = { AppSnackbarHost(snackbarHostState) },
            topBar = {
                CenterAlignedTopAppBar(
                    title = {
                        Text(
                            stringResource(
                                if (uiState.isNew) Res.string.entry_title_add else Res.string.entry_title_edit,
                            ),
                        )
                    },
                    navigationIcon = {
                        TextButton(onClick = { onEvent(EntryEditorEvent.Back) }) {
                            Text(stringResource(Res.string.entry_cancel))
                        }
                    },
                    actions = {
                        TextButton(
                            onClick = { onEvent(EntryEditorEvent.Save) },
                            enabled = uiState.canSave,
                        ) {
                            Text(stringResource(Res.string.entry_save), style = MaterialTheme.typography.titleMedium)
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = containerColor),
                )
            },
        ) { padding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.TopCenter,
            ) {
                when {
                    uiState.isLoading -> LoadingIndicator(modifier = Modifier.align(Alignment.Center))
                    uiState.notFound -> Text(
                        text = stringResource(Res.string.entry_not_found),
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(20.dp),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    else -> EntryEditorContent(uiState = uiState, onEvent = onEvent)
                }
            }
        }
    }

    if (uiState.showDiscardDialog) {
        AlertDialog(
            onDismissRequest = { onEvent(EntryEditorEvent.DismissDiscard) },
            title = { Text(stringResource(Res.string.entry_discard_title)) },
            text = { Text(stringResource(Res.string.entry_discard_text)) },
            confirmButton = {
                TextButton(onClick = { onEvent(EntryEditorEvent.ConfirmDiscard) }) {
                    Text(stringResource(Res.string.entry_discard))
                }
            },
            dismissButton = {
                TextButton(onClick = { onEvent(EntryEditorEvent.DismissDiscard) }) {
                    Text(stringResource(Res.string.entry_keep_editing))
                }
            },
        )
    }
}

/** Which picker is open. Transient UI state, not kept in the ViewModel. */
private enum class Picker { Date, Start, End }

@Composable
private fun EntryEditorContent(
    uiState: EntryEditorUiState,
    onEvent: (EntryEditorEvent) -> Unit,
) {
    var picker by remember { mutableStateOf<Picker?>(null) }
    val endError = EntryProblem.EndBeforeStart in uiState.problems || EntryProblem.TooLong in uiState.problems
    val startError = EntryProblem.StartsInFuture in uiState.problems

    Column(
        modifier = Modifier
            .widthIn(max = MaxContentWidth)
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
        ) {
            Column {
                ValueRow(
                    label = stringResource(Res.string.entry_date),
                    value = formatDate(uiState.date),
                    onClick = { picker = Picker.Date },
                )
                RowDivider()
                ValueRow(
                    label = stringResource(Res.string.entry_start),
                    value = uiState.start.format(HourMinuteColonFormat),
                    isError = startError,
                    onClick = { picker = Picker.Start },
                )
                RowDivider()
                ValueRow(
                    label = stringResource(Res.string.entry_end),
                    value = uiState.end?.format(HourMinuteColonFormat) ?: stringResource(Res.string.entry_end_running),
                    isError = endError,
                    valueIsAccent = uiState.end == null,
                    onClick = { picker = Picker.End },
                )
                if (uiState.showEndsNextDay) {
                    RowDivider()
                    SwitchRow(
                        label = stringResource(Res.string.entry_ends_next_day),
                        checked = uiState.endsNextDay,
                        onCheckedChange = { onEvent(EntryEditorEvent.SetEndsNextDay(it)) },
                    )
                }
            }
        }

        if (uiState.canBeRunning && uiState.end != null) {
            TextButton(
                onClick = { onEvent(EntryEditorEvent.ClearEnd) },
                modifier = Modifier.heightIn(min = 48.dp),
            ) {
                Text(stringResource(Res.string.entry_keep_running))
            }
        }

        if (uiState.problems.isNotEmpty() || uiState.overlaps.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                uiState.problems.forEach { problem ->
                    Text(
                        text = stringResource(problem.message()),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                uiState.overlaps.forEach { overlap ->
                    Text(
                        text = overlapMessage(overlap),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.tertiary,
                    )
                }
            }
        }

        NoteField(note = uiState.note, onNoteChange = { onEvent(EntryEditorEvent.NoteChanged(it)) })

        WorkedRow(uiState = uiState)

        if (uiState.isEdited) {
            Text(
                text = stringResource(Res.string.entry_edited_by_hand),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        if (!uiState.isNew) {
            Button(
                onClick = { onEvent(EntryEditorEvent.Delete) },
                enabled = !uiState.isSaving,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.errorContainer,
                    contentColor = MaterialTheme.colorScheme.onErrorContainer,
                ),
            ) {
                Text(stringResource(Res.string.entry_delete), style = MaterialTheme.typography.titleMedium)
            }
        }
    }

    when (picker) {
        Picker.Date -> EntryDatePickerDialog(
            initial = uiState.date,
            onConfirm = {
                onEvent(EntryEditorEvent.SetDate(it))
                picker = null
            },
            onDismiss = { picker = null },
        )
        Picker.Start -> TimePickerDialog(
            title = stringResource(Res.string.entry_start),
            initial = uiState.start,
            onConfirm = {
                onEvent(EntryEditorEvent.SetStart(it))
                picker = null
            },
            onDismiss = { picker = null },
        )
        Picker.End -> TimePickerDialog(
            title = stringResource(Res.string.entry_end),
            initial = uiState.end ?: uiState.start,
            onConfirm = {
                onEvent(EntryEditorEvent.SetEnd(it))
                picker = null
            },
            onDismiss = { picker = null },
        )
        null -> Unit
    }
}

@Composable
private fun RowDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(horizontal = 16.dp),
        color = MaterialTheme.colorScheme.outlineVariant,
    )
}

/** A label and its value in a small field; the whole row opens a picker. */
@Composable
private fun ValueRow(
    label: String,
    value: String,
    onClick: () -> Unit,
    isError: Boolean = false,
    valueIsAccent: Boolean = false,
) {
    Surface(onClick = onClick, color = MaterialTheme.colorScheme.surfaceContainerLowest) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.bodyLarge,
                color = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
            )
            Surface(
                shape = MaterialTheme.shapes.extraSmall,
                color = if (isError) {
                    MaterialTheme.colorScheme.errorContainer
                } else {
                    MaterialTheme.colorScheme.surfaceContainerHigh
                },
            ) {
                Text(
                    text = value,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    style = MaterialTheme.typography.bodyLarge.merge(TabularFigures),
                    color = when {
                        isError -> MaterialTheme.colorScheme.onErrorContainer
                        valueIsAccent -> MaterialTheme.colorScheme.primary
                        else -> MaterialTheme.colorScheme.onSurface
                    },
                )
            }
        }
    }
}

@Composable
private fun SwitchRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .toggleable(value = checked, role = Role.Switch, onValueChange = onCheckedChange)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Switch(checked = checked, onCheckedChange = null)
    }
}

@Composable
private fun NoteField(
    note: String,
    onNoteChange: (String) -> Unit,
) {
    OutlinedTextField(
        value = note,
        onValueChange = onNoteChange,
        modifier = Modifier.fillMaxWidth(),
        label = { Text(stringResource(Res.string.entry_note_label)) },
        supportingText = if (note.length >= NoteCounterFrom) {
            { Text(stringResource(Res.string.entry_note_counter, note.length, EntryRules.MAX_NOTE_LENGTH)) }
        } else {
            null
        },
        singleLine = true,
        shape = MaterialTheme.shapes.extraSmall,
    )
}

/** "Worked 5h 15m", read in words. */
@Composable
private fun WorkedRow(uiState: EntryEditorUiState) {
    val label = stringResource(Res.string.entry_worked)
    val spoken = "$label, ${speakDuration(uiState.worked)}"
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp)
            .semantics(mergeDescendants = true) { contentDescription = spoken },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = formatDuration(uiState.worked),
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold).merge(TabularFigures),
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

private fun EntryProblem.message() = when (this) {
    EntryProblem.EndBeforeStart -> Res.string.entry_error_end_before_start
    EntryProblem.TooLong -> Res.string.entry_error_too_long
    EntryProblem.StartsInFuture -> Res.string.entry_error_starts_in_future
    EntryProblem.NoteTooLong -> Res.string.entry_error_note_too_long
    // Overlaps are warnings and shown with the other entry's times instead.
    is EntryProblem.Overlaps -> Res.string.entry_warning_overlaps
}

/** "Overlaps the entry 09:00 – 12:30. …", with the date when that entry is on another day. */
@Composable
private fun overlapMessage(overlap: OverlapUi): String {
    val startTime = overlap.start.format(HourMinuteColonFormat)
    val start = overlap.date?.let { stringResource(Res.string.entry_overlap_day_time, formatShortDate(it), startTime) }
        ?: startTime
    val end = overlap.end?.format(HourMinuteColonFormat) ?: stringResource(Res.string.entry_overlap_running)
    return stringResource(Res.string.entry_warning_overlaps, start, end)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EntryDatePickerDialog(
    initial: LocalDate,
    onConfirm: (LocalDate) -> Unit,
    onDismiss: () -> Unit,
) {
    // The Material date picker works in UTC midnight milliseconds; only the date is used.
    val state = rememberDatePickerState(
        initialSelectedDateMillis = initial.atStartOfDayIn(TimeZone.UTC).toEpochMilliseconds(),
    )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    val millis = state.selectedDateMillis
                    if (millis == null) {
                        onDismiss()
                    } else {
                        onConfirm(Instant.fromEpochMilliseconds(millis).toLocalDateTime(TimeZone.UTC).date)
                    }
                },
            ) { Text(stringResource(Res.string.entry_time_ok)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(Res.string.entry_time_cancel)) }
        },
    ) {
        DatePicker(state = state)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TimePickerDialog(
    title: String,
    initial: LocalTime,
    onConfirm: (LocalTime) -> Unit,
    onDismiss: () -> Unit,
) {
    val state = rememberTimePickerState(
        initialHour = initial.hour,
        initialMinute = initial.minute,
        is24Hour = true,
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { TimePicker(state = state) },
        confirmButton = {
            TextButton(onClick = { onConfirm(LocalTime(state.hour, state.minute)) }) {
                Text(stringResource(Res.string.entry_time_ok))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(Res.string.entry_time_cancel)) }
        },
    )
}

private val MaxContentWidth = 600.dp
private val DialogMaxWidth = 560.dp
private val DialogMaxHeight = 720.dp

/** Show the note's character count once it gets close to the limit. */
private const val NoteCounterFrom = EntryRules.MAX_NOTE_LENGTH - 20

// Previews

private val EditState = EntryEditorUiState(
    isLoading = false,
    isNew = false,
    date = LocalDate(2026, 12, 9),
    start = LocalTime(9, 2),
    end = LocalTime(12, 30),
    note = "Sprint planning",
    worked = 3.hours + 28.minutes,
)

@Preview
@Composable
private fun EntryEditorLoadingPreview() {
    BareMinimumTheme { EntryEditorScreen(uiState = EntryEditorUiState(), onEvent = {}) }
}

@Preview
@Composable
private fun EntryEditorAddPreview() {
    BareMinimumTheme {
        EntryEditorScreen(
            uiState = EditState.copy(isNew = true, start = LocalTime(9, 0), end = LocalTime(17, 0), note = "", worked = 8.hours),
            onEvent = {},
        )
    }
}

@Preview
@Composable
private fun EntryEditorEditPreview() {
    BareMinimumTheme { EntryEditorScreen(uiState = EditState.copy(isEdited = true), onEvent = {}) }
}

@Preview
@Composable
private fun EntryEditorEditDarkPreview() {
    BareMinimumTheme(darkTheme = true) { EntryEditorScreen(uiState = EditState, onEvent = {}) }
}

@Preview
@Composable
private fun EntryEditorRunningPreview() {
    BareMinimumTheme {
        EntryEditorScreen(
            uiState = EditState.copy(
                date = LocalDate(2026, 12, 8),
                start = LocalTime(18, 40),
                end = null,
                canBeRunning = true,
                note = "",
                worked = 19.hours + 20.minutes,
            ),
            onEvent = {},
        )
    }
}

@Preview
@Composable
private fun EntryEditorProblemsPreview() {
    BareMinimumTheme {
        EntryEditorScreen(
            uiState = EditState.copy(
                start = LocalTime(22, 0),
                end = LocalTime(6, 0),
                worked = 0.minutes,
                problems = listOf(EntryProblem.EndBeforeStart),
                overlaps = listOf(OverlapUi(id = 2, start = LocalTime(21, 0), end = LocalTime(23, 0), date = null)),
                hasChanges = true,
            ),
            onEvent = {},
        )
    }
}

@Preview
@Composable
private fun EntryEditorNotFoundPreview() {
    BareMinimumTheme {
        EntryEditorScreen(uiState = EntryEditorUiState(isLoading = false, isNew = false, notFound = true), onEvent = {})
    }
}

@Preview
@Composable
private fun EntryEditorDiscardPreview() {
    BareMinimumTheme {
        EntryEditorScreen(uiState = EditState.copy(hasChanges = true, showDiscardDialog = true), onEvent = {})
    }
}
