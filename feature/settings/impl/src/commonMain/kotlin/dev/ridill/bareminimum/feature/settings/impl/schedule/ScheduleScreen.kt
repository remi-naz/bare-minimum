package dev.ridill.bareminimum.feature.settings.impl.schedule

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import dev.ridill.bareminimum.core.designsystem.component.DurationText
import dev.ridill.bareminimum.core.designsystem.component.formatDuration
import dev.ridill.bareminimum.core.designsystem.component.speakDuration
import dev.ridill.bareminimum.core.designsystem.theme.BareMinimumTheme
import dev.ridill.bareminimum.core.domain.calc.WorkDayProblem
import dev.ridill.bareminimum.feature.settings.impl.generated.resources.Res
import dev.ridill.bareminimum.feature.settings.impl.generated.resources.ic_arrow_back
import dev.ridill.bareminimum.feature.settings.impl.generated.resources.schedule_back
import dev.ridill.bareminimum.feature.settings.impl.generated.resources.schedule_break
import dev.ridill.bareminimum.feature.settings.impl.generated.resources.schedule_break_suffix
import dev.ridill.bareminimum.feature.settings.impl.generated.resources.schedule_copy_monday
import dev.ridill.bareminimum.feature.settings.impl.generated.resources.schedule_day_off
import dev.ridill.bareminimum.feature.settings.impl.generated.resources.schedule_discard
import dev.ridill.bareminimum.feature.settings.impl.generated.resources.schedule_discard_text
import dev.ridill.bareminimum.feature.settings.impl.generated.resources.schedule_discard_title
import dev.ridill.bareminimum.feature.settings.impl.generated.resources.schedule_end
import dev.ridill.bareminimum.feature.settings.impl.generated.resources.schedule_error_break_too_long
import dev.ridill.bareminimum.feature.settings.impl.generated.resources.schedule_error_end_before_start
import dev.ridill.bareminimum.feature.settings.impl.generated.resources.schedule_error_negative_break
import dev.ridill.bareminimum.feature.settings.impl.generated.resources.schedule_footnote
import dev.ridill.bareminimum.feature.settings.impl.generated.resources.schedule_keep_editing
import dev.ridill.bareminimum.feature.settings.impl.generated.resources.schedule_save
import dev.ridill.bareminimum.feature.settings.impl.generated.resources.schedule_save_failed
import dev.ridill.bareminimum.feature.settings.impl.generated.resources.schedule_start
import dev.ridill.bareminimum.feature.settings.impl.generated.resources.schedule_time_cancel
import dev.ridill.bareminimum.feature.settings.impl.generated.resources.schedule_time_ok
import dev.ridill.bareminimum.feature.settings.impl.generated.resources.schedule_title
import dev.ridill.bareminimum.feature.settings.impl.generated.resources.schedule_total
import dev.ridill.bareminimum.feature.settings.impl.ui.TimeFormat
import dev.ridill.bareminimum.feature.settings.impl.ui.dayName
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalTime
import kotlinx.datetime.format
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

/** Gets the ViewModel and wires its effects. [onClose] leaves the editor. */
@Composable
internal fun ScheduleEditorRoute(
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ScheduleViewModel = koinViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val currentOnClose by rememberUpdatedState(onClose)
    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                ScheduleEffect.Close -> currentOnClose()
                ScheduleEffect.SaveFailed ->
                    snackbarHostState.showSnackbar(getString(Res.string.schedule_save_failed))
            }
        }
    }
    // System back asks before dropping unsaved changes, like the back arrow.
    NavigationBackHandler(
        state = rememberNavigationEventState(NavigationEventInfo.None),
        isBackEnabled = uiState.hasChanges,
        onBackCompleted = { viewModel.onEvent(ScheduleEvent.Back) },
    )
    ScheduleScreen(
        uiState = uiState,
        onEvent = viewModel::onEvent,
        snackbarHostState = snackbarHostState,
        modifier = modifier,
    )
}

/** Expected hours per weekday (spec "Schedule"). Stateless apart from the open time picker. */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun ScheduleScreen(
    uiState: ScheduleUiState,
    onEvent: (ScheduleEvent) -> Unit,
    modifier: Modifier = Modifier,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
) {
    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text(stringResource(Res.string.schedule_title)) },
                navigationIcon = {
                    IconButton(onClick = { onEvent(ScheduleEvent.Back) }) {
                        Icon(
                            painter = painterResource(Res.drawable.ic_arrow_back),
                            contentDescription = stringResource(Res.string.schedule_back),
                        )
                    }
                },
                actions = {
                    TextButton(
                        onClick = { onEvent(ScheduleEvent.Save) },
                        enabled = uiState.canSave,
                    ) {
                        Text(stringResource(Res.string.schedule_save), style = MaterialTheme.typography.titleMedium)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                ),
            )
        },
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentAlignment = Alignment.TopCenter,
        ) {
            if (uiState.isLoading) {
                LoadingIndicator(modifier = Modifier.align(Alignment.Center))
                return@Box
            }
            ScheduleContent(uiState = uiState, onEvent = onEvent)
        }
    }

    if (uiState.showDiscardDialog) {
        AlertDialog(
            onDismissRequest = { onEvent(ScheduleEvent.DismissDiscard) },
            title = { Text(stringResource(Res.string.schedule_discard_title)) },
            text = { Text(stringResource(Res.string.schedule_discard_text)) },
            confirmButton = {
                TextButton(onClick = { onEvent(ScheduleEvent.ConfirmDiscard) }) {
                    Text(stringResource(Res.string.schedule_discard))
                }
            },
            dismissButton = {
                TextButton(onClick = { onEvent(ScheduleEvent.DismissDiscard) }) {
                    Text(stringResource(Res.string.schedule_keep_editing))
                }
            },
        )
    }
}

/** Which time a picker is open for. Transient UI state, not kept in the ViewModel. */
private data class TimeTarget(val day: DayOfWeek, val isStart: Boolean)

@Composable
private fun ScheduleContent(
    uiState: ScheduleUiState,
    onEvent: (ScheduleEvent) -> Unit,
) {
    var picking by remember { mutableStateOf<TimeTarget?>(null) }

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
                uiState.days.forEachIndexed { index, day ->
                    if (index > 0) {
                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            color = MaterialTheme.colorScheme.outlineVariant,
                        )
                    }
                    DayRow(
                        day = day,
                        onEvent = onEvent,
                        onPickStart = { picking = TimeTarget(day.dayOfWeek, isStart = true) },
                        onPickEnd = { picking = TimeTarget(day.dayOfWeek, isStart = false) },
                    )
                }
            }
        }
        WeekTotal(total = uiState.weekTotal)
        OutlinedButton(
            onClick = { onEvent(ScheduleEvent.CopyMondayToWeekdays) },
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp),
        ) {
            Text(stringResource(Res.string.schedule_copy_monday))
        }
        Text(
            text = stringResource(Res.string.schedule_footnote),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }

    val target = picking
    val targetDay = target?.let { t -> uiState.days.firstOrNull { it.dayOfWeek == t.day } }
    if (target != null && targetDay != null) {
        TimePickerDialog(
            title = stringResource(if (target.isStart) Res.string.schedule_start else Res.string.schedule_end),
            initial = if (target.isStart) targetDay.start else targetDay.end,
            onConfirm = { time ->
                onEvent(
                    if (target.isStart) {
                        ScheduleEvent.SetStart(target.day, time)
                    } else {
                        ScheduleEvent.SetEnd(target.day, time)
                    },
                )
                picking = null
            },
            onDismiss = { picking = null },
        )
    }
}

/** Weekday name, its expected hours and the working switch, then start, end and break. */
@Composable
private fun DayRow(
    day: ScheduleDayUi,
    onEvent: (ScheduleEvent) -> Unit,
    onPickStart: () -> Unit,
    onPickEnd: () -> Unit,
) {
    Column(modifier = Modifier.padding(vertical = 4.dp)) {
        // The whole header toggles the day, so the touch target is the full row.
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .toggleable(
                    value = day.isWorking,
                    role = Role.Switch,
                    onValueChange = { onEvent(ScheduleEvent.SetWorking(day.dayOfWeek, it)) },
                )
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = dayName(day.dayOfWeek),
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            if (day.isWorking) {
                DurationText(
                    duration = day.expected,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                Text(
                    text = stringResource(Res.string.schedule_day_off),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Switch(checked = day.isWorking, onCheckedChange = null)
        }
        if (day.showTimes) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.Bottom,
            ) {
                TimeField(
                    label = stringResource(Res.string.schedule_start),
                    time = day.start,
                    isError = WorkDayProblem.EndNotAfterStart in day.problems,
                    onClick = onPickStart,
                    modifier = Modifier.weight(1f),
                )
                TimeField(
                    label = stringResource(Res.string.schedule_end),
                    time = day.end,
                    isError = WorkDayProblem.EndNotAfterStart in day.problems,
                    onClick = onPickEnd,
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = day.breakText,
                    onValueChange = { onEvent(ScheduleEvent.SetBreak(day.dayOfWeek, it)) },
                    modifier = Modifier.weight(1f),
                    label = { Text(stringResource(Res.string.schedule_break)) },
                    suffix = { Text(stringResource(Res.string.schedule_break_suffix)) },
                    isError = WorkDayProblem.BreakTooLong in day.problems ||
                        WorkDayProblem.NegativeBreak in day.problems,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = MaterialTheme.shapes.extraSmall,
                )
            }
            day.problems.forEach { problem ->
                Text(
                    text = stringResource(problem.message()),
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 8.dp),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }
        }
    }
}

private fun WorkDayProblem.message() = when (this) {
    WorkDayProblem.EndNotAfterStart -> Res.string.schedule_error_end_before_start
    WorkDayProblem.BreakTooLong -> Res.string.schedule_error_break_too_long
    WorkDayProblem.NegativeBreak -> Res.string.schedule_error_negative_break
}

/** A time that opens a picker when tapped. Shaped like the outlined text field beside it. */
@Composable
private fun TimeField(
    label: String,
    time: LocalTime,
    isError: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        modifier = modifier.heightIn(min = 56.dp),
        shape = MaterialTheme.shapes.extraSmall,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(
            width = 1.dp,
            color = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.outline,
        ),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = time.format(TimeFormat),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@Composable
private fun WeekTotal(total: Duration) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
    ) {
        val label = stringResource(Res.string.schedule_total)
        val spoken = "$label, ${speakDuration(total)}"
        Row(
            modifier = Modifier
                .padding(horizontal = 16.dp, vertical = 16.dp)
                .semantics(mergeDescendants = true) { contentDescription = spoken },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label,
                modifier = Modifier
                    .weight(1f)
                    .semantics { heading() },
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = formatDuration(total),
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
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
                Text(stringResource(Res.string.schedule_time_ok))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(Res.string.schedule_time_cancel)) }
        },
    )
}

private val MaxContentWidth = 600.dp

// Previews

private fun previewDay(
    day: DayOfWeek,
    isWorking: Boolean = true,
    start: LocalTime = LocalTime(9, 0),
    end: LocalTime = LocalTime(17, 0),
    breakText: String = "30",
    expected: Duration = if (isWorking) 7.hours + 30.minutes else Duration.ZERO,
    problems: List<WorkDayProblem> = emptyList(),
) = ScheduleDayUi(day, isWorking, start, end, breakText, expected, problems)

private val DefaultState = ScheduleUiState(
    isLoading = false,
    days = DayOfWeek.entries.map { day ->
        previewDay(day, isWorking = day != DayOfWeek.SATURDAY && day != DayOfWeek.SUNDAY)
    },
    weekTotal = 37.hours + 30.minutes,
)

private val EditedState = DefaultState.copy(
    days = DefaultState.days.map { day ->
        when (day.dayOfWeek) {
            DayOfWeek.FRIDAY -> previewDay(
                DayOfWeek.FRIDAY,
                end = LocalTime(13, 0),
                breakText = "0",
                expected = 4.hours,
            )
            DayOfWeek.WEDNESDAY -> previewDay(
                DayOfWeek.WEDNESDAY,
                start = LocalTime(18, 0),
                expected = Duration.ZERO,
                problems = listOf(WorkDayProblem.EndNotAfterStart),
            )
            else -> day
        }
    },
    weekTotal = 26.hours + 30.minutes,
    hasChanges = true,
)

@Preview
@Composable
private fun ScheduleScreenLoadingPreview() {
    BareMinimumTheme { ScheduleScreen(uiState = ScheduleUiState(), onEvent = {}) }
}

@Preview
@Composable
private fun ScheduleScreenDefaultPreview() {
    BareMinimumTheme { ScheduleScreen(uiState = DefaultState, onEvent = {}) }
}

@Preview
@Composable
private fun ScheduleScreenEditedPreview() {
    BareMinimumTheme { ScheduleScreen(uiState = EditedState, onEvent = {}) }
}

@Preview
@Composable
private fun ScheduleScreenDarkPreview() {
    BareMinimumTheme(darkTheme = true) { ScheduleScreen(uiState = DefaultState, onEvent = {}) }
}

@Preview
@Composable
private fun ScheduleScreenDiscardPreview() {
    BareMinimumTheme { ScheduleScreen(uiState = EditedState.copy(showDiscardDialog = true), onEvent = {}) }
}
