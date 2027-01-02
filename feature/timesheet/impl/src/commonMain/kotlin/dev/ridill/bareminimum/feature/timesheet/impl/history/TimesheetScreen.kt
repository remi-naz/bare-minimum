package dev.ridill.bareminimum.feature.timesheet.impl.history

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.ridill.bareminimum.core.designsystem.format.HourMinuteColonFormat
import dev.ridill.bareminimum.core.designsystem.component.DayBar
import dev.ridill.bareminimum.core.designsystem.component.DurationText
import dev.ridill.bareminimum.core.designsystem.component.EntryRow
import dev.ridill.bareminimum.core.designsystem.component.ProgressMeter
import dev.ridill.bareminimum.core.designsystem.component.SnackbarType
import dev.ridill.bareminimum.core.designsystem.component.TabularFigures
import dev.ridill.bareminimum.core.designsystem.component.formatDuration
import dev.ridill.bareminimum.core.designsystem.component.rememberSnackbarController
import dev.ridill.bareminimum.core.designsystem.component.speakDuration
import dev.ridill.bareminimum.core.designsystem.theme.BareMinimumTheme
import dev.ridill.bareminimum.feature.timesheet.impl.generated.resources.Res
import dev.ridill.bareminimum.feature.timesheet.impl.generated.resources.ic_add
import dev.ridill.bareminimum.feature.timesheet.impl.generated.resources.ic_chevron_left
import dev.ridill.bareminimum.feature.timesheet.impl.generated.resources.ic_chevron_right
import dev.ridill.bareminimum.feature.timesheet.impl.generated.resources.ic_delete
import dev.ridill.bareminimum.feature.timesheet.impl.generated.resources.timesheet_add_entry
import dev.ridill.bareminimum.feature.timesheet.impl.generated.resources.timesheet_bar_description
import dev.ridill.bareminimum.feature.timesheet.impl.generated.resources.timesheet_bar_description_no_hours
import dev.ridill.bareminimum.feature.timesheet.impl.generated.resources.timesheet_day_worked_of_expected
import dev.ridill.bareminimum.feature.timesheet.impl.generated.resources.timesheet_delete_entry
import dev.ridill.bareminimum.feature.timesheet.impl.generated.resources.timesheet_delete_failed
import dev.ridill.bareminimum.feature.timesheet.impl.generated.resources.timesheet_empty
import dev.ridill.bareminimum.feature.timesheet.impl.generated.resources.timesheet_entry_deleted
import dev.ridill.bareminimum.feature.timesheet.impl.generated.resources.timesheet_next_month
import dev.ridill.bareminimum.feature.timesheet.impl.generated.resources.timesheet_next_week
import dev.ridill.bareminimum.feature.timesheet.impl.generated.resources.timesheet_no_hours
import dev.ridill.bareminimum.feature.timesheet.impl.generated.resources.timesheet_no_time_tracked
import dev.ridill.bareminimum.feature.timesheet.impl.generated.resources.timesheet_of_expected
import dev.ridill.bareminimum.feature.timesheet.impl.generated.resources.timesheet_over
import dev.ridill.bareminimum.feature.timesheet.impl.generated.resources.timesheet_period_empty
import dev.ridill.bareminimum.feature.timesheet.impl.generated.resources.timesheet_period_month
import dev.ridill.bareminimum.feature.timesheet.impl.generated.resources.timesheet_period_week
import dev.ridill.bareminimum.feature.timesheet.impl.generated.resources.timesheet_previous_month
import dev.ridill.bareminimum.feature.timesheet.impl.generated.resources.timesheet_previous_week
import dev.ridill.bareminimum.feature.timesheet.impl.generated.resources.timesheet_restore_failed
import dev.ridill.bareminimum.feature.timesheet.impl.generated.resources.timesheet_target_met
import dev.ridill.bareminimum.feature.timesheet.impl.generated.resources.timesheet_title
import dev.ridill.bareminimum.feature.timesheet.impl.generated.resources.timesheet_to_go
import dev.ridill.bareminimum.feature.timesheet.impl.generated.resources.timesheet_undo
import dev.ridill.bareminimum.feature.timesheet.impl.generated.resources.timesheet_worked
import dev.ridill.bareminimum.feature.timesheet.impl.ui.formatDayHeader
import dev.ridill.bareminimum.feature.timesheet.impl.ui.formatMonthYear
import dev.ridill.bareminimum.feature.timesheet.impl.ui.formatWeekRange
import dev.ridill.bareminimum.feature.timesheet.impl.ui.narrowDayName
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.format
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes

/**
 * Gets the ViewModel, collects its state and effects, and shows [TimesheetScreen]. "Entry
 * deleted" with Undo shows in the app's [snackbarHostState].
 */
@Composable
internal fun TimesheetHistoryRoute(
    snackbarHostState: SnackbarHostState,
    onOpenEntry: (Long) -> Unit,
    onAddEntry: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: TimesheetViewModel = koinViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val listState = rememberLazyListState()
    // Not the shell's controller: Undo has to go away with this screen, because a failed restore
    // is an effect that only this screen collects.
    val snackbarController = rememberSnackbarController(snackbarHostState)
    val currentOnOpenEntry by rememberUpdatedState(onOpenEntry)
    val currentOnAddEntry by rememberUpdatedState(onAddEntry)
    val currentDays by rememberUpdatedState(uiState.days)
    LaunchedEffect(viewModel, snackbarController) {
        viewModel.effects.collect { effect ->
            when (effect) {
                is TimesheetEffect.OpenEntry -> currentOnOpenEntry(effect.id)
                is TimesheetEffect.AddEntry -> currentOnAddEntry(effect.date)
                is TimesheetEffect.ScrollToDay -> {
                    val index = currentDays.indexOfFirst { it.date == effect.date }
                    if (index >= 0) listState.animateScrollToItem(dayHeaderIndex(index))
                }
                is TimesheetEffect.EntryDeleted -> snackbarController.showSnackbar(
                    message = Res.string.timesheet_entry_deleted,
                    actionLabel = Res.string.timesheet_undo,
                    onResult = { result ->
                        if (result == SnackbarResult.ActionPerformed) {
                            viewModel.onEvent(TimesheetEvent.UndoDelete(effect.id))
                        }
                    },
                )
                TimesheetEffect.DeleteFailed ->
                    snackbarController.showSnackbar(Res.string.timesheet_delete_failed, type = SnackbarType.Error)
                TimesheetEffect.RestoreFailed ->
                    snackbarController.showSnackbar(Res.string.timesheet_restore_failed, type = SnackbarType.Error)
            }
        }
    }
    TimesheetScreen(
        uiState = uiState,
        onEvent = viewModel::onEvent,
        modifier = modifier,
        listState = listState,
    )
}

/** The Timesheet tab's start screen (spec "History"). Stateless. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalFoundationApi::class)
@Composable
internal fun TimesheetScreen(
    uiState: TimesheetUiState,
    onEvent: (TimesheetEvent) -> Unit,
    modifier: Modifier = Modifier,
    listState: LazyListState = rememberLazyListState(),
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

        val currentOnEvent by rememberUpdatedState(onEvent)
        // Load older days when the end of the list comes near.
        LaunchedEffect(listState, uiState.canLoadMore) {
            if (!uiState.canLoadMore) return@LaunchedEffect
            snapshotFlow {
                val info = listState.layoutInfo
                val last = info.visibleItemsInfo.lastOrNull()?.index ?: 0
                last >= info.totalItemsCount - LoadMoreThreshold
            }
                .distinctUntilChanged()
                .filter { it }
                .collect { currentOnEvent(TimesheetEvent.LoadMore) }
        }

        LazyColumn(
            state = listState,
            modifier = Modifier
                .widthIn(max = MaxContentWidth)
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.statusBars),
            contentPadding = PaddingValues(start = 20.dp, top = 16.dp, end = 20.dp, bottom = FabClearance),
        ) {
            // HeaderItemCount items come before the days; keep dayHeaderIndex in step.
            item(key = "title") {
                Text(
                    text = stringResource(Res.string.timesheet_title),
                    modifier = Modifier
                        .padding(bottom = 16.dp)
                        .semantics { heading() },
                    style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onBackground,
                )
            }
            item(key = "period") {
                PeriodSwitcher(uiState = uiState, onEvent = onEvent)
            }
            item(key = "summary") {
                SummaryCard(
                    uiState = uiState,
                    onSelectDay = { onEvent(TimesheetEvent.SelectDay(it)) },
                    modifier = Modifier.padding(vertical = 16.dp),
                )
            }

            when {
                uiState.hasNoEntries -> item(key = "empty") {
                    MessageCard(stringResource(Res.string.timesheet_empty))
                }
                uiState.days.isEmpty() -> item(key = "period-empty") {
                    MessageCard(stringResource(Res.string.timesheet_period_empty))
                }
                else -> {
                    val currentYear = uiState.selectedDate?.year ?: uiState.days.first().date.year
                    uiState.days.forEach { day ->
                        stickyHeader(key = "header-${day.date}") {
                            DayHeader(day = day, currentYear = currentYear)
                        }
                        item(key = "day-${day.date}") {
                            DayCard(day = day, onEvent = onEvent)
                        }
                    }
                }
            }
            if (uiState.canLoadMore) {
                item(key = "loading-more") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        LoadingIndicator(modifier = Modifier.size(40.dp))
                    }
                }
            }
        }

        ExtendedFloatingActionButton(
            onClick = { onEvent(TimesheetEvent.AddEntry) },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp),
            icon = { Icon(painterResource(Res.drawable.ic_add), contentDescription = null) },
            text = { Text(stringResource(Res.string.timesheet_add_entry)) },
        )
    }
}

/** Week or Month, then previous / the range / next. */
@Composable
private fun PeriodSwitcher(
    uiState: TimesheetUiState,
    onEvent: (TimesheetEvent) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            PeriodType.entries.forEachIndexed { index, type ->
                SegmentedButton(
                    selected = uiState.periodType == type,
                    onClick = { onEvent(TimesheetEvent.SelectPeriodType(type)) },
                    shape = SegmentedButtonDefaults.itemShape(index = index, count = PeriodType.entries.size),
                    icon = {},
                ) {
                    Text(
                        stringResource(
                            when (type) {
                                PeriodType.WEEK -> Res.string.timesheet_period_week
                                PeriodType.MONTH -> Res.string.timesheet_period_month
                            },
                        ),
                    )
                }
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            val isWeek = uiState.periodType == PeriodType.WEEK
            IconButton(
                onClick = { onEvent(TimesheetEvent.PreviousPeriod) },
                enabled = uiState.canGoBack,
            ) {
                Icon(
                    painter = painterResource(Res.drawable.ic_chevron_left),
                    contentDescription = stringResource(
                        if (isWeek) Res.string.timesheet_previous_week else Res.string.timesheet_previous_month,
                    ),
                )
            }
            val start = uiState.periodStart
            val end = uiState.periodEnd
            Text(
                text = when {
                    start == null || end == null -> ""
                    isWeek -> formatWeekRange(start, end)
                    else -> formatMonthYear(start)
                },
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.titleMedium.merge(TabularFigures),
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )
            IconButton(
                onClick = { onEvent(TimesheetEvent.NextPeriod) },
                enabled = uiState.canGoForward,
            ) {
                Icon(
                    painter = painterResource(Res.drawable.ic_chevron_right),
                    contentDescription = stringResource(
                        if (isWeek) Res.string.timesheet_next_week else Res.string.timesheet_next_month,
                    ),
                )
            }
        }
    }
}

/** Worked vs expected for the period, the difference, and one bar per day. */
@Composable
private fun SummaryCard(
    uiState: TimesheetUiState,
    onSelectDay: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(
                modifier = Modifier.semantics(mergeDescendants = true) {},
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = stringResource(Res.string.timesheet_worked),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(verticalAlignment = Alignment.Bottom) {
                    DurationText(
                        duration = uiState.worked,
                        style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    if (uiState.expected > Duration.ZERO) {
                        Spacer(Modifier.width(6.dp))
                        val spoken = stringResource(Res.string.timesheet_of_expected, speakDuration(uiState.expected))
                        Text(
                            text = stringResource(Res.string.timesheet_of_expected, formatDuration(uiState.expected)),
                            modifier = Modifier
                                .padding(bottom = 6.dp)
                                .semantics { contentDescription = spoken },
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                ProgressMeter(worked = uiState.worked, expected = uiState.expected)
                Difference(worked = uiState.worked, expected = uiState.expected)
            }
            DayBars(
                bars = uiState.bars,
                scale = uiState.barScale,
                isWeek = uiState.periodType == PeriodType.WEEK,
                selectedDate = uiState.selectedDate,
                onSelectDay = onSelectDay,
            )
        }
    }
}

/** "2h 12m to go", "35m over", "Target met" or "No hours scheduled", compared in whole minutes. */
@Composable
private fun Difference(worked: Duration, expected: Duration) {
    val workedMinutes = worked.inWholeMinutes
    val expectedMinutes = expected.inWholeMinutes
    val (text, spoken) = when {
        expected <= Duration.ZERO -> stringResource(Res.string.timesheet_no_hours).let { it to it }
        workedMinutes < expectedMinutes -> {
            val left = expected - worked
            stringResource(Res.string.timesheet_to_go, formatDuration(left)) to
                stringResource(Res.string.timesheet_to_go, speakDuration(left))
        }
        workedMinutes > expectedMinutes -> {
            val over = worked - expected
            stringResource(Res.string.timesheet_over, formatDuration(over)) to
                stringResource(Res.string.timesheet_over, speakDuration(over))
        }
        else -> stringResource(Res.string.timesheet_target_met).let { it to it }
    }
    Text(
        text = text,
        modifier = Modifier.semantics { contentDescription = spoken },
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurface,
    )
}

/**
 * One bar per day: the scheduled time as an outline, the worked time as a fill. Tapping a bar
 * selects the day (Add entry uses it) and scrolls the list to it. Weeks label every bar with its
 * weekday; months label the 1st, 8th, 15th, 22nd and 29th.
 */
@Composable
private fun DayBars(
    bars: List<DayBarUi>,
    scale: Duration,
    isWeek: Boolean,
    selectedDate: LocalDate?,
    onSelectDay: (LocalDate) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(ChartHeight),
        horizontalArrangement = Arrangement.spacedBy(if (isWeek) 8.dp else 2.dp),
    ) {
        bars.forEach { bar ->
            val isSelected = bar.date == selectedDate
            val header = formatDayHeader(bar.date, bar.date.year)
            val description = if (bar.expected > Duration.ZERO) {
                stringResource(
                    Res.string.timesheet_bar_description,
                    header,
                    speakDuration(bar.worked),
                    speakDuration(bar.expected),
                )
            } else {
                stringResource(Res.string.timesheet_bar_description_no_hours, header, speakDuration(bar.worked))
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clickable(role = Role.Button) { onSelectDay(bar.date) }
                    .semantics(mergeDescendants = true) {
                        contentDescription = description
                        selected = isSelected
                    },
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .widthIn(max = MaxBarWidth)
                        .fillMaxWidth(),
                ) {
                    DayBar(worked = bar.worked, expected = bar.expected, scale = scale)
                }
                Spacer(Modifier.height(6.dp))
                val label = when {
                    isWeek -> narrowDayName(bar.date.dayOfWeek)
                    (bar.date.day - 1) % 7 == 0 -> bar.date.day.toString()
                    else -> ""
                }
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.merge(TabularFigures),
                    // Bold as well as coloured, so the selection is not shown by colour alone.
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    softWrap = false,
                )
            }
        }
    }
}

/** "Monday, Dec 8" and "6h 10m of 7h 30m". Sticks to the top while its day scrolls by. */
@Composable
private fun DayHeader(day: HistoryDayUi, currentYear: Int) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.background)
            .padding(top = 12.dp, bottom = 8.dp)
            .semantics(mergeDescendants = true) { heading() },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = formatDayHeader(day.date, currentYear),
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onBackground,
        )
        if (day.expected > Duration.ZERO) {
            val spoken = stringResource(
                Res.string.timesheet_day_worked_of_expected,
                speakDuration(day.worked),
                speakDuration(day.expected),
            )
            Text(
                text = stringResource(
                    Res.string.timesheet_day_worked_of_expected,
                    formatDuration(day.worked),
                    formatDuration(day.expected),
                ),
                modifier = Modifier.semantics { contentDescription = spoken },
                style = MaterialTheme.typography.bodyMedium.merge(TabularFigures),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            DurationText(
                duration = day.worked,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** A day's entries in a list card, or "No time tracked". */
@Composable
private fun DayCard(
    day: HistoryDayUi,
    onEvent: (TimesheetEvent) -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
    ) {
        if (day.entries.isEmpty()) {
            Text(
                text = stringResource(Res.string.timesheet_no_time_tracked),
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 16.dp),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            Column {
                day.entries.forEachIndexed { index, entry ->
                    if (index > 0) {
                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            color = MaterialTheme.colorScheme.outlineVariant,
                        )
                    }
                    // Keyed so a restored entry gets a fresh swipe state.
                    key(entry.id) {
                        SwipeToDeleteEntry(
                            entry = entry,
                            onOpen = { onEvent(TimesheetEvent.OpenEntry(entry.id)) },
                            onDelete = { onEvent(TimesheetEvent.DeleteEntry(entry.id)) },
                        )
                    }
                }
            }
        }
    }
}

/**
 * An entry row that deletes when swiped from the end; Undo follows in a snackbar. Screen
 * readers get a Delete entry action instead of the swipe.
 */
@Composable
private fun SwipeToDeleteEntry(
    entry: HistoryEntryUi,
    onOpen: () -> Unit,
    onDelete: () -> Unit,
) {
    val state = rememberSwipeToDismissBoxState()
    val deleteLabel = stringResource(Res.string.timesheet_delete_entry)
    SwipeToDismissBox(
        state = state,
        modifier = Modifier.semantics {
            customActions = listOf(CustomAccessibilityAction(deleteLabel) { onDelete(); true })
        },
        enableDismissFromStartToEnd = false,
        onDismiss = { value -> if (value == SwipeToDismissBoxValue.EndToStart) onDelete() },
        backgroundContent = {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.errorContainer)
                    .padding(horizontal = 20.dp),
                contentAlignment = Alignment.CenterEnd,
            ) {
                Icon(
                    painter = painterResource(Res.drawable.ic_delete),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onErrorContainer,
                )
            }
        },
    ) {
        EntryRow(
            start = entry.start.format(HourMinuteColonFormat),
            end = entry.end?.format(HourMinuteColonFormat),
            duration = entry.duration,
            onClick = onOpen,
            colors = ListItemDefaults.segmentedColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
            ),
            note = entry.note,
            endsNextDay = entry.endsNextDay,
            isEdited = entry.isEdited,
        )
    }
}

/** The empty state, or an empty period, in a list card. */
@Composable
private fun MessageCard(text: String) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
    ) {
        Text(
            text = text,
            modifier = Modifier
                .heightIn(min = 56.dp)
                .padding(20.dp),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

/** Title, period switcher and summary come before the days. */
private const val HeaderItemCount = 3

/** The list index of the [dayIndex]th day's sticky header (each day is a header and a card). */
private fun dayHeaderIndex(dayIndex: Int): Int = HeaderItemCount + dayIndex * 2

/** Ask for older days when this many items or fewer are left below the last visible one. */
private const val LoadMoreThreshold = 4

private val MaxContentWidth = 600.dp
private val ChartHeight = 150.dp
private val MaxBarWidth = 30.dp

/** Room below the last item so the Add entry button never covers it. */
private val FabClearance = 96.dp

// Previews

private val PreviewMonday = LocalDate(2026, 12, 7)

private fun previewEntry(id: Long, start: LocalTime, end: LocalTime?, duration: Duration, note: String = "") =
    HistoryEntryUi(id, start, end, endsNextDay = false, duration = duration, note = note, isEdited = id == 3L)

private val WeekState = TimesheetUiState(
    isLoading = false,
    periodType = PeriodType.WEEK,
    periodStart = PreviewMonday,
    periodEnd = LocalDate(2026, 12, 13),
    canGoBack = true,
    worked = 21.hours + 5.minutes,
    expected = 37.hours + 30.minutes,
    bars = listOf(
        DayBarUi(LocalDate(2026, 12, 7), 8.hours + 10.minutes, 7.hours + 30.minutes, false, false),
        DayBarUi(LocalDate(2026, 12, 8), 6.hours + 10.minutes, 7.hours + 30.minutes, false, false),
        DayBarUi(LocalDate(2026, 12, 9), 0.hours, 7.hours + 30.minutes, false, false),
        DayBarUi(LocalDate(2026, 12, 10), 6.hours + 45.minutes, 7.hours + 30.minutes, true, false),
        DayBarUi(LocalDate(2026, 12, 11), Duration.ZERO, 7.hours + 30.minutes, false, true),
        DayBarUi(LocalDate(2026, 12, 12), Duration.ZERO, Duration.ZERO, false, true),
        DayBarUi(LocalDate(2026, 12, 13), Duration.ZERO, Duration.ZERO, false, true),
    ),
    barScale = 8.hours + 10.minutes,
    days = listOf(
        HistoryDayUi(
            LocalDate(2026, 12, 10), 6.hours + 45.minutes, 7.hours + 30.minutes,
            listOf(
                previewEntry(5, LocalTime(9, 0), LocalTime(12, 30), 3.hours + 30.minutes, "Sprint planning"),
                previewEntry(6, LocalTime(13, 15), null, 3.hours + 15.minutes, "Code review"),
            ),
        ),
        HistoryDayUi(LocalDate(2026, 12, 9), Duration.ZERO, 7.hours + 30.minutes, emptyList()),
        HistoryDayUi(
            LocalDate(2026, 12, 8), 6.hours + 10.minutes, 7.hours + 30.minutes,
            listOf(previewEntry(3, LocalTime(9, 5), LocalTime(15, 15), 6.hours + 10.minutes)),
        ),
    ),
    canLoadMore = true,
    selectedDate = LocalDate(2026, 12, 10),
)

@Preview
@Composable
private fun TimesheetScreenLoadingPreview() {
    BareMinimumTheme { TimesheetScreen(uiState = TimesheetUiState(), onEvent = {}) }
}

@Preview
@Composable
private fun TimesheetScreenEmptyPreview() {
    BareMinimumTheme {
        TimesheetScreen(
            uiState = WeekState.copy(
                worked = Duration.ZERO,
                bars = WeekState.bars.map { it.copy(worked = Duration.ZERO) },
                barScale = 7.hours + 30.minutes,
                days = emptyList(),
                canGoBack = false,
                canLoadMore = false,
                hasNoEntries = true,
            ),
            onEvent = {},
        )
    }
}

@Preview
@Composable
private fun TimesheetScreenWeekPreview() {
    BareMinimumTheme { TimesheetScreen(uiState = WeekState, onEvent = {}) }
}

@Preview
@Composable
private fun TimesheetScreenWeekDarkPreview() {
    BareMinimumTheme(darkTheme = true) { TimesheetScreen(uiState = WeekState, onEvent = {}) }
}

@Preview
@Composable
private fun TimesheetScreenMonthPreview() {
    val start = LocalDate(2026, 12, 1)
    BareMinimumTheme {
        TimesheetScreen(
            uiState = WeekState.copy(
                periodType = PeriodType.MONTH,
                periodStart = start,
                periodEnd = LocalDate(2026, 12, 31),
                worked = 63.hours + 40.minutes,
                expected = 172.hours + 30.minutes,
                bars = (1..31).map { day ->
                    val date = LocalDate(2026, 12, day)
                    val isWeekday = date.dayOfWeek.ordinal < 5
                    DayBarUi(
                        date = date,
                        worked = if (isWeekday && day <= 10) (6 + day % 3).hours else Duration.ZERO,
                        expected = if (isWeekday) 7.hours + 30.minutes else Duration.ZERO,
                        isToday = day == 10,
                        isFuture = day > 10,
                    )
                },
                barScale = 8.hours,
            ),
            onEvent = {},
        )
    }
}

@Preview
@Composable
private fun TimesheetScreenPastWeekEmptyPreview() {
    BareMinimumTheme {
        TimesheetScreen(
            uiState = WeekState.copy(canGoForward = true, days = emptyList(), canLoadMore = false),
            onEvent = {},
        )
    }
}
