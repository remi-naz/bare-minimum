package dev.ridill.bareminimum.feature.settings.impl.schedule

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import dev.ridill.bareminimum.core.designsystem.component.TabularFigures
import dev.ridill.bareminimum.core.designsystem.component.formatDuration
import dev.ridill.bareminimum.core.designsystem.component.speakDuration
import dev.ridill.bareminimum.core.designsystem.preview.BooleanPreviewParameterProvider
import dev.ridill.bareminimum.core.designsystem.theme.BareMinimumTheme
import dev.ridill.bareminimum.core.designsystem.theme.pill
import dev.ridill.bareminimum.core.designsystem.theme.spacing
import dev.ridill.bareminimum.core.domain.calc.WorkDayProblem
import dev.ridill.bareminimum.feature.settings.impl.generated.resources.Res
import dev.ridill.bareminimum.feature.settings.impl.generated.resources.ic_arrow_back
import dev.ridill.bareminimum.feature.settings.impl.generated.resources.ic_calendar_today
import dev.ridill.bareminimum.feature.settings.impl.generated.resources.schedule_back
import dev.ridill.bareminimum.feature.settings.impl.generated.resources.schedule_break
import dev.ridill.bareminimum.feature.settings.impl.generated.resources.schedule_break_suffix
import dev.ridill.bareminimum.feature.settings.impl.generated.resources.schedule_copy_confirm
import dev.ridill.bareminimum.feature.settings.impl.generated.resources.schedule_copy_days_group
import dev.ridill.bareminimum.feature.settings.impl.generated.resources.schedule_copy_summary
import dev.ridill.bareminimum.feature.settings.impl.generated.resources.schedule_copy_summary_no_break
import dev.ridill.bareminimum.feature.settings.impl.generated.resources.schedule_copy_title
import dev.ridill.bareminimum.feature.settings.impl.generated.resources.schedule_day_off
import dev.ridill.bareminimum.feature.settings.impl.generated.resources.schedule_effective_from
import dev.ridill.bareminimum.feature.settings.impl.generated.resources.schedule_effective_from_description
import dev.ridill.bareminimum.feature.settings.impl.generated.resources.schedule_error_break_too_long
import dev.ridill.bareminimum.feature.settings.impl.generated.resources.schedule_error_end_before_start
import dev.ridill.bareminimum.feature.settings.impl.generated.resources.schedule_error_negative_break
import dev.ridill.bareminimum.feature.settings.impl.generated.resources.schedule_expected_every_week
import dev.ridill.bareminimum.feature.settings.impl.generated.resources.schedule_legend_break
import dev.ridill.bareminimum.feature.settings.impl.generated.resources.schedule_legend_working
import dev.ridill.bareminimum.feature.settings.impl.generated.resources.schedule_save
import dev.ridill.bareminimum.feature.settings.impl.generated.resources.schedule_save_failed
import dev.ridill.bareminimum.feature.settings.impl.generated.resources.schedule_tap_hint
import dev.ridill.bareminimum.feature.settings.impl.generated.resources.schedule_time_cancel
import dev.ridill.bareminimum.feature.settings.impl.generated.resources.schedule_time_ok
import dev.ridill.bareminimum.feature.settings.impl.generated.resources.schedule_title
import dev.ridill.bareminimum.feature.settings.impl.generated.resources.schedule_week_total_description
import dev.ridill.bareminimum.feature.settings.impl.generated.resources.schedule_working_days
import dev.ridill.bareminimum.feature.settings.impl.generated.resources.schedule_working_days_group
import dev.ridill.bareminimum.feature.settings.impl.ui.TimeFormat
import dev.ridill.bareminimum.feature.settings.impl.ui.dayName
import dev.ridill.bareminimum.feature.settings.impl.ui.monthName
import dev.ridill.bareminimum.feature.settings.impl.ui.narrowDayName
import dev.ridill.bareminimum.feature.settings.impl.ui.shortDayName
import dev.ridill.bareminimum.feature.settings.impl.ui.shortMonthName
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.format
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes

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
        isBackEnabled = true,
        onBackCompleted = { viewModel.onEvent(ScheduleEvent.Back) },
    )
    ScheduleScreen(
        uiState = uiState,
        onEvent = viewModel::onEvent,
        snackbarHostState = snackbarHostState,
        modifier = modifier,
    )
}

/**
 * Expected hours per weekday (spec "Schedule"), as the design's week at a glance: a week card
 * with the total and working-day toggles, a timeline with one bar per day, and a sheet with the
 * tapped day's start, end and break. Stateless apart from the open time picker or break dialog.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun ScheduleScreen(
    uiState: ScheduleUiState,
    onEvent: (ScheduleEvent) -> Unit,
    modifier: Modifier = Modifier,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
) {
    val topAppBarScrollBehaviour = TopAppBarDefaults.pinnedScrollBehavior()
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
//                        enabled = uiState.canSave,
                        modifier = Modifier.padding(end = 8.dp),
                    ) {
                        Text(stringResource(Res.string.schedule_save))
                    }
                },
                scrollBehavior = topAppBarScrollBehaviour,
            )
        },
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .nestedScroll(topAppBarScrollBehaviour.nestedScrollConnection),
            contentAlignment = Alignment.TopCenter,
        ) {
            if (uiState.isLoading) {
                LoadingIndicator(modifier = Modifier.align(Alignment.Center))
                return@Box
            }
            ScheduleContent(uiState = uiState, onEvent = onEvent)
        }
    }

//    if (uiState.showDiscardDialog) {
//        AlertDialog(
//            onDismissRequest = { onEvent(ScheduleEvent.DismissDiscard) },
//            title = { Text(stringResource(Res.string.schedule_discard_title)) },
//            text = { Text(stringResource(Res.string.schedule_discard_text)) },
//            confirmButton = {
//                TextButton(onClick = { onEvent(ScheduleEvent.ConfirmDiscard) }) {
//                    Text(stringResource(Res.string.schedule_discard))
//                }
//            },
//            dismissButton = {
//                TextButton(onClick = { onEvent(ScheduleEvent.DismissDiscard) }) {
//                    Text(stringResource(Res.string.schedule_keep_editing))
//                }
//            },
//        )
//    }
}

/** Which value of the open day is being edited in a dialog. Transient UI state, not kept in the ViewModel. */
private enum class DayField { Start, End, Break }

@Composable
private fun ScheduleContent(
    uiState: ScheduleUiState,
    onEvent: (ScheduleEvent) -> Unit,
) {
    Column(
        modifier = Modifier
            .widthIn(max = MaxContentWidth)
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(
                horizontal = MaterialTheme.spacing.screenPadding,
                vertical = MaterialTheme.spacing.screenVerticalPadding
            ),
        verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.sectionGap),
    ) {
        WeekCard(
            effectiveFromDate = uiState.effectiveFrom,
            weeklyTotalDuration = uiState.weekTotal,
            workingDays = uiState.workingDaySelection,
            onWorkingDayToggle = { day, checked ->
                onEvent(
                    ScheduleEvent.OnWorkingDayToggle(day, checked)
                )
            },
            modifier = Modifier
                .fillMaxWidth()
        )

        TimelineCard(
            workingDaySelection = uiState.workingDaySelection,
            dayTimings = uiState.dayTiming,
            range = uiState.dayTimingRange,
        )
        Text(
            text = stringResource(Res.string.schedule_tap_hint),
            modifier = Modifier
                .fillMaxWidth(),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }

//    val selected = uiState.selected
//    if (selected != null) {
//        var editing by remember(selected.dayOfWeek) { mutableStateOf<DayField?>(null) }
//        ModalBottomSheet(
//            onDismissRequest = { onEvent(ScheduleEvent.DismissDay) },
//            sheetState = rememberBottomSheetState(
//                initialValue = SheetValue.Hidden,
//                enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
//            ),
//            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
//        ) {
//            DaySheetContent(
//                day = selected,
//                onEdit = { editing = it },
//                onCopy = { onEvent(ScheduleEvent.OpenCopy(selected.dayOfWeek)) },
//            )
//        }

//        when (editing) {
//            DayField.Start, DayField.End -> {
//                val isStart = editing == DayField.Start
//                TimePickerDialog(
//                    title = stringResource(if (isStart) Res.string.schedule_start else Res.string.schedule_end),
//                    initial = if (isStart) selected.start else selected.end,
//                    onConfirm = { time ->
//                        onEvent(
//                            if (isStart) {
//                                ScheduleEvent.SetStart(selected.dayOfWeek, time)
//                            } else {
//                                ScheduleEvent.SetEnd(selected.dayOfWeek, time)
//                            },
//                        )
//                        editing = null
//                    },
//                    onDismiss = { editing = null },
//                )
//            }
//
//            DayField.Break -> BreakDialog(
//                initial = selected.breakText,
//                onConfirm = { text ->
//                    onEvent(ScheduleEvent.SetBreak(selected.dayOfWeek, text))
//                    editing = null
//                },
//                onDismiss = { editing = null },
//            )
//
//            null -> Unit
//        }
//    }

//    uiState.copyDialog?.let { dialog -> CopyDaysDialog(dialog = dialog, onEvent = onEvent) }
}

/** The week's expected total, the working-day count and toggles, and when the changes apply. */
@Composable
private fun WeekCard(
    effectiveFromDate: LocalDate?,
    weeklyTotalDuration: Duration,
    workingDays: Set<DayOfWeek>,
    onWorkingDayToggle: (DayOfWeek, Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary,
    ) {
        Column(
            modifier = Modifier
                .padding(start = 20.dp, end = 16.dp, top = 16.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(Res.string.schedule_expected_every_week),
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.bodyMedium,
                )
                effectiveFromDate?.let { EffectiveFromChip(date = it) }
            }
            val totalDescription =
                stringResource(
                    Res.string.schedule_week_total_description,
                    speakDuration(weeklyTotalDuration)
                )
            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = formatDuration(weeklyTotalDuration),
                    modifier = Modifier.clearAndSetSemantics {
                        contentDescription = totalDescription
                    },
                    style = MaterialTheme.typography.displayMedium.merge(TabularFigures)
                        .copy(fontWeight = FontWeight.Light),
                )
                Text(
                    text = pluralStringResource(
                        Res.plurals.schedule_working_days,
                        workingDays.size,
                        workingDays.size,
                    ),
                    modifier = Modifier.padding(bottom = 8.dp),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            WorkingDayToggles(
                workingDays = workingDays,
                onDayToggle = onWorkingDayToggle,
                modifier = Modifier
                    .fillMaxWidth()
            )
        }
    }
}

/** "From Mon 14 Dec": the first day the edited schedule counts for. Not interactive. */
@Composable
private fun EffectiveFromChip(date: LocalDate) {
    val description = stringResource(
        Res.string.schedule_effective_from_description,
        dayName(date.dayOfWeek),
        date.day,
        monthName(date.month),
    )
    Surface(
        modifier = Modifier.clearAndSetSemantics { contentDescription = description },
        shape = MaterialTheme.shapes.pill,
        color = MaterialTheme.colorScheme.onPrimary,
        contentColor = MaterialTheme.colorScheme.primary,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                painter = painterResource(Res.drawable.ic_calendar_today),
                contentDescription = null,
                modifier = Modifier.size(14.dp),
            )
            Text(
                text = stringResource(
                    Res.string.schedule_effective_from,
                    shortDayName(date.dayOfWeek),
                    date.day,
                    shortMonthName(date.month),
                ),
                style = MaterialTheme.typography.labelLarge,
            )
        }
    }
}

/** A connected button group, M to S from the week start, that switches days on and off. */
@Composable
private fun WorkingDayToggles(
    workingDays: Set<DayOfWeek>,
    onDayToggle: (DayOfWeek, Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val allDays = remember { DayOfWeek.entries }
    val groupLabel = stringResource(Res.string.schedule_working_days_group)
    Row(
        modifier = modifier
            .semantics { contentDescription = groupLabel },
        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
    ) {
        allDays.forEach { day ->
            val isChecked = day in workingDays
            val selectedIndex = workingDays.indexOf(day)
            val dayName = dayName(day)
            ToggleButton(
                checked = day in workingDays,
                onCheckedChange = { onDayToggle(day, it) },
                modifier = Modifier
                    .weight(1f)
                    .semantics { contentDescription = dayName },
                shapes = connectedShapes(
                    checked = isChecked,
                    selectedIndex = selectedIndex,
                    selectionSize = workingDays.size
                ),
                colors = ToggleButtonDefaults.colors(
                    containerColor = Color.Transparent,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    checkedContainerColor = MaterialTheme.colorScheme.onPrimary,
                    checkedContentColor = MaterialTheme.colorScheme.primary,
                ),
                border = if (isChecked) null else BorderStroke(
                    1.5.dp,
                    MaterialTheme.colorScheme.onPrimary.copy(alpha = OffDayBorderAlpha)
                ),
                contentPadding = PaddingValues(0.dp),
            ) {
                Text(
                    text = narrowDayName(day),
                    modifier = Modifier.clearAndSetSemantics {},
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                )
            }
        }
    }
}

@PreviewLightDark
@Composable
private fun PreviewWorkingDayToggles() {
    BareMinimumTheme {
        WorkingDayToggles(
            workingDays = setOf(
                DayOfWeek.MONDAY,
                DayOfWeek.TUESDAY,
                DayOfWeek.WEDNESDAY,
                DayOfWeek.THURSDAY,
                DayOfWeek.FRIDAY,
            ),
            onDayToggle = { _, _ -> },
            modifier = Modifier
                .fillMaxWidth()
        )
    }
}

@Composable
private fun connectedShapes(
    checked: Boolean,
    selectedIndex: Int,
    selectionSize: Int
) = when {
    !checked -> ButtonGroupDefaults.connectedMiddleButtonShapes()
    selectedIndex == 0 -> ButtonGroupDefaults.connectedLeadingButtonShapes(
        checkedShape = ButtonGroupDefaults.connectedLeadingButtonShape
    )

    selectedIndex == selectionSize - 1 -> ButtonGroupDefaults.connectedTrailingButtonShapes(
        checkedShape = ButtonGroupDefaults.connectedTrailingButtonShape
    )

    else -> ButtonGroupDefaults.connectedMiddleButtonShapes(
        checkedShape = MaterialTheme.shapes.extraSmall
    )
}

/** One bar per day on a shared hour scale, with the day's expected time. Tapping a day opens its sheet. */
@Composable
private fun TimelineCard(
    workingDaySelection: Set<DayOfWeek>,
    dayTimings: Map<DayOfWeek, DayTiming>,
    range: TimelineRange,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Row(modifier = Modifier.padding(horizontal = RowPadding)) {
                Spacer(Modifier.width(DayLabelWidth + RowGap))
//                HourLabels(range = uiState.timeline, modifier = Modifier.weight(1f))
                Spacer(Modifier.width(RowGap + TotalWidth))
            }
            dayTimings.forEach { [day, timing] ->
                TimelineRow(
                    day = day,
                    timing = timing,
                    range = range,
                    isWorking = day in workingDaySelection,
                    onClick = {},
                )
            }
            Legend(
                modifier = Modifier.padding(
                    start = RowPadding + DayLabelWidth + RowGap,
                    top = 6.dp
                )
            )
        }
    }
}

/** The hour labels above the timeline, each centred on its hour. */
@Composable
private fun HourLabels(range: TimelineRange, modifier: Modifier = Modifier) {
    val labels = range.labels
    Layout(
        modifier = modifier.clearAndSetSemantics {},
        content = {
            labels.forEach { hour ->
                Text(
                    text = hour.toString().padStart(2, '0'),
                    style = MaterialTheme.typography.labelSmall.merge(TabularFigures),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
    ) { measurables, constraints ->
        val placeables =
            measurables.map { it.measure(constraints.copy(minWidth = 0, minHeight = 0)) }
        val width = constraints.maxWidth
        val height = placeables.maxOfOrNull { it.height } ?: 0
        layout(width, height) {
            placeables.forEachIndexed { index, placeable ->
                val centre = width * index / (placeables.size - 1).coerceAtLeast(1)
                val x = (centre - placeable.width / 2).coerceIn(
                    0,
                    (width - placeable.width).coerceAtLeast(0)
                )
                placeable.place(x, 0)
            }
        }
    }
}

@Composable
private fun TimelineRow(
    day: DayOfWeek,
    timing: DayTiming,
    range: TimelineRange,
    isWorking: Boolean,
    onClick: () -> Unit,
) {
//    val name = dayName(day)
//    val description = when {
//        day.problems.isNotEmpty() -> stringResource(
//            Res.string.schedule_row_description_problem,
//            name
//        )
//
//        !day.isWorking -> stringResource(Res.string.schedule_row_description_off, name)
//        else -> stringResource(
//            Res.string.schedule_row_description,
//            name,
//            day.start.format(TimeFormat),
//            day.end.format(TimeFormat),
//            speakDuration(day.expected),
//        )
//    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(MaterialTheme.shapes.pill)
            .clickable(onClick = onClick)
//            .clearAndSetSemantics { contentDescription = description }
            .padding(horizontal = RowPadding),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(RowGap),
    ) {
        Text(
            text = shortDayName(day),
            modifier = Modifier.width(DayLabelWidth),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
        )
        DayTrack(
            startTime = timing.start,
            endTime = timing.end,
            breakDuration = timing.breakDuration,
            isWorking = isWorking,
            range = range,
            modifier = Modifier
                .weight(1f)
        )
//        Text(
//            text = when {
//                day.problems.isNotEmpty() -> stringResource(Res.string.schedule_check_hours)
//                day.isWorking -> formatDuration(day.expected)
//                else -> stringResource(Res.string.schedule_day_off)
//            },
//            modifier = Modifier.width(TotalWidth),
//            style = MaterialTheme.typography.bodyMedium.merge(TabularFigures).copy(
//                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
//            ),
//            color = when {
//                day.problems.isNotEmpty() -> MaterialTheme.colorScheme.error
//                day.isWorking -> MaterialTheme.colorScheme.onSurface
//                else -> MaterialTheme.colorScheme.onSurfaceVariant
//            },
//            textAlign = TextAlign.End,
//            maxLines = 1,
//        )
    }
}

/**
 * The day's track: a bar from start to end with a dot when there is a break, a dashed outline on
 * a day off, or an error outline while the times are invalid.
 */
@Composable
private fun DayTrack(
    startTime: LocalTime,
    endTime: LocalTime,
    breakDuration: Duration?,
    isWorking: Boolean,
    range: TimelineRange,
    modifier: Modifier = Modifier,
) {
    val shape = MaterialTheme.shapes.pill
    val indicatorColor = MaterialTheme.colorScheme.primary
    val breakColor = MaterialTheme.colorScheme.secondary
    val trackColor = MaterialTheme.colorScheme.surfaceContainerHigh
    val dayOffOutlineColor = MaterialTheme.colorScheme.outline

    val dayOffDrawModifier = Modifier
        .drawWithCache {
            val strokeWidth = 1.5.dp.toPx()
            val inset = strokeWidth / 2
            val dayOffTrackOutline = shape.createOutline(
                size = Size(size.width - strokeWidth, size.height - strokeWidth),
                layoutDirection = layoutDirection,
                density = this
            )

            val dashedPathEffect = PathEffect.dashPathEffect(
                floatArrayOf(
                    4.dp.toPx(),
                    3.dp.toPx()
                )
            )

            onDrawBehind {
                translate(inset, inset) {
                    drawOutline(
                        outline = dayOffTrackOutline,
                        color = dayOffOutlineColor,
                        style = Stroke(
                            width = strokeWidth,
                            pathEffect = dashedPathEffect,
                        )
                    )
                }
            }
        }


    val workingDayDrawModifier = Modifier
        .drawWithCache {
            val trackOutline = shape.createOutline(size, layoutDirection, this)
            val totalWidth = size.width

            val indicatorStartFraction = range.fractionOf(startTime)
            val indicatorEndFraction = range.fractionOf(endTime)
            val indicatorWidth = totalWidth * (indicatorEndFraction - indicatorStartFraction)
            val indicatorOutline = shape
                .createOutline(size.copy(width = indicatorWidth), layoutDirection, this)
            val indicatorX = totalWidth * indicatorStartFraction

            val breakFraction = if (breakDuration == null) 0f
            else breakDuration.inWholeMinutes.toFloat() / ((endTime.hour - startTime.hour) * 60f)
            val breakWidth = totalWidth * breakFraction
            val breakOutline = if (breakFraction <= 0f) null
            else shape.createOutline(
                size = Size(width = breakWidth, height = size.height / 2f),
                layoutDirection = layoutDirection,
                density = this
            )
            onDrawBehind {
                drawOutline(outline = trackOutline, color = trackColor)
                translate(left = indicatorX) {
                    drawOutline(outline = indicatorOutline, color = indicatorColor)
                }

                breakOutline?.let {
                    translate(
                        left = (indicatorX + (indicatorWidth / 2f) - (breakWidth / 2f)),
                        top = (size.height / 2f) - (size.height / 4f)
                    ) {
                        drawOutline(outline = it, color = breakColor)
                    }
                }
            }
        }

    Box(
        modifier = modifier
            .defaultMinSize(minHeight = TrackHeight)
            .then(if (isWorking) workingDayDrawModifier else dayOffDrawModifier)
    )
}

@PreviewLightDark
@Composable
private fun PreviewDayTrack(
    @PreviewParameter(BooleanPreviewParameterProvider::class) isWorking: Boolean
) {
    BareMinimumTheme {
        Surface {
            DayTrack(
                startTime = LocalTime(9, 0),
                endTime = LocalTime(17, 0),
                breakDuration = 30.minutes,
                isWorking = isWorking,
                range = TimelineRange(6, 22),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(8.dp)
            )
        }
    }
}

@Composable
private fun BreakDot(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(8.dp)
            .background(MaterialTheme.colorScheme.tertiaryFixedDim, MaterialTheme.shapes.pill),
    )
}

/** A dashed outline with fully round ends, for a day off. */
private fun Modifier.dashedPill(color: Color): Modifier = drawBehind {
    val strokeWidth = 1.5.dp.toPx()
    val inset = strokeWidth / 2
    drawRoundRect(
        color = color,
        topLeft = Offset(inset, inset),
        size = Size(size.width - strokeWidth, size.height - strokeWidth),
        cornerRadius = CornerRadius(size.height / 2),
        style = Stroke(
            width = strokeWidth,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 3.dp.toPx())),
        ),
    )
}

/** Working, Break and Day off swatches under the timeline. */
@Composable
private fun Legend(modifier: Modifier = Modifier) {
    val swatch = Modifier.size(width = 14.dp, height = 8.dp)
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        LegendItem(label = stringResource(Res.string.schedule_legend_working)) {
            Box(swatch.background(MaterialTheme.colorScheme.primary, MaterialTheme.shapes.pill))
        }
        LegendItem(label = stringResource(Res.string.schedule_legend_break)) { BreakDot() }
        LegendItem(label = stringResource(Res.string.schedule_day_off)) {
            Box(swatch.dashedPill(MaterialTheme.colorScheme.outlineVariant))
        }
    }
}

@Composable
private fun LegendItem(label: String, swatch: @Composable () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        swatch()
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** The tapped day: its name and expected time, Start, End and Break tiles, problems and Copy to. */
@Composable
private fun DaySheetContent(
    day: DayTiming,
    onEdit: (DayField) -> Unit,
    onCopy: () -> Unit,
) {
//    Column(
//        modifier = Modifier
//            .fillMaxWidth()
//            .padding(start = 20.dp, end = 20.dp, bottom = 24.dp),
//        verticalArrangement = Arrangement.spacedBy(14.dp),
//    ) {
//        Row(verticalAlignment = Alignment.CenterVertically) {
//            Text(
//                text = dayName(day.dayOfWeek),
//                modifier = Modifier.weight(1f),
//                style = MaterialTheme.typography.titleLarge,
//                color = MaterialTheme.colorScheme.onSurface,
//            )
//            if (day.isWorking && day.problems.isEmpty()) {
//                val spoken =
//                    stringResource(Res.string.schedule_day_expected, speakDuration(day.expected))
//                Text(
//                    text = stringResource(
//                        Res.string.schedule_day_expected,
//                        formatDuration(day.expected)
//                    ),
//                    modifier = Modifier.clearAndSetSemantics { contentDescription = spoken },
//                    style = MaterialTheme.typography.bodyMedium.merge(TabularFigures),
//                    color = MaterialTheme.colorScheme.onSurfaceVariant,
//                )
//            } else if (!day.isWorking) {
//                Text(
//                    text = stringResource(Res.string.schedule_day_off),
//                    style = MaterialTheme.typography.bodyMedium,
//                    color = MaterialTheme.colorScheme.onSurfaceVariant,
//                )
//            }
//        }
//
//        val timeError = WorkDayProblem.EndNotAfterStart in day.problems
//        val breakError = WorkDayProblem.BreakTooLong in day.problems ||
//                WorkDayProblem.NegativeBreak in day.problems
//        val noTime = stringResource(Res.string.schedule_no_time)
//        val shapes = MaterialTheme.shapes
//        Row(horizontalArrangement = Arrangement.spacedBy(TileGap)) {
//            ValueTile(
//                label = stringResource(Res.string.schedule_start),
//                value = if (day.showTimes) day.start.format(TimeFormat) else noTime,
//                enabled = day.showTimes,
//                isError = timeError,
//                shape = shapes.large.copy(
//                    topEnd = shapes.extraSmall.topEnd,
//                    bottomEnd = shapes.extraSmall.bottomEnd
//                ),
//                containerColor = MaterialTheme.colorScheme.primaryContainer,
//                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
//                onClick = { onEdit(DayField.Start) },
//                modifier = Modifier.weight(1f),
//            )
//            ValueTile(
//                label = stringResource(Res.string.schedule_end),
//                value = if (day.showTimes) day.end.format(TimeFormat) else noTime,
//                enabled = day.showTimes,
//                isError = timeError,
//                shape = shapes.extraSmall,
//                containerColor = MaterialTheme.colorScheme.primaryContainer,
//                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
//                onClick = { onEdit(DayField.End) },
//                modifier = Modifier.weight(1f),
//            )
//            ValueTile(
//                label = stringResource(Res.string.schedule_break),
//                value = when {
//                    !day.showTimes -> noTime
//                    day.breakMinutes > 0 -> formatDuration(day.breakMinutes.minutes)
//                    else -> stringResource(Res.string.schedule_break_none)
//                },
//                enabled = day.showTimes,
//                isError = breakError,
//                shape = shapes.large.copy(
//                    topStart = shapes.extraSmall.topStart,
//                    bottomStart = shapes.extraSmall.bottomStart
//                ),
//                containerColor = MaterialTheme.colorScheme.tertiaryContainer,
//                contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
//                onClick = { onEdit(DayField.Break) },
//                modifier = Modifier.weight(1f),
//            )
//        }
//
//        day.problems.forEach { problem ->
//            Text(
//                text = stringResource(problem.message()),
//                style = MaterialTheme.typography.bodySmall,
//                color = MaterialTheme.colorScheme.error,
//            )
//        }
//
//        if (day.canCopy) {
//            OutlinedButton(onClick = onCopy) {
//                Icon(
//                    painter = painterResource(Res.drawable.ic_content_copy),
//                    contentDescription = null,
//                    modifier = Modifier.size(18.dp),
//                )
//                Spacer(Modifier.width(8.dp))
//                Text(stringResource(Res.string.schedule_copy_to))
//            }
//        }
//    }
}

private fun WorkDayProblem.message() = when (this) {
    WorkDayProblem.EndNotAfterStart -> Res.string.schedule_error_end_before_start
    WorkDayProblem.BreakTooLong -> Res.string.schedule_error_break_too_long
    WorkDayProblem.NegativeBreak -> Res.string.schedule_error_negative_break
}

/** A tonal tile with a small label over a large value. Tapping it opens the value's dialog. */
@Composable
private fun ValueTile(
    label: String,
    value: String,
    enabled: Boolean,
    isError: Boolean,
    shape: Shape,
    containerColor: Color,
    contentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.heightIn(min = 72.dp),
        shape = shape,
        color = containerColor,
        contentColor = contentColor,
        border = if (isError) BorderStroke(2.dp, MaterialTheme.colorScheme.error) else null,
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (isError) MaterialTheme.colorScheme.error else contentColor,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall.merge(TabularFigures)
                    .copy(fontWeight = FontWeight.SemiBold),
            )
        }
    }
}

/** Pick the days that get [CopyDialogUi.source]'s hours. Minimal: one row of day toggles, Cancel and Copy. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun CopyDaysDialog(
    dialog: CopyDialogUi,
    onEvent: (ScheduleEvent) -> Unit,
) {
    AlertDialog(
        onDismissRequest = { onEvent(ScheduleEvent.DismissCopy) },
        title = { Text(stringResource(Res.string.schedule_copy_title, dayName(dialog.source))) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                val start = dialog.start.format(TimeFormat)
                val end = dialog.end.format(TimeFormat)
                Text(
                    text = if (dialog.breakMinutes > 0) {
                        stringResource(
                            Res.string.schedule_copy_summary,
                            start,
                            end,
                            formatDuration(dialog.breakMinutes.minutes),
                        )
                    } else {
                        stringResource(Res.string.schedule_copy_summary_no_break, start, end)
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                val groupLabel = stringResource(Res.string.schedule_copy_days_group)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .semantics { contentDescription = groupLabel },
                    horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
                ) {
                    dialog.targets.forEachIndexed { index, day ->
                        val name = dayName(day)
                        ToggleButton(
                            checked = day in dialog.selected,
                            onCheckedChange = { onEvent(ScheduleEvent.SetCopyTarget(day, it)) },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .semantics { contentDescription = name },
                            shapes = connectedShapes(false, index, dialog.targets.size),
                            contentPadding = PaddingValues(0.dp),
                        ) {
                            Text(
                                text = shortDayName(day),
                                modifier = Modifier.clearAndSetSemantics {},
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onEvent(ScheduleEvent.ConfirmCopy) }, enabled = dialog.canCopy) {
                Text(stringResource(Res.string.schedule_copy_confirm))
            }
        },
        dismissButton = {
            TextButton(onClick = { onEvent(ScheduleEvent.DismissCopy) }) {
                Text(stringResource(Res.string.schedule_time_cancel))
            }
        },
    )
}

/** Break minutes: digits only, at most 3, empty counts as 0. */
@Composable
private fun BreakDialog(
    initial: String,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var text by remember { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.schedule_break)) },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { value ->
                    text = value.filter(Char::isDigit).take(MaxBreakDigits)
                },
                suffix = { Text(stringResource(Res.string.schedule_break_suffix)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                shape = MaterialTheme.shapes.extraSmall,
            )
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(text) }) { Text(stringResource(Res.string.schedule_time_ok)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(Res.string.schedule_time_cancel)) }
        },
    )
}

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
private val DayLabelWidth: Dp = 36.dp
private val TotalWidth: Dp = 60.dp
private val RowGap: Dp = 8.dp
private val RowPadding: Dp = 8.dp
private val TrackHeight: Dp = 28.dp
private val TileGap: Dp = 4.dp
private const val MaxBreakDigits = 3
private const val MinBarWeight = 0.001f
private const val OffDayBorderAlpha = 0.55f

// Previews

//private fun previewDay(
//    day: DayOfWeek,
//    isWorking: Boolean = true,
//    start: LocalTime = LocalTime(9, 0),
//    end: LocalTime = LocalTime(17, 0),
//    breakText: String = "30",
//    expected: Duration = if (isWorking) 7.hours + 30.minutes else Duration.ZERO,
//    problems: List<WorkDayProblem> = emptyList(),
//) = DayTiming(day, isWorking, start, end, breakText, expected, problems)

private val DefaultState = ScheduleUiState(
    isLoading = false,
//    days = DayOfWeek.entries.map { day ->
//        previewDay(day, isWorking = day != DayOfWeek.SATURDAY && day != DayOfWeek.SUNDAY)
//    },
    weekTotal = 37.hours + 30.minutes,
    effectiveFrom = LocalDate(2026, 12, 14),
)

//private val EditedState = DefaultState.copy(
//    days = DefaultState.days.map { day ->
//        when (day.dayOfWeek) {
//            DayOfWeek.FRIDAY -> previewDay(
//                DayOfWeek.FRIDAY,
//                end = LocalTime(13, 0),
//                breakText = "0",
//                expected = 4.hours,
//            )
//
//            DayOfWeek.WEDNESDAY -> previewDay(
//                DayOfWeek.WEDNESDAY,
//                start = LocalTime(18, 0),
//                expected = Duration.ZERO,
//                problems = listOf(WorkDayProblem.EndNotAfterStart),
//            )
//
//            else -> day
//        }
//    },
//    weekTotal = 26.hours + 30.minutes,
//    hasChanges = true,
//)

//@Preview
//@Composable
//private fun ScheduleScreenLoadingPreview() {
//    BareMinimumTheme { ScheduleScreen(uiState = ScheduleUiState(), onEvent = {}) }
//}
//
//@Preview
//@Composable
//private fun ScheduleScreenDefaultPreview() {
//    BareMinimumTheme { ScheduleScreen(uiState = DefaultState, onEvent = {}) }
//}
//
//@Preview
//@Composable
//private fun ScheduleScreenNoWorkingDaysPreview() {
//    BareMinimumTheme {
//        ScheduleScreen(
//            uiState = DefaultState.copy(
//                days = DefaultState.days.map {
//                    it.copy(
////                        isWorking = false,
//                        expected = Duration.ZERO
//                    )
//                },
//                weekTotal = Duration.ZERO,
//                hasChanges = true,
//            ),
//            onEvent = {},
//        )
//    }
//}
//
//@Preview
//@Composable
//private fun ScheduleScreenEditedPreview() {
////    BareMinimumTheme { ScheduleScreen(uiState = EditedState, onEvent = {}) }
//}
//
//@Preview
//@Composable
//private fun ScheduleScreenDaySelectedPreview() {
//    BareMinimumTheme {
//        ScheduleScreen(uiState = DefaultState.copy(selectedDay = DayOfWeek.WEDNESDAY), onEvent = {})
//    }
//}
//
//@Preview
//@Composable
//private fun ScheduleScreenProblemPreview() {
//    BareMinimumTheme {
////        ScheduleScreen(uiState = EditedState.copy(selectedDay = DayOfWeek.WEDNESDAY), onEvent = {})
//    }
//}
//
//@Preview
//@Composable
//private fun ScheduleScreenCopyPreview() {
//    BareMinimumTheme {
//        ScheduleScreen(
//            uiState = DefaultState.copy(
//                selectedDay = DayOfWeek.WEDNESDAY,
//                copyDialog = CopyDialogUi(
//                    source = DayOfWeek.WEDNESDAY,
//                    start = LocalTime(9, 0),
//                    end = LocalTime(17, 0),
//                    breakMinutes = 30,
//                    targets = DayOfWeek.entries - DayOfWeek.WEDNESDAY,
//                    selected = setOf(DayOfWeek.THURSDAY, DayOfWeek.FRIDAY),
//                ),
//            ),
//            onEvent = {},
//        )
//    }
//}
//
//@Preview
//@Composable
//private fun ScheduleScreenDarkPreview() {
//    BareMinimumTheme(darkTheme = true) { ScheduleScreen(uiState = DefaultState, onEvent = {}) }
//}
//
//@Preview
//@Composable
//private fun ScheduleScreenDiscardPreview() {
//    BareMinimumTheme {
////        ScheduleScreen(
////            uiState = EditedState.copy(showDiscardDialog = true),
////            onEvent = {})
//    }
//}
