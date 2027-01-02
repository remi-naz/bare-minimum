package dev.ridill.bareminimum.feature.settings.impl.schedule

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector3D
import androidx.compose.animation.core.TwoWayConverter
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ScrollField
import androidx.compose.material3.ScrollFieldDefaults
import androidx.compose.material3.ScrollFieldState
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.material3.rememberScrollFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.lerp
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import dev.ridill.bareminimum.core.common.time.minus
import dev.ridill.bareminimum.core.common.time.orZeroSeconds
import dev.ridill.bareminimum.core.designsystem.format.HourMinuteColonFormat
import dev.ridill.bareminimum.core.designsystem.component.AppScaffold
import dev.ridill.bareminimum.core.designsystem.component.AppTimePicker
import dev.ridill.bareminimum.core.designsystem.component.SnackbarController
import dev.ridill.bareminimum.core.designsystem.component.SnackbarType
import dev.ridill.bareminimum.core.designsystem.component.TabularFigures
import dev.ridill.bareminimum.core.designsystem.component.animation.AnimatedCounter
import dev.ridill.bareminimum.core.designsystem.component.formatDuration
import dev.ridill.bareminimum.core.designsystem.component.rememberSnackbarController
import dev.ridill.bareminimum.core.designsystem.component.speakDuration
import dev.ridill.bareminimum.core.designsystem.theme.BareMinimumTheme
import dev.ridill.bareminimum.core.designsystem.theme.pill
import dev.ridill.bareminimum.core.designsystem.theme.spacing
import dev.ridill.bareminimum.core.domain.calc.BreakNote
import dev.ridill.bareminimum.core.domain.calc.WorkDayProblem
import dev.ridill.bareminimum.core.domain.calc.checkBreak
import dev.ridill.bareminimum.core.domain.calc.expectedDuration
import dev.ridill.bareminimum.core.model.DayTiming
import dev.ridill.bareminimum.feature.settings.impl.generated.resources.Res
import dev.ridill.bareminimum.feature.settings.impl.generated.resources.ic_arrow_back
import dev.ridill.bareminimum.feature.settings.impl.generated.resources.ic_calendar_today
import dev.ridill.bareminimum.feature.settings.impl.generated.resources.ic_content_copy
import dev.ridill.bareminimum.feature.settings.impl.generated.resources.ic_keyboard
import dev.ridill.bareminimum.feature.settings.impl.generated.resources.ic_schedule
import dev.ridill.bareminimum.feature.settings.impl.generated.resources.schedule_back
import dev.ridill.bareminimum.feature.settings.impl.generated.resources.schedule_break
import dev.ridill.bareminimum.feature.settings.impl.generated.resources.schedule_break_hours
import dev.ridill.bareminimum.feature.settings.impl.generated.resources.schedule_break_hours_spoken
import dev.ridill.bareminimum.feature.settings.impl.generated.resources.schedule_break_hours_unit
import dev.ridill.bareminimum.feature.settings.impl.generated.resources.schedule_break_minutes
import dev.ridill.bareminimum.feature.settings.impl.generated.resources.schedule_break_minutes_spoken
import dev.ridill.bareminimum.feature.settings.impl.generated.resources.schedule_break_none
import dev.ridill.bareminimum.feature.settings.impl.generated.resources.schedule_break_pick
import dev.ridill.bareminimum.feature.settings.impl.generated.resources.schedule_break_subtitle
import dev.ridill.bareminimum.feature.settings.impl.generated.resources.schedule_break_suffix
import dev.ridill.bareminimum.feature.settings.impl.generated.resources.schedule_break_type
import dev.ridill.bareminimum.feature.settings.impl.generated.resources.schedule_break_work_note
import dev.ridill.bareminimum.feature.settings.impl.generated.resources.schedule_break_work_note_none
import dev.ridill.bareminimum.feature.settings.impl.generated.resources.schedule_check_hours
import dev.ridill.bareminimum.feature.settings.impl.generated.resources.schedule_copy_confirm
import dev.ridill.bareminimum.feature.settings.impl.generated.resources.schedule_copy_days_group
import dev.ridill.bareminimum.feature.settings.impl.generated.resources.schedule_copy_summary
import dev.ridill.bareminimum.feature.settings.impl.generated.resources.schedule_copy_summary_no_break
import dev.ridill.bareminimum.feature.settings.impl.generated.resources.schedule_copy_title
import dev.ridill.bareminimum.feature.settings.impl.generated.resources.schedule_copy_to
import dev.ridill.bareminimum.feature.settings.impl.generated.resources.schedule_day_expected
import dev.ridill.bareminimum.feature.settings.impl.generated.resources.schedule_day_off
import dev.ridill.bareminimum.feature.settings.impl.generated.resources.schedule_discard
import dev.ridill.bareminimum.feature.settings.impl.generated.resources.schedule_discard_text
import dev.ridill.bareminimum.feature.settings.impl.generated.resources.schedule_discard_title
import dev.ridill.bareminimum.feature.settings.impl.generated.resources.schedule_effective_from
import dev.ridill.bareminimum.feature.settings.impl.generated.resources.schedule_effective_from_description
import dev.ridill.bareminimum.feature.settings.impl.generated.resources.schedule_end
import dev.ridill.bareminimum.feature.settings.impl.generated.resources.schedule_error_break_too_long
import dev.ridill.bareminimum.feature.settings.impl.generated.resources.schedule_error_end_before_start
import dev.ridill.bareminimum.feature.settings.impl.generated.resources.schedule_error_negative_break
import dev.ridill.bareminimum.feature.settings.impl.generated.resources.schedule_expected_every_week
import dev.ridill.bareminimum.feature.settings.impl.generated.resources.schedule_keep_editing
import dev.ridill.bareminimum.feature.settings.impl.generated.resources.schedule_legend_break
import dev.ridill.bareminimum.feature.settings.impl.generated.resources.schedule_legend_working
import dev.ridill.bareminimum.feature.settings.impl.generated.resources.schedule_row_description
import dev.ridill.bareminimum.feature.settings.impl.generated.resources.schedule_row_description_off
import dev.ridill.bareminimum.feature.settings.impl.generated.resources.schedule_row_description_problem
import dev.ridill.bareminimum.feature.settings.impl.generated.resources.schedule_save
import dev.ridill.bareminimum.feature.settings.impl.generated.resources.schedule_save_failed
import dev.ridill.bareminimum.feature.settings.impl.generated.resources.schedule_start
import dev.ridill.bareminimum.feature.settings.impl.generated.resources.schedule_tap_hint
import dev.ridill.bareminimum.feature.settings.impl.generated.resources.schedule_time_cancel
import dev.ridill.bareminimum.feature.settings.impl.generated.resources.schedule_time_ok
import dev.ridill.bareminimum.feature.settings.impl.generated.resources.schedule_title
import dev.ridill.bareminimum.feature.settings.impl.generated.resources.schedule_week_total_description
import dev.ridill.bareminimum.feature.settings.impl.generated.resources.schedule_week_total_unit_hours
import dev.ridill.bareminimum.feature.settings.impl.generated.resources.schedule_week_total_unit_minutes
import dev.ridill.bareminimum.feature.settings.impl.generated.resources.schedule_week_total_none_spoken
import dev.ridill.bareminimum.feature.settings.impl.generated.resources.schedule_working_days
import dev.ridill.bareminimum.feature.settings.impl.generated.resources.schedule_working_days_group
import dev.ridill.bareminimum.feature.settings.impl.ui.dayName
import dev.ridill.bareminimum.feature.settings.impl.ui.monthName
import dev.ridill.bareminimum.feature.settings.impl.ui.narrowDayName
import dev.ridill.bareminimum.feature.settings.impl.ui.shortDayName
import dev.ridill.bareminimum.core.designsystem.format.shortName
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.format
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes

@Composable
internal fun ScheduleEditorRoute(
    viewModel: ScheduleViewModel,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val currentOnClose by rememberUpdatedState(onClose)
    val snackbarController = rememberSnackbarController()
    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                ScheduleEvent.Close -> {
                    currentOnClose()
                }

                ScheduleEvent.SaveFailed -> {
                    snackbarController.showSnackbar(
                        Res.string.schedule_save_failed,
                        type = SnackbarType.Error
                    )
                }
            }
        }
    }
    // System back asks before dropping unsaved changes, like the back arrow.
    NavigationBackHandler(
        state = rememberNavigationEventState(NavigationEventInfo.None),
        isBackEnabled = state.hasChanges,
        onBackCompleted = { viewModel.onIntent(ScheduleIntent.OnBackClick) },
    )
    ScheduleScreenContent(
        state = state,
        breakState = viewModel.breakState,
        snackbarController = snackbarController,
        onIntent = viewModel::onIntent,
        modifier = modifier,
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ScheduleScreenContent(
    state: ScheduleState,
    breakState: TextFieldState,
    snackbarController: SnackbarController,
    onIntent: (ScheduleIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val topAppBarScrollBehaviour = TopAppBarDefaults.pinnedScrollBehavior()
    AppScaffold(
        modifier = modifier.nestedScroll(topAppBarScrollBehaviour.nestedScrollConnection),
        fullScreenLoading = state.isLoading,
        snackbarController = snackbarController,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(Res.string.schedule_title)) },
                navigationIcon = {
                    IconButton(onClick = { onIntent(ScheduleIntent.OnBackClick) }) {
                        Icon(
                            painter = painterResource(Res.drawable.ic_arrow_back),
                            contentDescription = stringResource(Res.string.schedule_back),
                        )
                    }
                },
                actions = {
                    AnimatedVisibility(
                        visible = state.hasChanges,
                        enter = fadeIn(MaterialTheme.motionScheme.fastEffectsSpec()) +
                                slideInHorizontally(MaterialTheme.motionScheme.fastSpatialSpec()) { it },
                        exit = fadeOut(MaterialTheme.motionScheme.fastEffectsSpec()) +
                                slideOutHorizontally(MaterialTheme.motionScheme.fastSpatialSpec()) { it },
                    ) {
                        Button(
                            onClick = { onIntent(ScheduleIntent.OnSaveClick) },
                            modifier = Modifier.padding(horizontal = MaterialTheme.spacing.small),
                            // The button is still on screen, and can be tapped, while it fades out.
                            enabled = state.isSaveEnabled,
                        ) {
                            Text(stringResource(Res.string.schedule_save))
                        }
                    }
                },
                scrollBehavior = topAppBarScrollBehaviour,
            )
        },
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = MaxContentWidth)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(
                        horizontal = MaterialTheme.spacing.screenPadding,
                        vertical = MaterialTheme.spacing.screenVerticalPadding,
                    ),
                verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.sectionGap),
            ) {
                WeekCard(
                    effectiveFromDate = state.effectiveFrom,
                    weeklyTotalDuration = state.weekTotal,
                    weeklyTotalParts = state.weekTotalParts,
                    weekDays = state.weekDays,
                    dayTogglePosition = state.dayTogglePosition,
                    workingDayCount = state.workingDayCount,
                    onWorkingDayToggle = { day, checked ->
                        onIntent(ScheduleIntent.OnWorkingDayToggle(day, checked))
                    },
                    modifier = Modifier.fillMaxWidth(),
                )

                TimelineCard(
                    weekDays = state.weekDays,
                    dayStatus = state.dayStatus,
                    dayTimings = state.dayTiming,
                    range = state.dayTimingRange,
                    selectedDay = state.editingDayTimingEntry?.key,
                    onDayClick = { onIntent(ScheduleIntent.OnDayTimingClick(it)) },
                )
                Text(
                    text = stringResource(Res.string.schedule_tap_hint),
                    modifier = Modifier.fillMaxWidth(),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }

    state.editingDayTimingEntry?.let { [day, timing] ->
        if (timing != null) {
            DayTimingEditSheet(
                day = day,
                timing = timing,
                problem = state.editingDayProblem,
                isCopyAllowed = state.isCopyAllowed,
                onTimeEdit = { field, time ->
                    onIntent(ScheduleIntent.OnTimeChange(field, time))
                },
                onBreakClick = { onIntent(ScheduleIntent.OnBreakClick) },
                onCopyToClick = { onIntent(ScheduleIntent.OnCopyToClick) },
                onDismiss = { onIntent(ScheduleIntent.OnDayTimingEditDismiss) },
            )

            if (state.isBreakDialogVisible) {
                BreakDialog(
                    day = day,
                    timing = timing,
                    isTyping = state.isBreakTyping,
                    breakState = breakState,
                    onTypeClick = { onIntent(ScheduleIntent.OnBreakTypeClick(it)) },
                    onPickClick = { onIntent(ScheduleIntent.OnBreakPickClick) },
                    onConfirm = { onIntent(ScheduleIntent.OnBreakChange(it)) },
                    onDismiss = { onIntent(ScheduleIntent.OnBreakDialogDismiss) },
                )
            }

            if (state.isCopyDialogVisible) {
                CopyDaysDialog(
                    sourceDay = day,
                    timing = timing,
                    targetDays = state.copyTargetDays,
                    togglePosition = state.copyTogglePosition,
                    isConfirmEnabled = state.isCopyConfirmEnabled,
                    onDayToggle = { day, checked -> onIntent(ScheduleIntent.OnCopyDayToggle(day, checked)) },
                    onConfirm = { onIntent(ScheduleIntent.OnCopyConfirm) },
                    onDismiss = { onIntent(ScheduleIntent.OnCopyDialogDismiss) },
                )
            }
        }
    }

    if (state.isDiscardDialogVisible) {
        DiscardDialog(
            onConfirm = { onIntent(ScheduleIntent.OnDiscardConfirm) },
            onDismiss = { onIntent(ScheduleIntent.OnDiscardDismiss) },
        )
    }
}

private val MaxContentWidth = 600.dp
private val DayLabelWidth = 36.dp
private val TotalWidth = 60.dp
private val OffDayBorderWidth = 1.5.dp
private val DashLength = 4.dp
private val DashGap = 3.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DayTimingEditSheet(
    day: DayOfWeek,
    timing: DayTiming,
    problem: WorkDayProblem?,
    isCopyAllowed: Boolean,
    onTimeEdit: (DayField, LocalTime) -> Unit,
    onBreakClick: () -> Unit,
    onCopyToClick: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        modifier = modifier,
        sheetState = rememberBottomSheetState(
            initialValue = SheetValue.Hidden,
            enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
        ),
    ) {
        DayTimingEditSheetContent(
            day = day,
            timing = timing,
            problem = problem,
            isCopyAllowed = isCopyAllowed,
            onTimeEdit = onTimeEdit,
            onBreakClick = onBreakClick,
            onCopyToClick = onCopyToClick,
        )
    }
}

@Composable
private fun WeekCard(
    effectiveFromDate: LocalDate?,
    weeklyTotalDuration: Duration,
    weeklyTotalParts: List<DurationPart>,
    weekDays: List<DayOfWeek>,
    dayTogglePosition: Map<DayOfWeek, DayTogglePosition>,
    workingDayCount: Int,
    onWorkingDayToggle: (DayOfWeek, Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = MaterialTheme.spacing
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary,
    ) {
        Column(
            modifier = Modifier.padding(
                start = spacing.mediumIncreased,
                top = spacing.medium,
                end = spacing.medium,
                bottom = spacing.medium,
            ),
            verticalArrangement = Arrangement.spacedBy(spacing.small),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(Res.string.schedule_expected_every_week),
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.bodyMedium,
                )
                effectiveFromDate?.let { EffectiveFromChip(date = it) }
            }
            // speakDuration reads zero as "0 minutes", but the total shows "0h".
            val totalDescription = stringResource(
                Res.string.schedule_week_total_description,
                if (weeklyTotalDuration.isPositive()) {
                    speakDuration(weeklyTotalDuration)
                } else {
                    stringResource(Res.string.schedule_week_total_none_spoken)
                },
            )
            // The count moves below the total when large text leaves no room beside it.
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.small),
                itemVerticalAlignment = Alignment.Bottom,
            ) {
                RollingTotal(
                    parts = weeklyTotalParts,
                    modifier = Modifier.clearAndSetSemantics { contentDescription = totalDescription },
                )
                Text(
                    text = pluralStringResource(
                        Res.plurals.schedule_working_days,
                        workingDayCount,
                        workingDayCount,
                    ),
                    modifier = Modifier.padding(bottom = spacing.small),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            WorkingDayToggles(
                weekDays = weekDays,
                dayTogglePosition = dayTogglePosition,
                onDayToggle = onWorkingDayToggle,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

/** The weekly total, for example "37h 30m", with each digit rolling on its own when it changes. */
@Composable
private fun RollingTotal(
    parts: List<DurationPart>,
    modifier: Modifier = Modifier,
) {
    val style = MaterialTheme.typography.displayMedium.copy(fontWeight = FontWeight.Light)
    FlowRow(
        // Keeps the moving digits off the label above and the day buttons below.
        modifier = modifier.clipToBounds(),
        horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.small),
    ) {
        parts.forEach { [amount, unit] ->
            // Keyed by unit, not by position: from "1h 30m" to "30m" the minutes must not roll from
            // the hours.
            key(unit) {
                Row {
                    AnimatedCounter(count = amount, style = style)
                    Text(
                        text = stringResource(
                            when (unit) {
                                DurationUnit.Hours -> Res.string.schedule_week_total_unit_hours
                                DurationUnit.Minutes -> Res.string.schedule_week_total_unit_minutes
                            },
                        ),
                        softWrap = false,
                        style = style,
                    )
                }
            }
        }
    }
}

@Composable
private fun EffectiveFromChip(
    date: LocalDate,
    modifier: Modifier = Modifier,
) {
    val description = stringResource(
        Res.string.schedule_effective_from_description,
        dayName(date.dayOfWeek),
        date.day,
        monthName(date.month),
    )
    Surface(
        modifier = modifier.clearAndSetSemantics { contentDescription = description },
        shape = MaterialTheme.shapes.pill,
        color = MaterialTheme.colorScheme.onPrimary,
        contentColor = MaterialTheme.colorScheme.primary,
    ) {
        Row(
            modifier = Modifier.padding(
                horizontal = MaterialTheme.spacing.smallIncreased,
                vertical = MaterialTheme.spacing.extraSmall,
            ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.extraSmall),
        ) {
            Icon(
                painter = painterResource(Res.drawable.ic_calendar_today),
                contentDescription = null,
                modifier = Modifier.size(ChipIconSize),
            )
            Text(
                text = stringResource(
                    Res.string.schedule_effective_from,
                    shortDayName(date.dayOfWeek),
                    date.day,
                    stringResource(date.month.shortName()),
                ),
                style = MaterialTheme.typography.labelLarge,
            )
        }
    }
}

private val ChipIconSize = 14.dp

@Composable
private fun WorkingDayToggles(
    weekDays: List<DayOfWeek>,
    dayTogglePosition: Map<DayOfWeek, DayTogglePosition>,
    onDayToggle: (DayOfWeek, Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val groupLabel = stringResource(Res.string.schedule_working_days_group)
    Row(
        modifier = modifier.semantics { contentDescription = groupLabel },
        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
    ) {
        weekDays.forEach { day ->
            val position = dayTogglePosition[day] ?: DayTogglePosition.Unchecked
            val isChecked = position != DayTogglePosition.Unchecked
            val dayName = dayName(day)
            ToggleButton(
                checked = isChecked,
                onCheckedChange = { onDayToggle(day, it) },
                modifier = Modifier
                    .weight(1f)
                    .semantics { contentDescription = dayName },
                shapes = when (position) {
                    DayTogglePosition.Unchecked -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                    DayTogglePosition.Leading -> ButtonGroupDefaults.connectedLeadingButtonShapes(
                        checkedShape = ButtonGroupDefaults.connectedLeadingButtonShape,
                    )

                    DayTogglePosition.Trailing -> ButtonGroupDefaults.connectedTrailingButtonShapes(
                        checkedShape = ButtonGroupDefaults.connectedTrailingButtonShape,
                    )

                    DayTogglePosition.Middle -> ButtonGroupDefaults.connectedMiddleButtonShapes(
                        checkedShape = MaterialTheme.shapes.extraSmall,
                    )
                },
                colors = ToggleButtonDefaults.colors(
                    containerColor = Color.Transparent,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    checkedContainerColor = MaterialTheme.colorScheme.onPrimary,
                    checkedContentColor = MaterialTheme.colorScheme.primary,
                ),
                border = if (isChecked) null else BorderStroke(
                    width = OffDayBorderWidth,
                    color = MaterialTheme.colorScheme.onPrimary.copy(alpha = OffDayBorderAlpha),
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

private const val OffDayBorderAlpha = 0.55f

@Composable
private fun TimelineCard(
    weekDays: List<DayOfWeek>,
    dayStatus: Map<DayOfWeek, DayStatus>,
    dayTimings: Map<DayOfWeek, DayTiming>,
    range: TimelineRange,
    selectedDay: DayOfWeek?,
    onDayClick: (DayOfWeek) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
    ) {
        Column(
            modifier = Modifier.padding(
                horizontal = MaterialTheme.spacing.small,
                vertical = MaterialTheme.spacing.smallIncreased,
            ),
            verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.extraSmall),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(modifier = Modifier.padding(horizontal = MaterialTheme.spacing.small)) {
                Spacer(Modifier.width(DayLabelWidth.scaledWithFont() + MaterialTheme.spacing.small))
                HourLabels(
                    range = range,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(MaterialTheme.spacing.small + TotalWidth.scaledWithFont()))
            }
            weekDays.forEach { day ->
                TimelineRow(
                    day = day,
                    timing = dayTimings[day] ?: DayTiming.Zero,
                    range = range,
                    status = dayStatus[day] ?: DayStatus.Off,
                    isSelected = day == selectedDay,
                    onClick = { onDayClick(day) },
                )
            }
            Legend()
        }
    }
}

/** Grows a column of text with the font size, so its labels are not cut off. */
@Composable
private fun Dp.scaledWithFont(): Dp {
    val rowFontSize = MaterialTheme.typography.bodyMedium.fontSize
    // Not fontScale: Android enlarges big text less than small text, and only the real size leaves the
    // track as much room as it can have.
    val scale = with(LocalDensity.current) { rowFontSize.toDp() } / rowFontSize.value.dp
    return this * scale
}

@Composable
private fun HourLabels(
    range: TimelineRange,
    modifier: Modifier = Modifier,
) {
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
        val placeables = measurables
            .map { it.measure(constraints.copy(minWidth = 0, minHeight = 0)) }
        val width = constraints.maxWidth
        val height = placeables.maxOfOrNull { it.height } ?: 0
        layout(width, height) {
            placeables.forEachIndexed { index, placeable ->
                val centre = width * index / (placeables.size - 1).coerceAtLeast(1)
                val x = (centre - placeable.width / 2).coerceIn(
                    0,
                    (width - placeable.width).coerceAtLeast(0),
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
    status: DayStatus,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val name = dayName(day)
    val description = when (status) {
        DayStatus.Off -> stringResource(Res.string.schedule_row_description_off, name)
        DayStatus.Problem -> stringResource(Res.string.schedule_row_description_problem, name)
        DayStatus.Working -> stringResource(
            Res.string.schedule_row_description,
            name,
            timing.start.format(HourMinuteColonFormat),
            timing.end.format(HourMinuteColonFormat),
            speakDuration(timing.expectedDuration),
        )
    }
    val highlightColor = MaterialTheme.colorScheme.primaryContainer
    val highlightAlpha by animateFloatAsState(
        targetValue = if (isSelected) 1f else 0f,
        animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
        label = "RowHighlightAlpha",
    )
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = MinTouchTargetSize)
            .clip(MaterialTheme.shapes.pill)
            .drawBehind { drawRect(color = highlightColor, alpha = highlightAlpha) }
            .clickable(onClick = onClick, enabled = status != DayStatus.Off)
            .clearAndSetSemantics { contentDescription = description }
            .padding(horizontal = MaterialTheme.spacing.small),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.small),
    ) {
        Text(
            text = shortDayName(day),
            modifier = Modifier.width(DayLabelWidth.scaledWithFont()),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
        )
        DayTrack(
            startTime = timing.start,
            endTime = timing.end,
            breakDuration = timing.breakDuration,
            status = status,
            isSelected = isSelected,
            range = range,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = when (status) {
                DayStatus.Working -> formatDuration(timing.expectedDuration)
                DayStatus.Off -> stringResource(Res.string.schedule_day_off)
                DayStatus.Problem -> stringResource(Res.string.schedule_check_hours)
            },
            modifier = Modifier.width(TotalWidth.scaledWithFont()),
            style = MaterialTheme.typography.bodyMedium.merge(TabularFigures),
            color = when (status) {
                DayStatus.Working -> MaterialTheme.colorScheme.onSurface
                DayStatus.Off -> MaterialTheme.colorScheme.onSurfaceVariant
                DayStatus.Problem -> MaterialTheme.colorScheme.error
            },
            textAlign = TextAlign.End,
        )
    }
}

private val MinTouchTargetSize = 48.dp

@Composable
private fun DayTrack(
    startTime: LocalTime,
    endTime: LocalTime,
    breakDuration: Duration?,
    status: DayStatus,
    isSelected: Boolean,
    range: TimelineRange,
    modifier: Modifier = Modifier,
) {
    val shape = MaterialTheme.shapes.pill
    val indicatorColor = MaterialTheme.colorScheme.primary
    val breakColor = MaterialTheme.colorScheme.primaryContainer
    val trackColor = MaterialTheme.colorScheme.surfaceContainerHigh
    val dayOffOutlineColor = MaterialTheme.colorScheme.outline
    val problemOutlineColor = MaterialTheme.colorScheme.error
    val ringGapColor = MaterialTheme.colorScheme.surfaceContainerLowest

    // An effects spec never overshoots, so the alpha stays between 0 and 1.
    val workingAlpha by animateFloatAsState(
        targetValue = if (status == DayStatus.Working) 1f else 0f,
        animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
        label = "WorkingAlpha",
    )
    val dayOffAlpha by animateFloatAsState(
        targetValue = if (status == DayStatus.Off) 1f else 0f,
        animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
        label = "DayOffAlpha",
    )
    val problemAlpha by animateFloatAsState(
        targetValue = if (status == DayStatus.Problem) 1f else 0f,
        animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
        label = "ProblemAlpha",
    )
    val selectedFraction by animateFloatAsState(
        targetValue = if (isSelected) 1f else 0f,
        animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
        label = "SelectedFraction",
    )
    val shift = endTime - startTime
    val target = TrackBar(
        start = range.fractionOf(startTime),
        end = range.fractionOf(endTime),
        // Equal times would divide by zero, and an animation never reaches infinity.
        breakWidth = if (breakDuration == null || !shift.isPositive()) 0f else (breakDuration / shift).toFloat(),
    )
    // A day without hours has both times at midnight, so an empty bar has no place of its own: the bar
    // shrinks into, and grows out of, its start instead of sliding there.
    val barAnimatable = remember { Animatable(target, TrackBar.VectorConverter) }
    val barSpec = MaterialTheme.motionScheme.defaultSpatialSpec<TrackBar>()
    LaunchedEffect(target) {
        if (barAnimatable.value.isEmpty) {
            barAnimatable.snapTo(TrackBar(start = target.start, end = target.start, breakWidth = 0f))
        }
        barAnimatable.animateTo(
            targetValue = if (target.isEmpty) {
                TrackBar(start = barAnimatable.value.start, end = barAnimatable.value.start, breakWidth = 0f)
            } else {
                target
            },
            animationSpec = barSpec,
        )
    }
    val bar by barAnimatable.asState()

    Box(
        modifier = modifier
            .defaultMinSize(minHeight = TrackHeight)
            .drawWithCache {
                val trackOutline = shape.createOutline(size, layoutDirection, this)

                // The spring overshoots, so the bar is kept inside the track.
                val barStart = bar.start.coerceIn(0f, 1f)
                val barEnd = bar.end.coerceIn(barStart, 1f)
                val barInset = BarInset.toPx() * (1f - selectedFraction)
                val barTopLeft = Offset(x = size.width * barStart, y = barInset)
                val barSize = Size(
                    width = size.width * (barEnd - barStart),
                    height = size.height - barInset * 2f,
                )
                val barOutline = shape.createOutline(barSize, layoutDirection, this)

                val ringGap = RingGap.toPx() * selectedFraction
                val ringSpread = (RingGap + RingWidth).toPx() * selectedFraction
                val ringGapOutline = shape
                    .createOutline(
                        Size(barSize.width + ringGap * 2f, barSize.height + ringGap * 2f),
                        layoutDirection,
                        this,
                    )
                val ringOutline = shape
                    .createOutline(
                        Size(barSize.width + ringSpread * 2f, barSize.height + ringSpread * 2f),
                        layoutDirection,
                        this,
                    )

                val breakSize = Size(
                    width = (size.width * bar.breakWidth).coerceIn(0f, barSize.width),
                    height = size.height / 2f,
                )
                val breakOutline = shape.createOutline(breakSize, layoutDirection, this)

                val strokeWidth = OffDayBorderWidth.toPx()
                val borderOutline = shape.createOutline(
                    size = Size(size.width - strokeWidth, size.height - strokeWidth),
                    layoutDirection = layoutDirection,
                    density = this,
                )
                val dayOffStroke = Stroke(
                    width = strokeWidth,
                    pathEffect = PathEffect.dashPathEffect(
                        floatArrayOf(DashLength.toPx(), DashGap.toPx()),
                    ),
                )
                val problemStroke = Stroke(width = strokeWidth)

                onDrawBehind {
                    drawOutline(outline = trackOutline, color = trackColor, alpha = workingAlpha)
                    translate(strokeWidth / 2f, strokeWidth / 2f) {
                        drawOutline(
                            outline = borderOutline,
                            color = dayOffOutlineColor,
                            alpha = dayOffAlpha,
                            style = dayOffStroke,
                        )
                        drawOutline(
                            outline = borderOutline,
                            color = problemOutlineColor,
                            alpha = problemAlpha,
                            style = problemStroke,
                        )
                    }

                    // An empty bar would still show its ring.
                    if (ringSpread > 0f && barSize.width > 0f) {
                        translate(barTopLeft.x - ringSpread, barTopLeft.y - ringSpread) {
                            drawOutline(ringOutline, color = indicatorColor, alpha = workingAlpha)
                        }
                        translate(barTopLeft.x - ringGap, barTopLeft.y - ringGap) {
                            drawOutline(ringGapOutline, color = ringGapColor, alpha = workingAlpha)
                        }
                    }
                    translate(barTopLeft.x, barTopLeft.y) {
                        drawOutline(
                            outline = barOutline,
                            color = indicatorColor,
                            alpha = workingAlpha
                        )
                    }
                    translate(
                        left = barTopLeft.x + (barSize.width - breakSize.width) / 2f,
                        top = (size.height - breakSize.height) / 2f,
                    ) {
                        drawOutline(
                            outline = breakOutline,
                            color = breakColor,
                            alpha = workingAlpha
                        )
                    }
                }
            },
    )
}

private val TrackHeight = 28.dp
private val BarInset = 4.dp
private val RingGap = 3.dp
private val RingWidth = 2.dp

/** The working-hours bar of a [DayTrack], as fractions of the track's width. */
@Immutable
private data class TrackBar(
    val start: Float,
    val end: Float,
    val breakWidth: Float,
) {
    val isEmpty: Boolean get() = end <= start

    companion object {
        // A spring stops within 0.01 of its target. As a fraction that is a visible jump of 1% of
        // the track, so the bar is animated in thousandths.
        private const val VECTOR_SCALE = 1000f

        val VectorConverter = TwoWayConverter<TrackBar, AnimationVector3D>(
            convertToVector = {
                AnimationVector3D(
                    it.start * VECTOR_SCALE,
                    it.end * VECTOR_SCALE,
                    it.breakWidth * VECTOR_SCALE,
                )
            },
            convertFromVector = {
                TrackBar(
                    start = it.v1 / VECTOR_SCALE,
                    end = it.v2 / VECTOR_SCALE,
                    breakWidth = it.v3 / VECTOR_SCALE,
                )
            },
        )
    }
}

/** A small bar with its break mark: the mark's colour alone is too light to see on the card. */
@Composable
private fun BreakSwatch(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.background(MaterialTheme.colorScheme.primary, MaterialTheme.shapes.pill),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .size(width = BreakMarkWidth, height = BreakMarkHeight)
                .background(MaterialTheme.colorScheme.primaryContainer, MaterialTheme.shapes.pill),
        )
    }
}

private val BreakMarkWidth = 6.dp
private val BreakMarkHeight = 4.dp

@Composable
private fun Legend(modifier: Modifier = Modifier) {
    val swatch = Modifier.size(width = SwatchWidth, height = SwatchHeight)
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.smallIncreased),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        LegendItem(label = stringResource(Res.string.schedule_legend_working)) {
            Box(swatch.background(MaterialTheme.colorScheme.primary, MaterialTheme.shapes.pill))
        }
        LegendItem(label = stringResource(Res.string.schedule_legend_break)) { BreakSwatch(swatch) }
        LegendItem(label = stringResource(Res.string.schedule_day_off)) {
            val dayOffColor = MaterialTheme.colorScheme.outlineVariant
            Box(
                swatch.drawBehind {
                    val strokeWidth = OffDayBorderWidth.toPx()
                    val inset = strokeWidth / 2
                    drawRoundRect(
                        color = dayOffColor,
                        topLeft = Offset(inset, inset),
                        size = Size(size.width - strokeWidth, size.height - strokeWidth),
                        cornerRadius = CornerRadius(size.height / 2),
                        style = Stroke(
                            width = strokeWidth,
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(DashLength.toPx(), DashGap.toPx())),
                        ),
                    )
                },
            )
        }
    }
}

private val SwatchWidth = 14.dp
private val SwatchHeight = 8.dp

@Composable
private fun LegendItem(
    label: String,
    modifier: Modifier = Modifier,
    swatch: @Composable () -> Unit,
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.extraSmall),
    ) {
        swatch()
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun DayTimingEditSheetContent(
    day: DayOfWeek,
    timing: DayTiming,
    problem: WorkDayProblem?,
    isCopyAllowed: Boolean,
    onTimeEdit: (DayField, LocalTime) -> Unit,
    onBreakClick: () -> Unit,
    onCopyToClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var editingField by remember { mutableStateOf<DayField?>(null) }
    val expectedDuration = timing.expectedDuration
    val spacing = MaterialTheme.spacing

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(
                start = spacing.mediumIncreased,
                end = spacing.mediumIncreased,
                bottom = spacing.large,
            ),
        verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.smallIncreased),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = dayName(day),
                style = MaterialTheme.typography.titleLarge,
            )

            val spoken = stringResource(
                Res.string.schedule_day_expected,
                speakDuration(expectedDuration),
            )
            Text(
                text = stringResource(
                    Res.string.schedule_day_expected,
                    formatDuration(expectedDuration),
                ),
                modifier = Modifier.clearAndSetSemantics { contentDescription = spoken },
                style = MaterialTheme.typography.bodyMedium.merge(TabularFigures),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        val breakOrZero = timing.breakDuration.orZeroSeconds()
        val shapes = MaterialTheme.shapes
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(spacing.small),
        ) {
            ValueTile(
                label = stringResource(Res.string.schedule_start),
                value = timing.start.format(HourMinuteColonFormat),
                enabled = true,
                isError = problem == WorkDayProblem.EndNotAfterStart,
                shape = shapes.large.copy(
                    topEnd = shapes.extraSmall.topEnd,
                    bottomEnd = shapes.extraSmall.bottomEnd,
                ),
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                onClick = { editingField = DayField.Start },
                modifier = Modifier.weight(1f),
            )
            ValueTile(
                label = stringResource(Res.string.schedule_end),
                value = timing.end.format(HourMinuteColonFormat),
                enabled = true,
                isError = problem == WorkDayProblem.EndNotAfterStart,
                shape = shapes.extraSmall,
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                onClick = { editingField = DayField.End },
                modifier = Modifier.weight(1f),
            )
            ValueTile(
                label = stringResource(Res.string.schedule_break),
                value = when {
                    breakOrZero.isPositive() -> formatDuration(breakOrZero)
                    else -> stringResource(Res.string.schedule_break_none)
                },
                enabled = true,
                isError = problem == WorkDayProblem.BreakTooLong || problem == WorkDayProblem.NegativeBreak,
                shape = shapes.large.copy(
                    topStart = shapes.extraSmall.topStart,
                    bottomStart = shapes.extraSmall.bottomStart,
                ),
                containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                onClick = onBreakClick,
                modifier = Modifier.weight(1f),
            )
        }

        problem?.let {
            Text(
                text = stringResource(
                    when (it) {
                        WorkDayProblem.EndNotAfterStart -> Res.string.schedule_error_end_before_start
                        WorkDayProblem.BreakTooLong -> Res.string.schedule_error_break_too_long
                        WorkDayProblem.NegativeBreak -> Res.string.schedule_error_negative_break
                    },
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error,
            )
        }

        OutlinedButton(onClick = onCopyToClick, enabled = isCopyAllowed) {
            Icon(
                painter = painterResource(Res.drawable.ic_content_copy),
                contentDescription = null,
                modifier = Modifier.size(ButtonDefaults.IconSize),
            )

            Spacer(Modifier.width(ButtonDefaults.IconSpacing))

            Text(stringResource(Res.string.schedule_copy_to))
        }
    }

    editingField?.let { field ->
        AppTimePicker(
            initialTime = when (field) {
                DayField.Start -> timing.start
                DayField.End -> timing.end
            },
            onConfirm = { time ->
                onTimeEdit(field, time)
                editingField = null
            },
            onDismiss = { editingField = null },
            // The screen shows every time in 24 hours, whatever clock the device uses.
            is24Hour = true,
        )
    }
}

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
        modifier = modifier.heightIn(min = TileMinHeight),
        shape = shape,
        color = containerColor,
        contentColor = contentColor,
        border = if (isError) {
            BorderStroke(TileErrorBorderWidth, MaterialTheme.colorScheme.error)
        } else null,
    ) {
        Column(
            modifier = Modifier.padding(vertical = MaterialTheme.spacing.small),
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

private val TileMinHeight = 72.dp
private val TileErrorBorderWidth = 2.dp

/** Picks the break on two wheels or types it in minutes. [onConfirm] gets whole minutes. */
@Composable
private fun BreakDialog(
    day: DayOfWeek,
    timing: DayTiming,
    isTyping: Boolean,
    breakState: TextFieldState,
    onTypeClick: (Int) -> Unit,
    onPickClick: () -> Unit,
    onConfirm: (Int) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // The wheels' value is not kept through process death: they reopen at the draft's break
    // (REQ-SCHED-045). The typed text is the ViewModel's.
    var wheelMinutes by remember {
        mutableIntStateOf(
            timing.breakDuration.orZeroSeconds().inWholeMinutes.toInt().coerceAtLeast(0)
        )
    }
    val breakMinutes = if (isTyping) breakMinutesOf(breakState.text.toString()) else wheelMinutes
    val editedTiming = timing.copy(breakDuration = breakMinutes.minutes)
    val check = checkBreak(timing.start, timing.end, breakMinutes)

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = modifier,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.extraSmall)) {
                Text(
                    text = stringResource(Res.string.schedule_break),
                    style = MaterialTheme.typography.titleLarge,
                )
                Text(
                    text = stringResource(
                        Res.string.schedule_break_subtitle,
                        dayName(day),
                        timing.start.format(HourMinuteColonFormat),
                        timing.end.format(HourMinuteColonFormat),
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.medium),
            ) {
                if (isTyping) {
                    BreakTextField(
                        state = breakState,
                        modifier = Modifier.fillMaxWidth(),
                    )
                } else {
                    BreakWheels(
                        minutes = wheelMinutes,
                        shift = timing.end - timing.start,
                        onMinutesChange = { wheelMinutes = it },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                BreakNoteText(note = check.note, timing = editedTiming)
            }
        },
        confirmButton = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.extraSmall),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(
                    onClick = {
                        if (isTyping) {
                            // The wheels start from the typed minutes, so the value carries over.
                            wheelMinutes = breakMinutes
                            onPickClick()
                        } else {
                            onTypeClick(wheelMinutes)
                        }
                    },
                ) {
                    Icon(
                        painter = painterResource(
                            if (isTyping) Res.drawable.ic_schedule else Res.drawable.ic_keyboard,
                        ),
                        contentDescription = stringResource(
                            if (isTyping) Res.string.schedule_break_pick else Res.string.schedule_break_type,
                        ),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.weight(1f))
                TextButton(onClick = onDismiss) {
                    Text(stringResource(Res.string.schedule_time_cancel))
                }
                Button(
                    onClick = { onConfirm(breakMinutes) },
                    enabled = check.isOkEnabled,
                ) {
                    Text(stringResource(Res.string.schedule_time_ok))
                }
            }
        },
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    )
}

@Composable
private fun BreakTextField(
    state: TextFieldState,
    modifier: Modifier = Modifier,
) {
    OutlinedTextField(
        state = state,
        modifier = modifier,
        inputTransformation = {
            val typed = asCharSequence().toString()
            val kept = filterBreakInput(typed)
            if (kept != typed) replace(0, length, kept)
        },
        suffix = { Text(stringResource(Res.string.schedule_break_suffix)) },
        lineLimits = TextFieldLineLimits.SingleLine,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        shape = MaterialTheme.shapes.extraSmall,
    )
}

/** Hour and minute wheels that start at [minutes]; later changes to [minutes] don't move them. */
@Composable
private fun BreakWheels(
    minutes: Int,
    shift: Duration,
    onMinutesChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val initialMinutes = remember { minutes }
    val [hourOptions, minuteOptions, hourIndex, minuteIndex] = remember { breakWheelValues(shift, initialMinutes) }
    val hourState = rememberScrollFieldState(itemCount = hourOptions.size, index = hourIndex)
    val minuteState = rememberScrollFieldState(itemCount = minuteOptions.size, index = minuteIndex)

    val currentOnMinutesChange by rememberUpdatedState(onMinutesChange)
    LaunchedEffect(hourState, minuteState) {
        snapshotFlow {
            hourOptions[hourState.selectedOption] * MINUTES_PER_HOUR +
                    minuteOptions[minuteState.selectedOption]
        }.collect { currentOnMinutesChange(it) }
    }

    Box(
        modifier = modifier.height(WheelHeight),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(WheelSelectionHeight)
                .background(
                    color = MaterialTheme.colorScheme.tertiaryContainer,
                    shape = MaterialTheme.shapes.medium,
                ),
        )
        Row(
            modifier = Modifier
                .fillMaxSize()
                // Fades the content out towards its top and bottom edges. Without its own layer, the
                // mask would also erase what is drawn behind the content.
                .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                .drawWithCache {
                    // Only the alpha counts: DstIn keeps the content where the mask is opaque.
                    val mask = Brush.verticalGradient(
                        0f to Color.Transparent,
                        WheelFadeFraction to Color.Black,
                        1f - WheelFadeFraction to Color.Black,
                        1f to Color.Transparent,
                    )
                    onDrawWithContent {
                        drawContent()
                        drawRect(brush = mask, blendMode = BlendMode.DstIn)
                    }
                },
            horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.small),
        ) {
            BreakWheel(
                state = hourState,
                labels = hourOptions.map { it.toString() },
                spokenLabels = hourOptions.map {
                    pluralStringResource(Res.plurals.schedule_break_hours_spoken, it, it)
                },
                unit = stringResource(Res.string.schedule_break_hours_unit),
                description = stringResource(Res.string.schedule_break_hours),
                modifier = Modifier.weight(1f),
            )
            BreakWheel(
                state = minuteState,
                labels = minuteOptions.map { it.toString().padStart(2, '0') },
                spokenLabels = minuteOptions.map {
                    pluralStringResource(Res.plurals.schedule_break_minutes_spoken, it, it)
                },
                unit = stringResource(Res.string.schedule_break_suffix),
                description = stringResource(Res.string.schedule_break_minutes),
                modifier = Modifier.weight(1f),
            )
        }
    }
}

private val WheelHeight = 248.dp
private val WheelSelectionHeight = 64.dp

private const val WheelFadeFraction = 0.3f

/** One wheel of [labels], with [unit] beside the selected one. */
@Composable
private fun BreakWheel(
    state: ScrollFieldState,
    labels: List<String>,
    spokenLabels: List<String>,
    unit: String,
    description: String,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ScrollField(
            state = state,
            contentDescription = description,
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
            colors = ScrollFieldDefaults.colors(containerColor = Color.Transparent),
            fieldAccessibilityDescription = { index -> spokenLabels[index] },
            field = { index, selected, _ ->
                BreakWheelLabel(
                    text = labels[index],
                    selected = selected,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
        )

        Text(
            text = unit,
            modifier = Modifier
                .width(WheelUnitWidth)
                .padding(start = MaterialTheme.spacing.small)
                .clearAndSetSemantics {},
            color = MaterialTheme.colorScheme.onTertiaryContainer,
            softWrap = false,
            style = MaterialTheme.typography.titleSmall,
        )
    }
}

private val WheelUnitWidth = 52.dp

@Composable
private fun BreakWheelLabel(
    text: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
) {
    val selectedFraction by animateFloatAsState(
        targetValue = if (selected) 1f else 0f,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "WheelLabelSelectedFraction",
    )
    val color by animateColorAsState(
        targetValue = when {
            selected -> MaterialTheme.colorScheme.onTertiaryContainer
            else -> MaterialTheme.colorScheme.onSurfaceVariant
        },
        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "WheelLabelColor",
    )
    Text(
        text = text,
        modifier = modifier,
        color = color,
        // Beside the unit, which stays in place while the wheel turns.
        textAlign = TextAlign.End,
        softWrap = false,
        style = lerp(
            start = MaterialTheme.typography.titleLarge,
            stop = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.SemiBold),
            fraction = selectedFraction.coerceIn(0f, 1f),
        ).merge(TabularFigures),
    )
}

/** What the break leaves of the day in [timing], or why it doesn't fit. */
@Composable
private fun BreakNoteText(
    note: BreakNote?,
    timing: DayTiming,
    modifier: Modifier = Modifier,
) {
    val expectedDuration = timing.expectedDuration
    val text: String
    val spoken: String
    when (note) {
        BreakNote.EndBeforeStart -> {
            text = stringResource(Res.string.schedule_error_end_before_start)
            spoken = text
        }

        BreakNote.BreakTooLong -> {
            text = stringResource(Res.string.schedule_error_break_too_long)
            spoken = text
        }

        null -> {
            val noteRes = when {
                timing.breakDuration.orZeroSeconds().isPositive() -> Res.string.schedule_break_work_note
                else -> Res.string.schedule_break_work_note_none
            }
            text = stringResource(noteRes, formatDuration(expectedDuration))
            spoken = stringResource(noteRes, speakDuration(expectedDuration))
        }
    }
    Text(
        text = text,
        modifier = modifier.clearAndSetSemantics { contentDescription = spoken },
        color = if (note == null) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.error,
        style = MaterialTheme.typography.bodyMedium,
    )
}

@Composable
private fun DiscardDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = modifier,
        title = { Text(stringResource(Res.string.schedule_discard_title)) },
        text = { Text(stringResource(Res.string.schedule_discard_text)) },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(stringResource(Res.string.schedule_discard))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(Res.string.schedule_keep_editing))
            }
        },
    )
}

@Composable
private fun CopyDaysDialog(
    sourceDay: DayOfWeek,
    timing: DayTiming,
    targetDays: List<DayOfWeek>,
    togglePosition: Map<DayOfWeek, DayTogglePosition>,
    isConfirmEnabled: Boolean,
    onDayToggle: (DayOfWeek, Boolean) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = modifier,
        title = { Text(stringResource(Res.string.schedule_copy_title, dayName(sourceDay))) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.medium)) {
                val startText = timing.start.format(HourMinuteColonFormat)
                val endText = timing.end.format(HourMinuteColonFormat)
                val breakDuration = timing.breakDuration.orZeroSeconds()
                Text(
                    if (breakDuration.isPositive()) {
                        stringResource(Res.string.schedule_copy_summary, startText, endText, formatDuration(breakDuration))
                    } else {
                        stringResource(Res.string.schedule_copy_summary_no_break, startText, endText)
                    },
                )
                CopyTargetToggles(
                    targetDays = targetDays,
                    togglePosition = togglePosition,
                    onDayToggle = onDayToggle,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = onConfirm,
                enabled = isConfirmEnabled,
            ) {
                Text(stringResource(Res.string.schedule_copy_confirm))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(Res.string.schedule_time_cancel))
            }
        },
    )
}

@Composable
private fun CopyTargetToggles(
    targetDays: List<DayOfWeek>,
    togglePosition: Map<DayOfWeek, DayTogglePosition>,
    onDayToggle: (DayOfWeek, Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val groupLabel = stringResource(Res.string.schedule_copy_days_group)
    Row(
        modifier = modifier.semantics { contentDescription = groupLabel },
        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
    ) {
        targetDays.forEach { day ->
            val position = togglePosition.getValue(day)
            val dayName = dayName(day)
            ToggleButton(
                checked = position != DayTogglePosition.Unchecked,
                onCheckedChange = { onDayToggle(day, it) },
                modifier = Modifier
                    .weight(1f)
                    .semantics { contentDescription = dayName },
                shapes = when (position) {
                    DayTogglePosition.Unchecked -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                    DayTogglePosition.Leading -> ButtonGroupDefaults.connectedLeadingButtonShapes(
                        checkedShape = ButtonGroupDefaults.connectedLeadingButtonShape,
                    )

                    DayTogglePosition.Trailing -> ButtonGroupDefaults.connectedTrailingButtonShapes(
                        checkedShape = ButtonGroupDefaults.connectedTrailingButtonShape,
                    )

                    DayTogglePosition.Middle -> ButtonGroupDefaults.connectedMiddleButtonShapes(
                        checkedShape = MaterialTheme.shapes.extraSmall,
                    )
                },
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

private val PreviewWorkingDays = DayOfWeek.entries.filter { it < DayOfWeek.SATURDAY }.toSet()

private val PreviewTogglePositions = DayOfWeek.entries.associateWith { day ->
    when {
        day !in PreviewWorkingDays -> DayTogglePosition.Unchecked
        day == DayOfWeek.MONDAY -> DayTogglePosition.Leading
        day == DayOfWeek.FRIDAY -> DayTogglePosition.Trailing
        else -> DayTogglePosition.Middle
    }
}

private val PreviewDayTimingValue = DayTiming(
    start = LocalTime(9, 0),
    end = LocalTime(17, 0),
    breakDuration = 30.minutes,
)

private val PreviewState = ScheduleState(
    isLoading = false,
    weekTotal = 37.hours + 30.minutes,
    weekTotalParts = durationParts(37.hours + 30.minutes),
    effectiveFrom = LocalDate(2026, 12, 14),
    weekDays = DayOfWeek.entries,
    workingDayCount = PreviewWorkingDays.size,
    dayStatus = DayOfWeek.entries.associateWith { if (it in PreviewWorkingDays) DayStatus.Working else DayStatus.Off },
    dayTogglePosition = PreviewTogglePositions,
    dayTiming = DayOfWeek.entries.associateWith { PreviewDayTimingValue },
    hasChanges = true,
    isSaveEnabled = true,
)

@PreviewLightDark
@Composable
private fun ScheduleScreenContentPreview() {
    BareMinimumTheme {
        ScheduleScreenContent(
            state = PreviewState,
            breakState = rememberTextFieldState(),
            snackbarController = rememberSnackbarController(),
            onIntent = {},
        )
    }
}

@PreviewLightDark
@Composable
private fun ScheduleScreenNoChangesPreview() {
    BareMinimumTheme {
        ScheduleScreenContent(
            state = PreviewState.copy(hasChanges = false, isSaveEnabled = false),
            breakState = rememberTextFieldState(),
            snackbarController = rememberSnackbarController(),
            onIntent = {},
        )
    }
}

@PreviewLightDark
@Composable
private fun ScheduleScreenProblemPreview() {
    BareMinimumTheme {
        ScheduleScreenContent(
            state = PreviewState.copy(
                weekTotal = 30.hours,
                weekTotalParts = durationParts(30.hours),
                dayProblems = mapOf(DayOfWeek.TUESDAY to WorkDayProblem.EndNotAfterStart),
                dayStatus = PreviewState.dayStatus + (DayOfWeek.TUESDAY to DayStatus.Problem),
                isSaveEnabled = false,
            ),
            breakState = rememberTextFieldState(),
            snackbarController = rememberSnackbarController(),
            onIntent = {},
        )
    }
}

@PreviewLightDark
@Composable
private fun ScheduleScreenLoadingPreview() {
    BareMinimumTheme {
        ScheduleScreenContent(
            state = ScheduleState(isLoading = true),
            breakState = rememberTextFieldState(),
            snackbarController = rememberSnackbarController(),
            onIntent = {},
        )
    }
}

@PreviewLightDark
@Composable
private fun PreviewWorkingDayToggles() {
    BareMinimumTheme {
        WorkingDayToggles(
            weekDays = DayOfWeek.entries,
            dayTogglePosition = PreviewTogglePositions,
            onDayToggle = { _, _ -> },
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@PreviewLightDark
@Composable
private fun PreviewDayTrack() {
    BareMinimumTheme {
        Surface {
            Column {
                DayStatus.entries.forEach { status ->
                    DayTrack(
                        startTime = PreviewDayTimingValue.start,
                        endTime = PreviewDayTimingValue.end,
                        breakDuration = PreviewDayTimingValue.breakDuration,
                        status = status,
                        isSelected = false,
                        range = TimelineRange.Default,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(MaterialTheme.spacing.small),
                    )
                }
            }
        }
    }
}

@PreviewLightDark
@Composable
private fun PreviewSelectedTimelineRow() {
    BareMinimumTheme {
        Surface(color = MaterialTheme.colorScheme.surfaceContainerLowest) {
            TimelineRow(
                day = DayOfWeek.WEDNESDAY,
                timing = PreviewDayTimingValue,
                range = TimelineRange.Default,
                status = DayStatus.Working,
                isSelected = true,
                onClick = {},
                modifier = Modifier.padding(MaterialTheme.spacing.small),
            )
        }
    }
}

@PreviewLightDark
@Composable
private fun PreviewDayTimingEditSheetContent() {
    BareMinimumTheme {
        Surface(color = MaterialTheme.colorScheme.surfaceContainerLowest) {
            DayTimingEditSheetContent(
                day = DayOfWeek.WEDNESDAY,
                timing = PreviewDayTimingValue,
                problem = null,
                isCopyAllowed = true,
                onTimeEdit = { _, _ -> },
                onBreakClick = {},
                onCopyToClick = {},
                modifier = Modifier.padding(top = MaterialTheme.spacing.medium),
            )
        }
    }
}

@PreviewLightDark
@Composable
private fun DayTimingEditSheetProblemPreview() {
    BareMinimumTheme {
        Surface(color = MaterialTheme.colorScheme.surfaceContainerLowest) {
            DayTimingEditSheetContent(
                day = DayOfWeek.WEDNESDAY,
                timing = PreviewDayTimingValue.copy(end = LocalTime(8, 0)),
                problem = WorkDayProblem.EndNotAfterStart,
                isCopyAllowed = false,
                onTimeEdit = { _, _ -> },
                onBreakClick = {},
                onCopyToClick = {},
                modifier = Modifier.padding(top = MaterialTheme.spacing.medium),
            )
        }
    }
}

@PreviewLightDark
@Composable
private fun CopyDaysDialogPreview() {
    BareMinimumTheme {
        CopyDaysDialog(
            sourceDay = DayOfWeek.WEDNESDAY,
            timing = PreviewDayTimingValue,
            targetDays = DayOfWeek.entries - DayOfWeek.WEDNESDAY,
            togglePosition = togglePositions(
                DayOfWeek.entries - DayOfWeek.WEDNESDAY,
                setOf(DayOfWeek.MONDAY, DayOfWeek.TUESDAY),
            ),
            isConfirmEnabled = true,
            onDayToggle = { _, _ -> },
            onConfirm = {},
            onDismiss = {},
        )
    }
}

@PreviewLightDark
@Composable
private fun DiscardDialogPreview() {
    BareMinimumTheme {
        DiscardDialog(
            onConfirm = {},
            onDismiss = {},
        )
    }
}

@PreviewLightDark
@Composable
private fun BreakDialogPreview() {
    BareMinimumTheme {
        BreakDialog(
            day = DayOfWeek.WEDNESDAY,
            timing = PreviewDayTimingValue,
            isTyping = false,
            breakState = rememberTextFieldState(),
            onTypeClick = {},
            onPickClick = {},
            onConfirm = {},
            onDismiss = {},
        )
    }
}

@PreviewLightDark
@Composable
private fun BreakDialogTooLongPreview() {
    BareMinimumTheme {
        BreakDialog(
            day = DayOfWeek.WEDNESDAY,
            timing = DayTiming(
                start = LocalTime(9, 0),
                end = LocalTime(12, 0),
                breakDuration = 3.hours,
            ),
            isTyping = false,
            breakState = rememberTextFieldState(),
            onTypeClick = {},
            onPickClick = {},
            onConfirm = {},
            onDismiss = {},
        )
    }
}
