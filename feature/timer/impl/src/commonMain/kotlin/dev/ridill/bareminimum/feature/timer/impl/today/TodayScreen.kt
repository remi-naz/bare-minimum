package dev.ridill.bareminimum.feature.timer.impl.today

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.maxLengthTrim
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SplitButtonDefaults
import androidx.compose.material3.SplitButtonLayout
import androidx.compose.material3.SplitButtonShapes
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.ridill.bareminimum.core.designsystem.component.DurationText
import dev.ridill.bareminimum.core.designsystem.component.EntryRow
import dev.ridill.bareminimum.core.designsystem.component.ProgressMeter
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
import kotlinx.datetime.format.char
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

/**
 * Collects the ViewModel's state and events, and shows [TodayScreenContent]. A failed save shows in
 * the app's [snackbarHostState].
 */
@Composable
internal fun TodayRoute(
    viewModel: TodayViewModel,
    snackbarHostState: SnackbarHostState,
    onOpenEntry: (Long) -> Unit,
    onAddEntry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    // Not the shell's controller: the message goes away with this screen.
    val snackbarController = rememberSnackbarController(snackbarHostState)
    val currentOnOpenEntry by rememberUpdatedState(onOpenEntry)
    val currentOnAddEntry by rememberUpdatedState(onAddEntry)
    LaunchedEffect(viewModel, snackbarController) {
        viewModel.events.collect { event ->
            when (event) {
                is TodayEvent.OpenEntry -> currentOnOpenEntry(event.id)
                TodayEvent.AddEntry -> currentOnAddEntry()
                is TodayEvent.SaveFailed -> snackbarController.showSnackbar(
                    message = event.action.failureMessage(),
                    type = SnackbarType.Error,
                )
            }
        }
    }
    TodayScreenContent(
        state = state,
        noteState = viewModel.noteState,
        onIntent = viewModel::onIntent,
        modifier = modifier,
    )
}

private fun TodayAction.failureMessage(): StringResource = when (this) {
    TodayAction.ClockIn -> Res.string.today_clock_in_failed
    TodayAction.ClockOut -> Res.string.today_clock_out_failed
    TodayAction.StartBreak -> Res.string.today_break_failed
    TodayAction.Resume -> Res.string.today_resume_failed
    TodayAction.SaveNote -> Res.string.today_note_failed
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun TodayScreenContent(
    state: TodayState,
    noteState: TextFieldState,
    onIntent: (TodayIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter,
    ) {
        if (state.isLoading) {
            LoadingIndicator(modifier = Modifier.align(Alignment.Center))
            return@Box
        }
        Column(
            modifier = Modifier
                .widthIn(max = MaxContentWidth)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(
                    horizontal = MaterialTheme.spacing.screenPadding,
                    vertical = MaterialTheme.spacing.screenVerticalPadding,
                ),
            verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.sectionGap),
        ) {
            // Clocking out empties the since values while the banner is still folding away.
            val bannerSince = rememberLastWhile(
                isCurrent = state.isLongRunningBannerVisible,
                value = BannerSince(state.runningSinceTime, state.runningSinceDay, state.runningSinceDate),
            )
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
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.smallIncreased),
            ) {
                MeterCard(
                    title = stringResource(Res.string.today_meter_today),
                    worked = state.todayWorked,
                    expected = state.todayExpected,
                    difference = state.todayDifference,
                    status = state.todayMeterStatus,
                    isWavy = state.isTodayMeterWavy,
                    noHours = Res.string.today_no_hours_today,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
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
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                )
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
            val shownEarlyClockOut = rememberLastWhile(
                isCurrent = earlyClockOut != EarlyClockOutDisplay.Hidden,
                value = EarlyClockOutShown(earlyClockOut, earlyClockOutTime, earlyClockOutBanked),
            )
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
    val (container, content) = when (clockStatus) {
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
                    .size(StatusDotSize)
                    .background(LocalContentColor.current, MaterialTheme.shapes.pill),
            )
            Text(text = text, style = MaterialTheme.typography.labelLarge)
        }
    }
}

/**
 * One split button. Off the clock it is a single pill, "Clock in". On the clock the pill turns red,
 * splits, and "Break" slides open from the end; clocking out plays it in reverse (UI-TODAY-033).
 * Break and Resume change shape, colour and label as one (UI-TODAY-034).
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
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
    val isOffTheClock = clockStatus == ClockStatus.OffTheClock
    val isOnBreak = clockStatus == ClockStatus.OnBreak
    val colors = MaterialTheme.colorScheme
    val height = SplitButtonDefaults.MediumContainerHeight
    val fadeSpec = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()
    val colorSpec = MaterialTheme.motionScheme.defaultEffectsSpec<Color>()
    val shapeSpec = MaterialTheme.motionScheme.defaultSpatialSpec<Dp>()

    // The inner corners are round while the button is whole, and square off when it splits.
    val leadingInnerCorner by animateDpAsState(
        targetValue = if (isOffTheClock) FullCorner else InnerCorner,
        animationSpec = shapeSpec,
        label = "LeadingInnerCorner",
    )
    val trailingInnerCorner by animateDpAsState(
        targetValue = if (isOnBreak) FullCorner else InnerCorner,
        animationSpec = shapeSpec,
        label = "TrailingInnerCorner",
    )
    val spacing by animateDpAsState(
        targetValue = if (isOffTheClock) 0.dp else SplitButtonDefaults.Spacing,
        animationSpec = shapeSpec,
        label = "ClockButtonsSpacing",
    )
    val leadingContainer by animateColorAsState(
        targetValue = if (isOffTheClock) colors.primary else colors.error,
        animationSpec = colorSpec,
        label = "LeadingContainer",
    )
    val leadingContent by animateColorAsState(
        targetValue = if (isOffTheClock) colors.onPrimary else colors.onError,
        animationSpec = colorSpec,
        label = "LeadingContent",
    )
    val trailingContainer by animateColorAsState(
        targetValue = if (isOnBreak) colors.primaryContainer else colors.tertiary,
        animationSpec = colorSpec,
        label = "TrailingContainer",
    )
    val trailingContent by animateColorAsState(
        targetValue = if (isOnBreak) colors.onPrimaryContainer else colors.onTertiary,
        animationSpec = colorSpec,
        label = "TrailingContent",
    )
    val breakSpoken = stringResource(if (isOnBreak) Res.string.today_resume else Res.string.today_break_spoken)

    SplitButtonLayout(
        modifier = modifier.fillMaxWidth(),
        spacing = spacing,
        leadingButton = {
            SplitButtonDefaults.LeadingButton(
                onClick = if (isOffTheClock) onClockInClick else onClockOutClick,
                // Fills the width the break button leaves, so the pair spans the row (UI-TODAY-024).
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = ClockButtonHeight),
                enabled = enabled,
                shapes = SplitButtonShapes(
                    shape = leadingShape(innerCorner = leadingInnerCorner),
                    // Pressed, the corners tighten (UI-TODAY-037).
                    pressedShape = if (isOffTheClock) {
                        RoundedCornerShape(PressedCorner)
                    } else {
                        leadingShape(innerCorner = PressedCorner)
                    },
                    checkedShape = null,
                ),
                colors = ButtonDefaults.buttonColors(containerColor = leadingContainer, contentColor = leadingContent),
                contentPadding = SplitButtonDefaults.leadingButtonContentPaddingFor(height),
            ) {
                AnimatedContent(
                    targetState = isOffTheClock,
                    transitionSpec = { fadeIn(fadeSpec) togetherWith fadeOut(fadeSpec) },
                    label = "ClockButtonContent",
                ) { isOff ->
                    if (isOff) {
                        ButtonContent(icon = Res.drawable.ic_play, label = stringResource(Res.string.today_clock_in))
                    } else {
                        ButtonContent(icon = Res.drawable.ic_stop, label = stringResource(Res.string.today_clock_out))
                    }
                }
            }
        },
        trailingButton = {
            AnimatedVisibility(
                visible = !isOffTheClock,
                enter = expandHorizontally(
                    animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
                    expandFrom = Alignment.End,
                ) + fadeIn(fadeSpec),
                exit = shrinkHorizontally(
                    animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
                    shrinkTowards = Alignment.End,
                ) + fadeOut(fadeSpec),
            ) {
                SplitButtonDefaults.TrailingButton(
                    onClick = if (isOnBreak) onResumeClick else onBreakClick,
                    modifier = Modifier
                        .heightIn(min = ClockButtonHeight)
                        .semantics { contentDescription = breakSpoken },
                    enabled = enabled,
                    shapes = SplitButtonShapes(
                        shape = trailingShape(innerCorner = trailingInnerCorner),
                        pressedShape = trailingShape(innerCorner = PressedCorner),
                        checkedShape = null,
                    ),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = trailingContainer,
                        contentColor = trailingContent,
                    ),
                    contentPadding = SplitButtonDefaults.trailingButtonContentPaddingFor(height),
                ) {
                    AnimatedContent(
                        targetState = isOnBreak,
                        transitionSpec = { fadeIn(fadeSpec) togetherWith fadeOut(fadeSpec) },
                        label = "BreakButtonContent",
                    ) { onBreak ->
                        if (onBreak) {
                            ButtonContent(icon = Res.drawable.ic_play, label = stringResource(Res.string.today_resume))
                        } else {
                            ButtonContent(icon = Res.drawable.ic_pause, label = stringResource(Res.string.today_break))
                        }
                    }
                }
            }
        },
    )
}

private fun leadingShape(innerCorner: Dp) = RoundedCornerShape(
    topStart = FullCorner,
    bottomStart = FullCorner,
    topEnd = innerCorner.coerceAtLeast(0.dp),
    bottomEnd = innerCorner.coerceAtLeast(0.dp),
)

private fun trailingShape(innerCorner: Dp) = RoundedCornerShape(
    topStart = innerCorner.coerceAtLeast(0.dp),
    bottomStart = innerCorner.coerceAtLeast(0.dp),
    topEnd = FullCorner,
    bottomEnd = FullCorner,
)

@Composable
private fun ButtonContent(
    icon: org.jetbrains.compose.resources.DrawableResource,
    label: String,
    modifier: Modifier = Modifier,
) {
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        Icon(
            painter = painterResource(icon),
            contentDescription = null,
            modifier = Modifier.size(ButtonIconSize),
        )
        Spacer(Modifier.width(MaterialTheme.spacing.small))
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
            time?.format(TimeFormat).orEmpty(),
            formatDuration(banked),
        )
        EarlyClockOutDisplay.Now -> stringResource(Res.string.today_clock_out_now)
    }
    val spoken = when (earlyClockOut) {
        EarlyClockOutDisplay.At -> stringResource(
            Res.string.today_earlier_clock_out_spoken,
            time?.format(TimeFormat).orEmpty(),
            speakDuration(banked),
        )
        else -> text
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
    OutlinedTextField(
        state = noteState,
        modifier = modifier.fillMaxWidth(),
        inputTransformation = InputTransformation.maxLengthTrim(EntryRules.MAX_NOTE_LENGTH),
        label = { Text(stringResource(Res.string.today_note_label)) },
        lineLimits = TextFieldLineLimits.SingleLine,
        shape = MaterialTheme.shapes.extraSmall,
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
                if (extraTime != null) ExtraTimePill(extraTime)
            }
            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.extraSmall),
            ) {
                DurationText(
                    duration = worked,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                if (status != MeterStatus.NotScheduled) {
                    val spokenExpected = stringResource(Res.string.today_meter_of_expected, speakDuration(expected))
                    Text(
                        text = stringResource(Res.string.today_meter_of_expected, formatDuration(expected)),
                        modifier = Modifier.semantics { contentDescription = spokenExpected },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            ProgressMeter(worked = worked, expected = expected, isWavy = isWavy)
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
    val (text, spoken) = when (status) {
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
                modifier = Modifier.heightIn(min = TouchTargetHeight),
                shapes = ButtonDefaults.shapes(),
            ) {
                Icon(
                    painter = painterResource(Res.drawable.ic_add),
                    contentDescription = null,
                    modifier = Modifier.size(AddIconSize),
                )
                Spacer(Modifier.width(MaterialTheme.spacing.extraSmall))
                Text(stringResource(Res.string.today_add_manually))
            }
        }
        when (emptyListText) {
            null -> Column(verticalArrangement = Arrangement.spacedBy(EntryGap)) {
                entries.forEach { entry ->
                    key(entry.id) {
                        // Entries already listed when the screen opened appear at once; a new one slides in.
                        val visibleState = remember {
                            MutableTransitionState(entry.id in initialIds).apply { targetState = true }
                        }
                        AnimatedVisibility(
                            visibleState = visibleState,
                            enter = expandVertically() + slideInVertically() + fadeIn(),
                        ) {
                            EntryCard(entry = entry, onClick = { onEntryClick(entry.id) })
                        }
                    }
                }
            }
            TodayEmptyListText.ClockInToStart -> EmptyEntries(stringResource(Res.string.today_entries_empty))
            TodayEmptyListText.NoneStartedToday -> EmptyEntries(stringResource(Res.string.today_entries_empty_running))
        }
    }
}

@Composable
private fun EntryCard(entry: TodayEntryUi, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        EntryRow(
            start = entry.start.format(TimeFormat),
            end = entry.end?.format(TimeFormat),
            duration = entry.worked,
            onClick = onClick,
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
                text = stringResource(Res.string.today_long_running, sinceLabel(sinceTime, sinceDay, sinceDate)),
                style = MaterialTheme.typography.bodyLarge,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.small)) {
                OutlinedButton(
                    onClick = onKeepRunningClick,
                    shapes = ButtonDefaults.shapes(),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = TouchTargetHeight),
                ) {
                    Text(stringResource(Res.string.today_keep_running))
                }
                Button(
                    onClick = onFixEndTimeClick,
                    shapes = ButtonDefaults.shapes(),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = TouchTargetHeight),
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

/**
 * [value] while [isCurrent], then the last value it had while current. A part that folds away keeps
 * showing what it showed, so its text does not change or empty during the exit.
 */
@Composable
private fun <T> rememberLastWhile(isCurrent: Boolean, value: T): T {
    val last = remember { mutableStateOf(value) }
    if (isCurrent) last.value = value
    return last.value
}

/** `09:02`, `yesterday 18:40` or `2026-12-07 18:40` (UI-TODAY-004). */
@Composable
private fun sinceLabel(time: LocalTime?, day: SinceDay, date: LocalDate?): String {
    val formatted = time?.format(TimeFormat).orEmpty()
    return when (day) {
        SinceDay.Today -> formatted
        SinceDay.Yesterday -> stringResource(Res.string.today_since_yesterday, formatted)
        SinceDay.Earlier -> stringResource(Res.string.today_since_date, date?.toString().orEmpty(), formatted)
    }
}

private val TimeFormat = LocalTime.Format {
    hour()
    char(':')
    minute()
}

private val MaxContentWidth = 600.dp
private val ClockButtonHeight = 56.dp
private val TouchTargetHeight = 48.dp
private val StatusDotSize = 8.dp
private val ButtonIconSize = 20.dp
private val AddIconSize = 18.dp
private val EntryGap = 2.dp

// The corner sizes of the split button: 4 dp inner, 12 dp inner when pressed, half the 56 dp height for round.
private val InnerCorner = 4.dp
private val PressedCorner = 12.dp
private val FullCorner = 28.dp

// Previews

private val PreviewEntries = listOf(
    TodayEntryUi(1, LocalTime(9, 2), LocalTime(12, 30), false, 3.hours + 28.minutes, "Planning", 0, Duration.ZERO, false),
    TodayEntryUi(2, LocalTime(13, 10), null, false, 2.hours + 20.minutes, "Code review", 1, 8.minutes, false),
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
        TodayScreenContent(state = RunningState, noteState = TextFieldState("Code review"), onIntent = {})
    }
}

@Preview
@Composable
private fun TodayScreenLoadingPreview() {
    BareMinimumTheme {
        TodayScreenContent(state = TodayState(), noteState = TextFieldState(), onIntent = {})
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
            onIntent = {},
        )
    }
}

@Preview
@Composable
private fun TodayScreenDarkPreview() {
    BareMinimumTheme(darkTheme = true) {
        TodayScreenContent(state = RunningState, noteState = TextFieldState("Code review"), onIntent = {})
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
            onIntent = {},
        )
    }
}
