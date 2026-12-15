package dev.ridill.bareminimum.feature.timer.impl.today

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.ridill.bareminimum.core.designsystem.component.ClockDurationText
import dev.ridill.bareminimum.core.designsystem.component.DurationText
import dev.ridill.bareminimum.core.designsystem.component.EntryRow
import dev.ridill.bareminimum.core.designsystem.component.ProgressMeter
import dev.ridill.bareminimum.core.designsystem.component.formatDuration
import dev.ridill.bareminimum.core.designsystem.component.speakDuration
import dev.ridill.bareminimum.core.designsystem.theme.BareMinimumTheme
import dev.ridill.bareminimum.core.designsystem.theme.pill
import dev.ridill.bareminimum.core.domain.calc.EntryRules
import dev.ridill.bareminimum.feature.timer.impl.generated.resources.Res
import dev.ridill.bareminimum.feature.timer.impl.generated.resources.today_clock_in
import dev.ridill.bareminimum.feature.timer.impl.generated.resources.today_clock_out
import dev.ridill.bareminimum.feature.timer.impl.generated.resources.today_entries_empty
import dev.ridill.bareminimum.feature.timer.impl.generated.resources.today_entries_title
import dev.ridill.bareminimum.feature.timer.impl.generated.resources.today_fix_end_time
import dev.ridill.bareminimum.feature.timer.impl.generated.resources.today_keep_running
import dev.ridill.bareminimum.feature.timer.impl.generated.resources.today_long_running
import dev.ridill.bareminimum.feature.timer.impl.generated.resources.today_meter_of_expected
import dev.ridill.bareminimum.feature.timer.impl.generated.resources.today_meter_today
import dev.ridill.bareminimum.feature.timer.impl.generated.resources.today_meter_week
import dev.ridill.bareminimum.feature.timer.impl.generated.resources.today_no_hours_today
import dev.ridill.bareminimum.feature.timer.impl.generated.resources.today_no_hours_week
import dev.ridill.bareminimum.feature.timer.impl.generated.resources.today_note_counter
import dev.ridill.bareminimum.feature.timer.impl.generated.resources.today_note_label
import dev.ridill.bareminimum.feature.timer.impl.generated.resources.today_over
import dev.ridill.bareminimum.feature.timer.impl.generated.resources.today_schedule_hint
import dev.ridill.bareminimum.feature.timer.impl.generated.resources.today_since_date
import dev.ridill.bareminimum.feature.timer.impl.generated.resources.today_since_yesterday
import dev.ridill.bareminimum.feature.timer.impl.generated.resources.today_status_off
import dev.ridill.bareminimum.feature.timer.impl.generated.resources.today_status_on
import dev.ridill.bareminimum.feature.timer.impl.generated.resources.today_target_met
import dev.ridill.bareminimum.feature.timer.impl.generated.resources.today_to_go
import kotlinx.datetime.LocalTime
import kotlinx.datetime.format
import kotlinx.datetime.format.char
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import androidx.compose.material3.Icon
import org.jetbrains.compose.resources.painterResource
import dev.ridill.bareminimum.feature.timer.impl.generated.resources.ic_add
import dev.ridill.bareminimum.feature.timer.impl.generated.resources.today_add_manually
import org.koin.compose.viewmodel.koinViewModel
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

/** Gets the ViewModel, collects its state and effects, and shows [TodayScreen]. */
@Composable
internal fun TodayRoute(
    onOpenEntry: (Long) -> Unit,
    onAddEntry: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: TodayViewModel = koinViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val currentOnOpenEntry by rememberUpdatedState(onOpenEntry)
    val currentOnAddEntry by rememberUpdatedState(onAddEntry)
    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                is TodayEffect.OpenEntry -> currentOnOpenEntry(effect.id)
                TodayEffect.AddEntry -> currentOnAddEntry()
            }
        }
    }
    TodayScreen(uiState = uiState, onEvent = viewModel::onEvent, modifier = modifier)
}

/** The Timer tab's start screen (spec "Today"). Stateless. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun TodayScreen(
    uiState: TodayUiState,
    onEvent: (TodayEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter,
    ) {
        if (uiState.isLoading) {
            LoadingIndicator(modifier = Modifier.align(Alignment.Center))
            return@Box
        }
        Column(
            modifier = Modifier
                .widthIn(max = MaxContentWidth)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            val running = uiState.running
            if (uiState.showLongRunningPrompt && running != null) {
                LongRunningBanner(
                    running = running,
                    onFix = { onEvent(TodayEvent.FixLongRunning) },
                    onKeep = { onEvent(TodayEvent.DismissLongRunning) },
                )
            }
            ClockCard(uiState = uiState, onEvent = onEvent)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                MeterCard(
                    title = stringResource(Res.string.today_meter_today),
                    worked = uiState.todayWorked,
                    expected = uiState.todayExpected,
                    noHours = Res.string.today_no_hours_today,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                )
                MeterCard(
                    title = stringResource(Res.string.today_meter_week),
                    worked = uiState.weekWorked,
                    expected = uiState.weekExpected,
                    noHours = Res.string.today_no_hours_week,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                )
            }
            TodayEntries(
                entries = uiState.todayEntries,
                onOpenEntry = { onEvent(TodayEvent.OpenEntry(it)) },
                onAddEntry = { onEvent(TodayEvent.AddEntry) },
            )
        }
    }
}

/** Status, worked today, the clock button, the first-launch hint and the note. */
@Composable
private fun ClockCard(
    uiState: TodayUiState,
    onEvent: (TodayEvent) -> Unit,
) {
    val running = uiState.running
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            StatusPill(running = running)
            // Recomputed every second while running, but not announced: only the status pill is a live region.
            ClockDurationText(
                duration = uiState.todayWorked,
                style = MaterialTheme.typography.displayLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            ClockButton(
                isRunning = running != null,
                enabled = !uiState.isBusy,
                onClick = { onEvent(if (running != null) TodayEvent.ClockOut else TodayEvent.ClockIn) },
            )
            if (uiState.showScheduleHint) {
                Text(
                    text = stringResource(Res.string.today_schedule_hint),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
            NoteField(
                note = uiState.note,
                onNoteChange = { onEvent(TodayEvent.NoteChanged(it)) },
            )
        }
    }
}

/** "Off the clock" or "On the clock since 09:02". Announced when it changes (clock in and out). */
@Composable
private fun StatusPill(running: RunningEntryUi?) {
    val text = if (running == null) {
        stringResource(Res.string.today_status_off)
    } else {
        stringResource(Res.string.today_status_on, sinceLabel(running))
    }
    Surface(
        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        shape = MaterialTheme.shapes.pill,
        color = if (running != null) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh
        },
        contentColor = if (running != null) {
            MaterialTheme.colorScheme.onPrimaryContainer
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .background(LocalContentColor.current, MaterialTheme.shapes.pill),
            )
            Spacer(Modifier.width(8.dp))
            Text(text = text, style = MaterialTheme.typography.labelLarge)
        }
    }
}

/** Clock in in the primary colour, clock out in the attention colour. */
@Composable
private fun ClockButton(
    isRunning: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp),
        colors = if (isRunning) {
            ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.error,
                contentColor = MaterialTheme.colorScheme.onError,
            )
        } else {
            ButtonDefaults.buttonColors()
        },
    ) {
        Text(
            text = stringResource(if (isRunning) Res.string.today_clock_out else Res.string.today_clock_in),
            style = MaterialTheme.typography.titleMedium,
        )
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
        label = { Text(stringResource(Res.string.today_note_label)) },
        singleLine = true,
        shape = MaterialTheme.shapes.extraSmall,
        supportingText = if (note.length >= NoteCounterFrom) {
            {
                Text(
                    stringResource(Res.string.today_note_counter, note.length, EntryRules.MAX_NOTE_LENGTH),
                )
            }
        } else {
            null
        },
    )
}

/** Worked vs expected for today or the week, with "2h 12m to go", "35m over" or "Target met". */
@Composable
private fun MeterCard(
    title: String,
    worked: Duration,
    expected: Duration,
    noHours: StringResource,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
    ) {
        Column(
            modifier = Modifier
                .padding(16.dp)
                .semantics(mergeDescendants = true) {},
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(verticalAlignment = Alignment.Bottom) {
                DurationText(
                    duration = worked,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                if (expected > Duration.ZERO) {
                    Spacer(Modifier.width(4.dp))
                    val spokenExpected = stringResource(Res.string.today_meter_of_expected, speakDuration(expected))
                    Text(
                        text = stringResource(Res.string.today_meter_of_expected, formatDuration(expected)),
                        modifier = Modifier.semantics { contentDescription = spokenExpected },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            ProgressMeter(worked = worked, expected = expected)
            Difference(worked = worked, expected = expected, noHours = noHours)
        }
    }
}

@Composable
private fun Difference(
    worked: Duration,
    expected: Duration,
    noHours: StringResource,
) {
    // Compared in whole minutes, as shown, so "0m to go" never appears.
    val workedMinutes = worked.inWholeMinutes
    val expectedMinutes = expected.inWholeMinutes
    val (text, spoken) = when {
        expected <= Duration.ZERO -> stringResource(noHours).let { it to it }
        workedMinutes < expectedMinutes -> {
            val left = expected - worked
            stringResource(Res.string.today_to_go, formatDuration(left)) to
                stringResource(Res.string.today_to_go, speakDuration(left))
        }
        workedMinutes > expectedMinutes -> {
            val over = worked - expected
            stringResource(Res.string.today_over, formatDuration(over)) to
                stringResource(Res.string.today_over, speakDuration(over))
        }
        else -> stringResource(Res.string.today_target_met).let { it to it }
    }
    Text(
        text = text,
        modifier = Modifier.semantics { contentDescription = spoken },
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurface,
    )
}

@Composable
private fun TodayEntries(
    entries: List<TodayEntryUi>,
    onOpenEntry: (Long) -> Unit,
    onAddEntry: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(Res.string.today_entries_title),
                modifier = Modifier
                    .weight(1f)
                    .semantics { heading() },
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            // "+ Add manually", as in the design's sessions header.
            TextButton(onClick = onAddEntry, modifier = Modifier.heightIn(min = 48.dp)) {
                Icon(
                    painter = painterResource(Res.drawable.ic_add),
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(4.dp))
                Text(stringResource(Res.string.today_add_manually))
            }
        }
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
        ) {
            if (entries.isEmpty()) {
                Text(
                    text = stringResource(Res.string.today_entries_empty),
                    modifier = Modifier.padding(20.dp),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            } else {
                Column {
                    entries.forEachIndexed { index, entry ->
                        if (index > 0) {
                            HorizontalDivider(
                                modifier = Modifier.padding(horizontal = 16.dp),
                                color = MaterialTheme.colorScheme.outlineVariant,
                            )
                        }
                        EntryRow(
                            start = entry.start.format(TimeFormat),
                            end = entry.end?.format(TimeFormat),
                            duration = entry.duration,
                            onClick = { onOpenEntry(entry.id) },
                            note = entry.note,
                            endsNextDay = entry.endsNextDay,
                            isEdited = entry.isEdited,
                        )
                    }
                }
            }
        }
    }
}

/** "Still clocked in since yesterday 18:40?" with Fix end time and Keep running. */
@Composable
private fun LongRunningBanner(
    running: RunningEntryUi,
    onFix: () -> Unit,
    onKeep: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.errorContainer,
        contentColor = MaterialTheme.colorScheme.onErrorContainer,
    ) {
        Column(modifier = Modifier.padding(start = 16.dp, top = 16.dp, end = 8.dp, bottom = 8.dp)) {
            Text(
                text = stringResource(Res.string.today_long_running, sinceLabel(running)),
                modifier = Modifier.padding(end = 8.dp),
                style = MaterialTheme.typography.bodyLarge,
            )
            Row(
                modifier = Modifier.align(Alignment.End),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                TextButton(onClick = onKeep) { Text(stringResource(Res.string.today_keep_running)) }
                TextButton(onClick = onFix) { Text(stringResource(Res.string.today_fix_end_time)) }
            }
        }
    }
}

/** `09:02`, `yesterday 18:40` or `2026-12-07 18:40`. */
@Composable
private fun sinceLabel(running: RunningEntryUi): String {
    val time = running.since.format(TimeFormat)
    return when (val day = running.sinceDay) {
        SinceDay.Today -> time
        SinceDay.Yesterday -> stringResource(Res.string.today_since_yesterday, time)
        is SinceDay.Earlier -> stringResource(Res.string.today_since_date, day.date.toString(), time)
    }
}

private val TimeFormat = LocalTime.Format {
    hour()
    char(':')
    minute()
}

private val MaxContentWidth = 600.dp

/** Show the note's character count once it gets close to the limit. */
private const val NoteCounterFrom = EntryRules.MAX_NOTE_LENGTH - 20

// Previews

private val PreviewEntries = listOf(
    TodayEntryUi(1, LocalTime(9, 2), LocalTime(12, 30), false, 3.hours + 28.minutes, "Planning", false),
    TodayEntryUi(2, LocalTime(13, 10), null, false, 2.hours + 20.minutes, "Code review", false),
)

private val RunningState = TodayUiState(
    isLoading = false,
    running = RunningEntryUi(2, LocalTime(13, 10), SinceDay.Today),
    todayWorked = 5.hours + 48.minutes + 12.seconds,
    todayExpected = 7.hours + 30.minutes,
    weekWorked = 21.hours + 5.minutes,
    weekExpected = 37.hours + 30.minutes,
    todayEntries = PreviewEntries,
    note = "Code review",
)

@Preview
@Composable
private fun TodayScreenLoadingPreview() {
    BareMinimumTheme { TodayScreen(uiState = TodayUiState(), onEvent = {}) }
}

@Preview
@Composable
private fun TodayScreenFirstLaunchPreview() {
    BareMinimumTheme {
        TodayScreen(
            uiState = TodayUiState(
                isLoading = false,
                todayExpected = 7.hours + 30.minutes,
                weekExpected = 37.hours + 30.minutes,
                showScheduleHint = true,
            ),
            onEvent = {},
        )
    }
}

@Preview
@Composable
private fun TodayScreenRunningPreview() {
    BareMinimumTheme { TodayScreen(uiState = RunningState, onEvent = {}) }
}

@Preview
@Composable
private fun TodayScreenRunningDarkPreview() {
    BareMinimumTheme(darkTheme = true) { TodayScreen(uiState = RunningState, onEvent = {}) }
}

@Preview
@Composable
private fun TodayScreenOvertimePreview() {
    BareMinimumTheme {
        TodayScreen(
            uiState = RunningState.copy(
                running = null,
                todayWorked = 8.hours + 5.minutes,
                weekWorked = 38.hours,
                todayEntries = listOf(
                    PreviewEntries[0],
                    PreviewEntries[1].copy(end = LocalTime(17, 47), duration = 4.hours + 37.minutes, isEdited = true),
                ),
                note = "",
            ),
            onEvent = {},
        )
    }
}

@Preview
@Composable
private fun TodayScreenDayOffPreview() {
    BareMinimumTheme {
        TodayScreen(
            uiState = TodayUiState(
                isLoading = false,
                weekWorked = 37.hours + 30.minutes,
                weekExpected = 37.hours + 30.minutes,
            ),
            onEvent = {},
        )
    }
}

@Preview
@Composable
private fun TodayScreenLongRunningPreview() {
    BareMinimumTheme {
        TodayScreen(
            uiState = RunningState.copy(
                running = RunningEntryUi(3, LocalTime(18, 40), SinceDay.Yesterday),
                todayWorked = Duration.ZERO,
                todayEntries = emptyList(),
                showLongRunningPrompt = true,
                note = "",
            ),
            onEvent = {},
        )
    }
}

