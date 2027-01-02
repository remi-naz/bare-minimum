package dev.ridill.bareminimum.feature.timer.impl.today

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColor
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.Transition
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.updateTransition
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.maxLengthTrim
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.ListItemShapes
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SplitButtonDefaults
import androidx.compose.material3.SplitButtonShapes
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.material3.ToggleButtonSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.SubcomposeLayout
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.layoutId
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastFirst
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.ridill.bareminimum.core.designsystem.format.HourMinuteColonFormat
import dev.ridill.bareminimum.core.designsystem.component.AppScaffold
import dev.ridill.bareminimum.core.designsystem.component.DurationText
import dev.ridill.bareminimum.core.designsystem.component.EntryRow
import dev.ridill.bareminimum.core.designsystem.component.ProgressMeter
import dev.ridill.bareminimum.core.designsystem.component.SnackbarController
import dev.ridill.bareminimum.core.designsystem.component.SnackbarType
import dev.ridill.bareminimum.core.designsystem.component.animation.AnimatedClockDuration
import dev.ridill.bareminimum.core.designsystem.component.formatDuration
import dev.ridill.bareminimum.core.designsystem.component.rememberSnackbarController
import dev.ridill.bareminimum.core.designsystem.component.speakDuration
import dev.ridill.bareminimum.core.designsystem.theme.BareMinimumTheme
import dev.ridill.bareminimum.core.designsystem.theme.pill
import dev.ridill.bareminimum.core.designsystem.theme.spacing
import dev.ridill.bareminimum.core.domain.calc.EntryRules
import dev.ridill.bareminimum.feature.timer.impl.generated.resources.Res
import dev.ridill.bareminimum.feature.timer.impl.generated.resources.ic_add
import dev.ridill.bareminimum.feature.timer.impl.generated.resources.ic_pause
import dev.ridill.bareminimum.feature.timer.impl.generated.resources.ic_play
import dev.ridill.bareminimum.feature.timer.impl.generated.resources.ic_stop
import dev.ridill.bareminimum.feature.timer.impl.generated.resources.today_add_manually
import dev.ridill.bareminimum.feature.timer.impl.generated.resources.today_break
import dev.ridill.bareminimum.feature.timer.impl.generated.resources.today_break_failed
import dev.ridill.bareminimum.feature.timer.impl.generated.resources.today_break_spoken
import dev.ridill.bareminimum.feature.timer.impl.generated.resources.today_clock_in
import dev.ridill.bareminimum.feature.timer.impl.generated.resources.today_clock_in_failed
import dev.ridill.bareminimum.feature.timer.impl.generated.resources.today_clock_out
import dev.ridill.bareminimum.feature.timer.impl.generated.resources.today_clock_out_failed
import dev.ridill.bareminimum.feature.timer.impl.generated.resources.today_clock_out_now
import dev.ridill.bareminimum.feature.timer.impl.generated.resources.today_earlier_clock_out
import dev.ridill.bareminimum.feature.timer.impl.generated.resources.today_earlier_clock_out_spoken
import dev.ridill.bareminimum.feature.timer.impl.generated.resources.today_entries_empty
import dev.ridill.bareminimum.feature.timer.impl.generated.resources.today_entries_empty_running
import dev.ridill.bareminimum.feature.timer.impl.generated.resources.today_entries_title
import dev.ridill.bareminimum.feature.timer.impl.generated.resources.today_entry_breaks
import dev.ridill.bareminimum.feature.timer.impl.generated.resources.today_extra
import dev.ridill.bareminimum.feature.timer.impl.generated.resources.today_extra_spoken
import dev.ridill.bareminimum.feature.timer.impl.generated.resources.today_fix_end_time
import dev.ridill.bareminimum.feature.timer.impl.generated.resources.today_keep_running
import dev.ridill.bareminimum.feature.timer.impl.generated.resources.today_long_running
import dev.ridill.bareminimum.feature.timer.impl.generated.resources.today_meter_of_expected
import dev.ridill.bareminimum.feature.timer.impl.generated.resources.today_meter_today
import dev.ridill.bareminimum.feature.timer.impl.generated.resources.today_meter_week
import dev.ridill.bareminimum.feature.timer.impl.generated.resources.today_no_hours_today
import dev.ridill.bareminimum.feature.timer.impl.generated.resources.today_no_hours_week
import dev.ridill.bareminimum.feature.timer.impl.generated.resources.today_note_counter
import dev.ridill.bareminimum.feature.timer.impl.generated.resources.today_note_failed
import dev.ridill.bareminimum.feature.timer.impl.generated.resources.today_note_label
import dev.ridill.bareminimum.feature.timer.impl.generated.resources.today_over
import dev.ridill.bareminimum.feature.timer.impl.generated.resources.today_resume
import dev.ridill.bareminimum.feature.timer.impl.generated.resources.today_resume_failed
import dev.ridill.bareminimum.feature.timer.impl.generated.resources.today_schedule_hint
import dev.ridill.bareminimum.feature.timer.impl.generated.resources.today_since_date
import dev.ridill.bareminimum.feature.timer.impl.generated.resources.today_since_yesterday
import dev.ridill.bareminimum.feature.timer.impl.generated.resources.today_status_break
import dev.ridill.bareminimum.feature.timer.impl.generated.resources.today_status_off
import dev.ridill.bareminimum.feature.timer.impl.generated.resources.today_status_on
import dev.ridill.bareminimum.feature.timer.impl.generated.resources.today_target_met
import dev.ridill.bareminimum.feature.timer.impl.generated.resources.today_to_go
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.format
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import kotlin.math.roundToInt
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

/**
 * Collects the ViewModel's state and events. Its own [SnackbarController] hosts Today's messages, so a
 * failed save's message goes away with this screen.
 */
@Composable
internal fun TodayRoute(
    viewModel: TodayViewModel,
    onOpenEntry: (Long) -> Unit,
    onAddEntry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbarController = rememberSnackbarController()
    val currentOnOpenEntry by rememberUpdatedState(onOpenEntry)
    val currentOnAddEntry by rememberUpdatedState(onAddEntry)
    LaunchedEffect(viewModel, snackbarController) {
        viewModel.events.collect { event ->
            when (event) {
                is TodayEvent.OpenEntry -> {
                    currentOnOpenEntry(event.id)
                }

                TodayEvent.AddEntry -> {
                    currentOnAddEntry()
                }

                is TodayEvent.SaveFailed -> {
                    snackbarController.showSnackbar(
                        message = when (event.action) {
                            TodayAction.ClockIn -> Res.string.today_clock_in_failed
                            TodayAction.ClockOut -> Res.string.today_clock_out_failed
                            TodayAction.StartBreak -> Res.string.today_break_failed
                            TodayAction.Resume -> Res.string.today_resume_failed
                            TodayAction.SaveNote -> Res.string.today_note_failed
                        },
                        type = SnackbarType.Error,
                    )
                }
            }
        }
    }
    TodayScreenContent(
        state = state,
        noteState = viewModel.noteState,
        snackbarController = snackbarController,
        onIntent = viewModel::onIntent,
        modifier = modifier,
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun TodayScreenContent(
    state: TodayState,
    noteState: TextFieldState,
    snackbarController: SnackbarController,
    onIntent: (TodayIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    AppScaffold(
        modifier = modifier,
        fullScreenLoading = state.isLoading,
        snackbarController = snackbarController,
    ) { padding ->
        Box(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize(),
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
                // Clocking out empties the since values while the banner is still folding away, so the
                // banner keeps the last values it had while it was visible.
                val lastBannerSince = remember {
                    mutableStateOf(BannerSince(state.runningSinceTime, state.runningSinceDay, state.runningSinceDate))
                }
                if (state.isLongRunningBannerVisible) {
                    lastBannerSince.value =
                        BannerSince(state.runningSinceTime, state.runningSinceDay, state.runningSinceDate)
                }
                val bannerSince = lastBannerSince.value
                AnimatedVisibility(
                    visible = state.isLongRunningBannerVisible,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut(),
                ) {
                    LongRunningBanner(
                        sinceTime = bannerSince.time,
                        sinceDay = bannerSince.day,
                        sinceDate = bannerSince.date,
                        onKeepRunningClick = { onIntent(TodayIntent.OnKeepRunningClick) },
                        onFixEndTimeClick = { onIntent(TodayIntent.OnFixEndTimeClick) },
                    )
                }
                ClockCard(
                    clockStatus = state.clockStatus,
                    runningSinceTime = state.runningSinceTime,
                    runningSinceDay = state.runningSinceDay,
                    runningSinceDate = state.runningSinceDate,
                    breakSinceTime = state.breakSinceTime,
                    breakSinceDay = state.breakSinceDay,
                    breakSinceDate = state.breakSinceDate,
                    workedClock = state.workedClock,
                    areClockButtonsEnabled = state.areClockButtonsEnabled,
                    earlyClockOut = state.earlyClockOut,
                    earlyClockOutTime = state.earlyClockOutTime,
                    earlyClockOutBanked = state.earlyClockOutBanked,
                    isScheduleHintVisible = state.isScheduleHintVisible,
                    noteState = noteState,
                    isNoteCounterVisible = state.isNoteCounterVisible,
                    onClockInClick = { onIntent(TodayIntent.OnClockInClick) },
                    onClockOutClick = { onIntent(TodayIntent.OnClockOutClick) },
                    onBreakClick = { onIntent(TodayIntent.OnBreakClick) },
                    onResumeClick = { onIntent(TodayIntent.OnResumeClick) },
                )
                val meterGap = MaterialTheme.spacing.smallIncreased
                Layout(
                    content = {
                        MeterCard(
                            title = stringResource(Res.string.today_meter_today),
                            worked = state.todayWorked,
                            expected = state.todayExpected,
                            difference = state.todayDifference,
                            status = state.todayMeterStatus,
                            isWavy = state.isTodayMeterWavy,
                            noHours = Res.string.today_no_hours_today,
                        )
                        MeterCard(
                            title = stringResource(Res.string.today_meter_week),
                            worked = state.weekWorked,
                            expected = state.weekExpected,
                            difference = state.weekDifference,
                            status = state.weekMeterStatus,
                            isWavy = state.isWeekMeterWavy,
                            noHours = Res.string.today_no_hours_week,
                            extraTime = state.extraTime,
                        )
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) { [today, week], constraints ->
                    val gap = meterGap.roundToPx()
                    val todayWidth = (constraints.maxWidth - gap) / 2
                    val weekWidth = constraints.maxWidth - gap - todayWidth
                    // Half the row cannot hold a card's text on a narrow screen or at a large font: words
                    // would break or be cut off (A11Y-TODAY-010). Only then the cards are stacked.
                    val isStacked = today.minIntrinsicWidth(constraints.maxHeight) > todayWidth ||
                            week.minIntrinsicWidth(constraints.maxHeight) > weekWidth
                    if (isStacked) {
                        val cardConstraints = constraints.copy(
                            minWidth = constraints.maxWidth,
                            minHeight = 0,
                        )
                        val todayPlaceable = today.measure(cardConstraints)
                        val weekPlaceable = week.measure(cardConstraints)
                        val weekY = todayPlaceable.height + gap
                        layout(constraints.maxWidth, weekY + weekPlaceable.height) {
                            todayPlaceable.placeRelative(0, 0)
                            weekPlaceable.placeRelative(0, weekY)
                        }
                    } else {
                        val height = maxOf(
                            today.minIntrinsicHeight(todayWidth),
                            week.minIntrinsicHeight(weekWidth),
                        )
                        val todayPlaceable = today.measure(Constraints.fixed(todayWidth, height))
                        val weekPlaceable = week.measure(Constraints.fixed(weekWidth, height))
                        layout(constraints.maxWidth, height) {
                            todayPlaceable.placeRelative(0, 0)
                            weekPlaceable.placeRelative(todayWidth + gap, 0)
                        }
                    }
                }
                TodayEntries(
                    entries = state.entries,
                    emptyListText = state.emptyListText,
                    onEntryClick = { onIntent(TodayIntent.OnEntryClick(it)) },
                    onAddManuallyClick = { onIntent(TodayIntent.OnAddManuallyClick) },
                )
            }
        }
    }
}

/** The status, the worked clock, the clock and break buttons, the earlier clock-out time, the hint and the note. */
@Composable
private fun ClockCard(
    clockStatus: ClockStatus,
    runningSinceTime: LocalTime?,
    runningSinceDay: SinceDay,
    runningSinceDate: LocalDate?,
    breakSinceTime: LocalTime?,
    breakSinceDay: SinceDay,
    breakSinceDate: LocalDate?,
    workedClock: Duration,
    areClockButtonsEnabled: Boolean,
    earlyClockOut: EarlyClockOutDisplay,
    earlyClockOutTime: LocalTime?,
    earlyClockOutBanked: Duration,
    isScheduleHintVisible: Boolean,
    noteState: TextFieldState,
    isNoteCounterVisible: Boolean,
    onClockInClick: () -> Unit,
    onClockOutClick: () -> Unit,
    onBreakClick: () -> Unit,
    onResumeClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier
                .animateContentSize()
                .padding(MaterialTheme.spacing.mediumIncreased),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.medium),
        ) {
            StatusPill(
                clockStatus = clockStatus,
                runningSinceTime = runningSinceTime,
                runningSinceDay = runningSinceDay,
                runningSinceDate = runningSinceDate,
                breakSinceTime = breakSinceTime,
                breakSinceDay = breakSinceDay,
                breakSinceDate = breakSinceDate,
            )
            // Ticks every second, but only the status pill is a live region (A11Y-TODAY-001).
            AnimatedClockDuration(
                duration = workedClock,
                style = MaterialTheme.typography.displayLarge,
                color = MaterialTheme.colorScheme.onSurface,
                unitStyle = MaterialTheme.typography.headlineSmall,
                unitColor = MaterialTheme.colorScheme.onSurfaceVariant,
                scalesToFit = true,
            )
            ClockButtons(
                clockStatus = clockStatus,
                enabled = areClockButtonsEnabled,
                onClockInClick = onClockInClick,
                onClockOutClick = onClockOutClick,
                onBreakClick = onBreakClick,
                onResumeClick = onResumeClick,
            )
            // The text stays as it was while it folds away, instead of emptying first (UI-TODAY-036).
            val lastEarlyClockOut = remember {
                mutableStateOf(EarlyClockOutShown(earlyClockOut, earlyClockOutTime, earlyClockOutBanked))
            }
            if (earlyClockOut != EarlyClockOutDisplay.Hidden) {
                lastEarlyClockOut.value = EarlyClockOutShown(earlyClockOut, earlyClockOutTime, earlyClockOutBanked)
            }
            val shownEarlyClockOut = lastEarlyClockOut.value
            AnimatedVisibility(
                visible = earlyClockOut != EarlyClockOutDisplay.Hidden,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut(),
            ) {
                EarlyClockOutText(
                    earlyClockOut = shownEarlyClockOut.display,
                    time = shownEarlyClockOut.time,
                    banked = shownEarlyClockOut.banked,
                )
            }
            if (isScheduleHintVisible) {
                Text(
                    text = stringResource(Res.string.today_schedule_hint),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
            NoteField(noteState = noteState, isCounterVisible = isNoteCounterVisible)
        }
    }
}

/** "Off the clock", "On the clock since 09:02" or "On break since 15:12". Announced when it changes. */
@Composable
private fun StatusPill(
    clockStatus: ClockStatus,
    runningSinceTime: LocalTime?,
    runningSinceDay: SinceDay,
    runningSinceDate: LocalDate?,
    breakSinceTime: LocalTime?,
    breakSinceDay: SinceDay,
    breakSinceDate: LocalDate?,
    modifier: Modifier = Modifier,
) {
    val text = when (clockStatus) {
        ClockStatus.OffTheClock -> stringResource(Res.string.today_status_off)
        ClockStatus.OnTheClock -> stringResource(
            Res.string.today_status_on,
            sinceLabel(runningSinceTime, runningSinceDay, runningSinceDate),
        )

        ClockStatus.OnBreak -> stringResource(
            Res.string.today_status_break,
            sinceLabel(breakSinceTime, breakSinceDay, breakSinceDate),
        )
    }
    val colors = MaterialTheme.colorScheme
    val [container, content] = when (clockStatus) {
        ClockStatus.OffTheClock -> colors.surfaceContainerHigh to colors.onSurfaceVariant
        ClockStatus.OnTheClock -> colors.primaryContainer to colors.onPrimaryContainer
        ClockStatus.OnBreak -> colors.tertiaryContainer to colors.onTertiaryContainer
    }
    Surface(
        modifier = modifier.semantics { liveRegion = LiveRegionMode.Polite },
        shape = MaterialTheme.shapes.pill,
        color = container,
        contentColor = content,
    ) {
        Row(
            modifier = Modifier.padding(
                horizontal = MaterialTheme.spacing.smallIncreased,
                vertical = MaterialTheme.spacing.small,
            ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.small),
        ) {
            Box(
                modifier = Modifier
                    .size(MaterialTheme.spacing.small)
                    .background(LocalContentColor.current, MaterialTheme.shapes.pill),
            )
            Text(text = text, style = MaterialTheme.typography.labelLarge)
        }
    }
}

/**
 * One split button. Off the clock it is a single pill, "Clock in". On the clock the pill turns red
 * and "Break" slides in from the end of the row; clocking out plays it in reverse (UI-TODAY-033).
 * Break and Resume change shape, colour, icon and label as one (UI-TODAY-034).
 *
 * Where the row is too narrow for both labels without breaking a word, as at 320 dp and 200% font
 * size, the two buttons are full-width pills, one above the other (A11Y-TODAY-010).
 */
@Composable
private fun ClockButtons(
    clockStatus: ClockStatus,
    enabled: Boolean,
    onClockInClick: () -> Unit,
    onClockOutClick: () -> Unit,
    onBreakClick: () -> Unit,
    onResumeClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val toggleButtonSize = ToggleButtonSize.Medium
    val isOnBreak = clockStatus == ClockStatus.OnBreak

    val breakSpoken =
        stringResource(if (isOnBreak) Res.string.today_resume else Res.string.today_break_spoken)

    // On break the entry still runs, so Clock out and Resume stay shown (UI-TODAY-025).
    val isOnTheClock = clockStatus != ClockStatus.OffTheClock
    val clockTransition = updateTransition(
        targetState = isOnTheClock,
        label = "ClockTransition",
    )

    val fadeSpec = MaterialTheme.motionScheme.fastEffectsSpec<Float>()
    val clockLabel =
        stringResource(if (isOnTheClock) Res.string.today_clock_out else Res.string.today_clock_in)
    val clockButton: @Composable (isStacked: Boolean) -> Unit = @Composable { isStacked ->
        // The toggle is only how the button changes shape. A screen reader would call it a checkbox
        // and add "checked", so it is read as a plain button with its label instead.
        Box(
            modifier = Modifier
                .layoutId(ClockButton)
                .clearAndSetSemantics {
                    role = Role.Button
                    contentDescription = clockLabel
                    onClick {
                        if (isOnTheClock) onClockOutClick() else onClockInClick()
                        true
                    }
                    if (!enabled) disabled()
                },
        ) {
            ToggleButton(
                checked = isOnTheClock,
                onCheckedChange = { if (it) onClockInClick() else onClockOutClick() },
                enabled = enabled,
                shapes = SplitButtonDefaults.leadingButtonShapesFor(toggleButtonSize.height).let { leading ->
                    val pill = ToggleButtonDefaults.shapesFor(toggleButtonSize)
                    if (isStacked) return@let pill.copy(checkedShape = pill.shape)
                    pill.copy(
                        checkedShape = leading.shape,
                        // On the clock the button is the leading half of a split button, so a press
                        // changes only its inner corners (UI-TODAY-037). Off the clock it is a pill and
                        // keeps the toggle's own pressed shape.
                        pressedShape = if (isOnTheClock) {
                            leading.pressedShape
                        } else {
                            pill.pressedShape
                        },
                    )
                },
                // A save takes a few frames (REQ-TODAY-004). Greying the buttons for that time made the
                // card flash on every tap, so disabled keeps the current colours and only stops taps.
                colors = ToggleButtonDefaults.colors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    disabledContainerColor = if (isOnTheClock) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.primary
                    },
                    disabledContentColor = if (isOnTheClock) {
                        MaterialTheme.colorScheme.onError
                    } else {
                        MaterialTheme.colorScheme.onPrimary
                    },
                    checkedContainerColor = MaterialTheme.colorScheme.error,
                    checkedContentColor = MaterialTheme.colorScheme.onError,
                ),
                modifier = Modifier.fillMaxSize(),
            ) {
                AnimatedContent(
                    targetState = isOnTheClock,
                    transitionSpec = { fadeIn(fadeSpec) togetherWith fadeOut(fadeSpec) },
                    label = "ClockButtonContent",
                ) { isOn ->
                    if (isOn) {
                        ButtonContent(
                            icon = Res.drawable.ic_stop,
                            label = stringResource(Res.string.today_clock_out),
                        )
                    } else {
                        ButtonContent(
                            icon = Res.drawable.ic_play,
                            label = stringResource(Res.string.today_clock_in),
                        )
                    }
                }
            }
        }
    }

    val breakButton: @Composable (clockTransition: Transition<Boolean>, isStacked: Boolean) -> Unit =
        @Composable { clockTransition, isStacked ->
            val colorSpec = MaterialTheme.motionScheme.fastEffectsSpec<Color>()
            // Amber for Break, light green for Resume (UI-TODAY-024, UI-TODAY-025).
            val breakTransition =
                updateTransition(targetState = isOnBreak, label = "BreakTransition")
            val breakContainerColor by breakTransition.animateColor(
                label = "BreakContainerColor",
                transitionSpec = { colorSpec },
                targetValueByState = {
                    if (it) MaterialTheme.colorScheme.primaryContainer
                    else MaterialTheme.colorScheme.tertiary
                },
            )
            val breakContentColor by breakTransition.animateColor(
                label = "BreakContentColor",
                transitionSpec = { colorSpec },
                targetValueByState = {
                    if (it) MaterialTheme.colorScheme.onPrimaryContainer
                    else MaterialTheme.colorScheme.onTertiary
                },
            )

            val alphaSpec = MaterialTheme.motionScheme.fastEffectsSpec<Float>()
            val breakAlpha = clockTransition.animateFloat(
                transitionSpec = { alphaSpec },
                label = "BreakAlpha",
                targetValueByState = { if (it) 1f else 0f },
            )

            SplitButtonDefaults.TrailingButton(
                checked = isOnBreak,
                onCheckedChange = { if (it) onBreakClick() else onResumeClick() },
                enabled = enabled,
                shapes = if (isStacked) {
                    val pill = ToggleButtonDefaults.shapesFor(toggleButtonSize)
                    SplitButtonShapes(
                        shape = pill.shape,
                        pressedShape = pill.pressedShape,
                        checkedShape = pill.shape,
                    )
                } else {
                    SplitButtonDefaults.trailingButtonShapesFor(toggleButtonSize.height)
                },
                // Disabled keeps the current colours, as on the clock button.
                colors = ButtonDefaults.buttonColors(
                    containerColor = breakContainerColor,
                    contentColor = breakContentColor,
                    disabledContainerColor = breakContainerColor,
                    disabledContentColor = breakContentColor,
                ),
                modifier = Modifier
                    .heightIn(min = toggleButtonSize.height)
                    // The checked overload gives the button a toggle state, which a screen reader
                    // would add to "Start break" or "Resume". Read it as a plain button instead.
                    .clearAndSetSemantics {
                        role = Role.Button
                        contentDescription = breakSpoken
                        onClick {
                            if (isOnBreak) onResumeClick() else onBreakClick()
                            true
                        }
                        if (!enabled) disabled()
                    }
                    .graphicsLayer {
                        // The spring dips below 0 and rises above 1; alpha only takes 0 to 1.
                        alpha = breakAlpha.value.coerceIn(0f, 1f)
                    }
                    .layoutId(BreakButton),
            ) {
                // The button's own description is read; the visible label would be read a second time.
                AnimatedContent(
                    modifier = Modifier.clearAndSetSemantics {},
                    targetState = isOnBreak,
                    transitionSpec = { fadeIn(fadeSpec) togetherWith fadeOut(fadeSpec) },
                    label = "BreakButtonContent",
                ) { onBreak ->
                    if (onBreak) {
                        ButtonContent(
                            icon = Res.drawable.ic_play,
                            label = stringResource(Res.string.today_resume),
                        )
                    } else {
                        ButtonContent(
                            icon = Res.drawable.ic_pause,
                            label = stringResource(Res.string.today_break),
                        )
                    }
                }
            }
        }

    val translationSpec = MaterialTheme.motionScheme.fastSpatialSpec<Float>()
    val breakTranslationFraction = clockTransition.animateFloat(
        transitionSpec = { translationSpec },
        label = "BreakTranslationSpec",
        targetValueByState = { if (it) 1f else 0f },
    )

    // Measured but never placed, so they are not drawn, read or tapped. Break holds both of its labels
    // to keep the buttons where they are when it turns into Resume.
    val sizingButtons = @Composable {
        ToggleButton(checked = true, onCheckedChange = {}, enabled = false) {
            ButtonContent(
                icon = Res.drawable.ic_stop,
                label = stringResource(Res.string.today_clock_out),
            )
        }
        SplitButtonDefaults.TrailingButton(checked = false, onCheckedChange = {}, enabled = false) {
            Box {
                ButtonContent(
                    icon = Res.drawable.ic_pause,
                    label = stringResource(Res.string.today_break),
                )
                ButtonContent(
                    icon = Res.drawable.ic_play,
                    label = stringResource(Res.string.today_resume),
                )
            }
        }
    }

    val spacing = SplitButtonDefaults.Spacing
    val stackedSpacing = MaterialTheme.spacing.small
    // The buttons' shapes depend on whether they fit side by side, so that is measured before they are
    // composed.
    SubcomposeLayout(modifier = modifier.fillMaxWidth()) { rowConstraints ->
        val [clockSizing, breakSizing] = subcompose(ClockButtonsSlot.Sizing, sizingButtons)
        // A label wraps only between words, so Clock out needs room for its longest one.
        val sideBySideWidth = clockSizing.minIntrinsicWidth(rowConstraints.maxHeight) +
                spacing.roundToPx() +
                breakSizing.maxIntrinsicWidth(rowConstraints.maxHeight)
        val isStacked = sideBySideWidth > rowConstraints.maxWidth

        val buttons = subcompose(ClockButtonsSlot.Buttons) {
            Layout(
                content = {
                    clockButton(isStacked)
                    breakButton(clockTransition, isStacked)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = toggleButtonSize.height)
                    // Break slides in from past the row's end; clipping makes it appear from the edge.
                    .clipToBounds(),
            ) { measurables, constraints ->
                val fraction = breakTranslationFraction.value
                // The row fills the card, so its width is bounded; the fallback only keeps a preview in
                // an unbounded parent from failing.
                val rowWidth =
                    if (constraints.hasBoundedWidth) constraints.maxWidth else constraints.minWidth
                // The spring overshoots past both ends. Above 1 Break slides a little further in, which
                // keeps the bounce as it opens; below 0 a width would be negative, so the fraction stops
                // at 0.
                val shown = fraction.coerceAtLeast(0f)

                val breakMeasurable = measurables.fastFirst { it.layoutId == BreakButton }
                val clockMeasurable = measurables.fastFirst { it.layoutId == ClockButton }

                if (isStacked) {
                    val buttonHeight = maxOf(
                        clockMeasurable.minIntrinsicHeight(rowWidth),
                        breakMeasurable.minIntrinsicHeight(rowWidth),
                        toggleButtonSize.height.roundToPx(),
                    )
                    val buttonConstraints = Constraints.fixed(rowWidth, buttonHeight)
                    val clockPlaceable = clockMeasurable.measure(buttonConstraints)
                    val breakPlaceable = breakMeasurable.measure(buttonConstraints)
                    val breakY = buttonHeight + stackedSpacing.roundToPx()
                    // The row grows downwards and uncovers Break, as it does from the end side by side.
                    val openedHeight = (breakY * shown).roundToInt()
                    return@Layout layout(width = rowWidth, height = buttonHeight + openedHeight) {
                        clockPlaceable.placeRelative(0, 0)
                        // Unplaced while hidden, as in the row below.
                        if (shown > 0f) breakPlaceable.placeRelative(0, breakY)
                    }
                }

                // Break takes the width its label needs, but never more than the row.
                val breakButtonWidth = breakMeasurable
                    .maxIntrinsicWidth(constraints.maxHeight)
                    .coerceAtMost(rowWidth)
                val spacingPx = (spacing.toPx() * shown).roundToInt()
                // The spring's overshoot can push Break past the row; a width must not go negative.
                val clockButtonWidth =
                    (rowWidth - spacingPx - (breakButtonWidth * shown).roundToInt()).coerceAtLeast(0)
                // Both share the taller one's height, so a label that wraps at a large font is never cut
                // off (A11Y-TODAY-010).
                val totalHeight = maxOf(
                    breakMeasurable.minIntrinsicHeight(breakButtonWidth),
                    clockMeasurable.minIntrinsicHeight(clockButtonWidth),
                ).coerceIn(constraints.minHeight, constraints.maxHeight)

                val breakButtonPlaceable =
                    breakMeasurable.measure(Constraints.fixed(breakButtonWidth, totalHeight))
                val clockButtonPlaceable =
                    clockMeasurable.measure(Constraints.fixed(clockButtonWidth, totalHeight))
                layout(width = rowWidth, height = totalHeight) {
                    clockButtonPlaceable.placeRelative(0, 0)
                    // Left unplaced while hidden, so a screen reader and touch cannot reach Break off
                    // the clock.
                    if (shown > 0f) {
                        val breakButtonX = (rowWidth - (breakButtonWidth * fraction)).roundToInt()
                        breakButtonPlaceable.placeRelative(breakButtonX, 0)
                    }
                }
            }
        }.first().measure(rowConstraints)
        layout(buttons.width, buttons.height) { buttons.placeRelative(0, 0) }
    }
}

private enum class ClockButtonsSlot { Sizing, Buttons }

private const val ClockButton = "ClockButton"
private const val BreakButton = "BreakButton"

@Composable
private fun ButtonContent(
    icon: org.jetbrains.compose.resources.DrawableResource,
    label: String,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(ButtonDefaults.MediumIconSpacing),
    ) {
        Icon(
            painter = painterResource(icon),
            contentDescription = null,
            modifier = Modifier.size(SplitButtonDefaults.MediumTrailingButtonIconSize),
        )
        Text(text = label, style = MaterialTheme.typography.titleMedium)
    }
}

/** "You can clock out at 16:55, 17m early", or "You can clock out now". */
@Composable
private fun EarlyClockOutText(
    earlyClockOut: EarlyClockOutDisplay,
    time: LocalTime?,
    banked: Duration,
    modifier: Modifier = Modifier,
) {
    val text = when (earlyClockOut) {
        EarlyClockOutDisplay.Hidden -> return
        EarlyClockOutDisplay.At -> stringResource(
            Res.string.today_earlier_clock_out,
            time?.format(HourMinuteColonFormat).orEmpty(),
            formatDuration(banked),
        )

        EarlyClockOutDisplay.Now -> stringResource(Res.string.today_clock_out_now)
    }
    val spoken = when (earlyClockOut) {
        EarlyClockOutDisplay.At -> stringResource(
            Res.string.today_earlier_clock_out_spoken,
            time?.format(HourMinuteColonFormat).orEmpty(),
            speakDuration(banked),
        )

        EarlyClockOutDisplay.Hidden,
        EarlyClockOutDisplay.Now,
            -> text
    }
    Text(
        text = text,
        modifier = modifier.semantics { contentDescription = spoken },
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
    )
}

@Composable
private fun NoteField(
    noteState: TextFieldState,
    isCounterVisible: Boolean,
    modifier: Modifier = Modifier,
) {
    TextField(
        state = noteState,
        modifier = modifier.fillMaxWidth(),
        inputTransformation = InputTransformation.maxLengthTrim(EntryRules.MAX_NOTE_LENGTH),
        label = { Text(stringResource(Res.string.today_note_label)) },
        lineLimits = TextFieldLineLimits.SingleLine,
        supportingText = if (isCounterVisible) {
            {
                Text(
                    stringResource(
                        Res.string.today_note_counter,
                        noteState.text.length,
                        EntryRules.MAX_NOTE_LENGTH,
                    ),
                )
            }
        } else {
            null
        },
    )
}

/** Worked vs expected for today or the week, with "1h 42m to go", "35m over" or "Target met". */
@Composable
private fun MeterCard(
    title: String,
    worked: Duration,
    expected: Duration,
    difference: Duration,
    status: MeterStatus,
    isWavy: Boolean,
    noHours: StringResource,
    modifier: Modifier = Modifier,
    extraTime: Duration? = null,
) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier
                .padding(MaterialTheme.spacing.medium)
                .semantics(mergeDescendants = true) {},
            verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.small),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.small),
            ) {
                Text(
                    text = title,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (extraTime != null) {
                    // Keeps the pill's text on one line in the card's minimum width.
                    ExtraTimePill(extraTime, modifier = Modifier.width(IntrinsicSize.Max))
                }
            }
            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.extraSmall),
            ) {
                DurationText(
                    duration = worked,
                    // Takes its full width before "of 7h 30m" gets the rest, so the card's minimum
                    // width has to count all of it, not only its longest word.
                    modifier = Modifier.width(IntrinsicSize.Max),
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                if (status != MeterStatus.NotScheduled) {
                    val spokenExpected =
                        stringResource(Res.string.today_meter_of_expected, speakDuration(expected))
                    Text(
                        text = stringResource(
                            Res.string.today_meter_of_expected,
                            formatDuration(expected),
                        ),
                        modifier = Modifier.semantics { contentDescription = spokenExpected },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            ProgressMeter(
                worked = worked,
                expected = expected,
                // The wavy bar asks for 240 dp by default but draws at any width, so it must not count
                // in the card's minimum width. Otherwise the cards would stack whenever the clock runs.
                modifier = Modifier.layout { measurable, constraints ->
                    val placeable = measurable.measure(constraints)
                    layout(if (constraints.hasBoundedWidth) placeable.width else 0, placeable.height) {
                        placeable.placeRelative(0, 0)
                    }
                },
                isWavy = isWavy,
            )
            MeterDifference(status = status, difference = difference, noHours = noHours)
        }
    }
}

/** The green "+17m" in the corner of the week meter. */
@Composable
private fun ExtraTimePill(extraTime: Duration, modifier: Modifier = Modifier) {
    val spoken = stringResource(Res.string.today_extra_spoken, speakDuration(extraTime))
    Surface(
        modifier = modifier.clearAndSetSemantics { contentDescription = spoken },
        shape = MaterialTheme.shapes.pill,
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
    ) {
        Text(
            text = stringResource(Res.string.today_extra, formatDuration(extraTime)),
            modifier = Modifier.padding(
                horizontal = MaterialTheme.spacing.small,
                vertical = MaterialTheme.spacing.extraSmall,
            ),
            style = MaterialTheme.typography.labelLarge,
        )
    }
}

@Composable
private fun MeterDifference(
    status: MeterStatus,
    difference: Duration,
    noHours: StringResource,
    modifier: Modifier = Modifier,
) {
    val [text, spoken] = when (status) {
        MeterStatus.NotScheduled -> stringResource(noHours).let { it to it }
        MeterStatus.ToGo -> stringResource(Res.string.today_to_go, formatDuration(difference)) to
                stringResource(Res.string.today_to_go, speakDuration(difference))

        MeterStatus.Over -> stringResource(Res.string.today_over, formatDuration(difference)) to
                stringResource(Res.string.today_over, speakDuration(difference))

        MeterStatus.Met -> stringResource(Res.string.today_target_met).let { it to it }
    }
    Text(
        text = text,
        modifier = modifier.semantics { contentDescription = spoken },
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurface,
    )
}

@Composable
private fun TodayEntries(
    entries: List<TodayEntryUi>,
    emptyListText: TodayEmptyListText?,
    onEntryClick: (Long) -> Unit,
    onAddManuallyClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val initialIds = remember { entries.mapTo(mutableSetOf()) { it.id } }
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.smallIncreased),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(Res.string.today_entries_title),
                modifier = Modifier
                    .weight(1f)
                    .semantics { heading() },
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            TextButton(
                onClick = onAddManuallyClick,
                shapes = ButtonDefaults.shapes(),
            ) {
                Icon(
                    painter = painterResource(Res.drawable.ic_add),
                    contentDescription = null,
                    modifier = Modifier.size(ButtonDefaults.IconSize),
                )
                Spacer(Modifier.width(MaterialTheme.spacing.extraSmall))
                Text(stringResource(Res.string.today_add_manually))
            }
        }
        when (emptyListText) {
            null -> {
                Column(verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)) {
                    entries.forEachIndexed { index, entry ->
                        key(entry.id) {
                            // Entries already listed when the screen opened appear at once; a new one slides in.
                            val visibleState = remember {
                                MutableTransitionState(entry.id in initialIds).apply {
                                    targetState = true
                                }
                            }
                            AnimatedVisibility(
                                visibleState = visibleState,
                                enter = expandVertically() + slideInVertically() + fadeIn(),
                            ) {
                                EntryCard(
                                    entry = entry,
                                    shapes = ListItemDefaults.segmentedShapes(index, entries.size),
                                    onClick = { onEntryClick(entry.id) },
                                )
                            }
                        }
                    }
                }
            }

            TodayEmptyListText.ClockInToStart -> {
                EmptyEntries(stringResource(Res.string.today_entries_empty))
            }

            TodayEmptyListText.NoneStartedToday -> {
                EmptyEntries(stringResource(Res.string.today_entries_empty_running))
            }
        }
    }
}

@Composable
private fun EntryCard(
    entry: TodayEntryUi,
    shapes: ListItemShapes,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    EntryRow(
        start = entry.start.format(HourMinuteColonFormat),
        end = entry.end?.format(HourMinuteColonFormat),
        duration = entry.worked,
        onClick = onClick,
        modifier = modifier,
        shapes = shapes,
        note = entry.note,
        endsNextDay = entry.endsNextDay,
        isEdited = entry.isEdited,
        breaks = if (entry.breakCount > 0) {
            pluralStringResource(
                Res.plurals.today_entry_breaks,
                entry.breakCount,
                entry.breakCount,
                formatDuration(entry.breakTime),
            )
        } else {
            ""
        },
        colors = ListItemDefaults.segmentedColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
        breaksSpoken = if (entry.breakCount > 0) {
            pluralStringResource(
                Res.plurals.today_entry_breaks,
                entry.breakCount,
                entry.breakCount,
                speakDuration(entry.breakTime),
            )
        } else {
            ""
        },
        showsChevron = true,
    )
}

@Composable
private fun EmptyEntries(text: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(MaterialTheme.spacing.mediumIncreased),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

/** "Still clocked in since yesterday 18:40?" with Keep running and Fix end time. */
@Composable
private fun LongRunningBanner(
    sinceTime: LocalTime?,
    sinceDay: SinceDay,
    sinceDate: LocalDate?,
    onKeepRunningClick: () -> Unit,
    onFixEndTimeClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.errorContainer,
        contentColor = MaterialTheme.colorScheme.onErrorContainer,
    ) {
        Column(
            modifier = Modifier.padding(MaterialTheme.spacing.medium),
            verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.smallIncreased),
        ) {
            Text(
                text = stringResource(
                    Res.string.today_long_running,
                    sinceLabel(sinceTime, sinceDay, sinceDate),
                ),
                style = MaterialTheme.typography.bodyLarge,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.small)) {
                OutlinedButton(
                    onClick = onKeepRunningClick,
                    shapes = ButtonDefaults.shapes(),
                    modifier = Modifier.weight(1f),
                ) {
                    Text(stringResource(Res.string.today_keep_running))
                }
                Button(
                    onClick = onFixEndTimeClick,
                    shapes = ButtonDefaults.shapes(),
                    modifier = Modifier.weight(1f),
                ) {
                    Text(stringResource(Res.string.today_fix_end_time))
                }
            }
        }
    }
}

private data class EarlyClockOutShown(
    val display: EarlyClockOutDisplay,
    val time: LocalTime?,
    val banked: Duration,
)

private data class BannerSince(val time: LocalTime?, val day: SinceDay, val date: LocalDate?)

/** `09:02`, `yesterday 18:40` or `2026-12-07 18:40` (UI-TODAY-004). */
@Composable
private fun sinceLabel(time: LocalTime?, day: SinceDay, date: LocalDate?): String {
    val formatted = time?.format(HourMinuteColonFormat).orEmpty()
    return when (day) {
        SinceDay.Today -> formatted
        SinceDay.Yesterday -> stringResource(Res.string.today_since_yesterday, formatted)
        SinceDay.Earlier -> stringResource(
            Res.string.today_since_date,
            date?.toString().orEmpty(),
            formatted,
        )
    }
}

private val MaxContentWidth = 600.dp

// Previews

private val PreviewEntries = listOf(
    TodayEntryUi(
        id = 1,
        start = LocalTime(9, 2),
        end = LocalTime(12, 30),
        endsNextDay = false,
        worked = 3.hours + 28.minutes,
        note = "Planning",
        breakCount = 0,
        breakTime = Duration.ZERO,
        isEdited = false,
    ),
    TodayEntryUi(
        id = 2,
        start = LocalTime(13, 10),
        end = null,
        endsNextDay = false,
        worked = 2.hours + 20.minutes,
        note = "Code review",
        breakCount = 1,
        breakTime = 8.minutes,
        isEdited = false,
    ),
)

private val RunningState = TodayState(
    isLoading = false,
    clockStatus = ClockStatus.OnTheClock,
    runningSinceTime = LocalTime(13, 10),
    workedClock = 5.hours + 48.minutes + 12.seconds,
    todayWorked = 5.hours + 48.minutes + 12.seconds,
    todayExpected = 7.hours + 30.minutes,
    todayDifference = 1.hours + 42.minutes,
    todayMeterStatus = MeterStatus.ToGo,
    isTodayMeterWavy = true,
    weekWorked = 21.hours + 5.minutes,
    weekExpected = 37.hours + 30.minutes,
    weekDifference = 16.hours + 25.minutes,
    weekMeterStatus = MeterStatus.ToGo,
    isWeekMeterWavy = true,
    extraTime = 17.minutes,
    earlyClockOut = EarlyClockOutDisplay.At,
    earlyClockOutTime = LocalTime(16, 55),
    earlyClockOutBanked = 17.minutes,
    entries = PreviewEntries,
    areClockButtonsEnabled = true,
)

@Preview
@Composable
private fun TodayScreenContentPreview() {
    BareMinimumTheme {
        TodayScreenContent(
            state = RunningState,
            noteState = TextFieldState("Code review"),
            snackbarController = rememberSnackbarController(),
            onIntent = {},
        )
    }
}

@Preview
@Composable
private fun TodayScreenLoadingPreview() {
    BareMinimumTheme {
        TodayScreenContent(
            state = TodayState(),
            noteState = TextFieldState(),
            snackbarController = rememberSnackbarController(),
            onIntent = {},
        )
    }
}

@Preview
@Composable
private fun TodayScreenFirstLaunchPreview() {
    BareMinimumTheme {
        TodayScreenContent(
            state = TodayState(
                isLoading = false,
                todayExpected = 7.hours + 30.minutes,
                todayDifference = 7.hours + 30.minutes,
                todayMeterStatus = MeterStatus.ToGo,
                weekExpected = 37.hours + 30.minutes,
                weekDifference = 37.hours + 30.minutes,
                weekMeterStatus = MeterStatus.ToGo,
                emptyListText = TodayEmptyListText.ClockInToStart,
                isScheduleHintVisible = true,
                areClockButtonsEnabled = true,
            ),
            noteState = TextFieldState(),
            snackbarController = rememberSnackbarController(),
            onIntent = {},
        )
    }
}

@Preview
@Composable
private fun TodayScreenOnBreakPreview() {
    BareMinimumTheme {
        TodayScreenContent(
            state = RunningState.copy(
                clockStatus = ClockStatus.OnBreak,
                breakSinceTime = LocalTime(15, 12),
                isTodayMeterWavy = false,
                isWeekMeterWavy = false,
            ),
            noteState = TextFieldState("Code review"),
            snackbarController = rememberSnackbarController(),
            onIntent = {},
        )
    }
}

@Preview
@Composable
private fun TodayScreenDarkPreview() {
    BareMinimumTheme(darkTheme = true) {
        TodayScreenContent(
            state = RunningState,
            noteState = TextFieldState("Code review"),
            snackbarController = rememberSnackbarController(),
            onIntent = {},
        )
    }
}

@Preview
@Composable
private fun TodayScreenLongRunningPreview() {
    BareMinimumTheme {
        TodayScreenContent(
            state = RunningState.copy(
                runningSinceTime = LocalTime(18, 40),
                runningSinceDay = SinceDay.Yesterday,
                isLongRunningBannerVisible = true,
                extraTime = null,
                earlyClockOut = EarlyClockOutDisplay.Hidden,
                todayWorked = Duration.ZERO,
                entries = emptyList(),
                emptyListText = TodayEmptyListText.NoneStartedToday,
            ),
            noteState = TextFieldState(),
            snackbarController = rememberSnackbarController(),
            onIntent = {},
        )
    }
}

@Preview(widthDp = 320, heightDp = 1600, fontScale = 2f)
@Composable
private fun TodayScreenNarrowLargeFontPreview() {
    BareMinimumTheme {
        TodayScreenContent(
            state = RunningState,
            noteState = TextFieldState("Code review"),
            snackbarController = rememberSnackbarController(),
            onIntent = {},
        )
    }
}

@Preview(widthDp = 320, heightDp = 1600, fontScale = 2f)
@Composable
private fun TodayScreenNarrowLargeFontOnBreakPreview() {
    BareMinimumTheme {
        TodayScreenContent(
            state = RunningState.copy(
                clockStatus = ClockStatus.OnBreak,
                breakSinceTime = LocalTime(15, 12),
                isTodayMeterWavy = false,
                isWeekMeterWavy = false,
            ),
            noteState = TextFieldState("Code review"),
            snackbarController = rememberSnackbarController(),
            onIntent = {},
        )
    }
}
