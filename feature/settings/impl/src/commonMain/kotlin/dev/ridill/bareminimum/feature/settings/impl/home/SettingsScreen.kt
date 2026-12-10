package dev.ridill.bareminimum.feature.settings.impl.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.ridill.bareminimum.core.designsystem.component.formatDuration
import dev.ridill.bareminimum.core.designsystem.component.speakDuration
import dev.ridill.bareminimum.core.designsystem.theme.BareMinimumTheme
import dev.ridill.bareminimum.feature.settings.impl.generated.resources.Res
import dev.ridill.bareminimum.feature.settings.impl.generated.resources.ic_chevron_right
import dev.ridill.bareminimum.feature.settings.impl.generated.resources.settings_schedule_none
import dev.ridill.bareminimum.feature.settings.impl.generated.resources.settings_schedule_summary
import dev.ridill.bareminimum.feature.settings.impl.generated.resources.settings_schedule_title
import dev.ridill.bareminimum.feature.settings.impl.generated.resources.settings_section_week
import dev.ridill.bareminimum.feature.settings.impl.generated.resources.settings_section_work_hours
import dev.ridill.bareminimum.feature.settings.impl.generated.resources.settings_title
import dev.ridill.bareminimum.feature.settings.impl.generated.resources.settings_week_starts_on
import dev.ridill.bareminimum.feature.settings.impl.generated.resources.settings_working_days
import dev.ridill.bareminimum.feature.settings.impl.ui.dayName
import dev.ridill.bareminimum.feature.settings.impl.ui.shortDayName
import kotlinx.datetime.DayOfWeek
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes

/** Gets the ViewModel and wires its effects. [onOpenSchedule] opens the schedule editor. */
@Composable
internal fun SettingsHomeRoute(
    onOpenSchedule: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel = koinViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val currentOnOpenSchedule by rememberUpdatedState(onOpenSchedule)
    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                SettingsEffect.OpenSchedule -> currentOnOpenSchedule()
            }
        }
    }
    SettingsScreen(uiState = uiState, onEvent = viewModel::onEvent, modifier = modifier)
}

/** The Settings tab's start screen. Stateless. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun SettingsScreen(
    uiState: SettingsUiState,
    onEvent: (SettingsEvent) -> Unit,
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
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = stringResource(Res.string.settings_title),
                modifier = Modifier
                    .padding(bottom = 8.dp)
                    .semantics { heading() },
                style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
            )
            SectionHeader(stringResource(Res.string.settings_section_work_hours))
            ScheduleRow(uiState = uiState, onClick = { onEvent(SettingsEvent.OpenSchedule) })
            SectionHeader(
                text = stringResource(Res.string.settings_section_week),
                modifier = Modifier.padding(top = 16.dp),
            )
            WeekStartCard(
                weekStart = uiState.weekStart,
                onSelect = { onEvent(SettingsEvent.SetWeekStart(it)) },
            )
        }
    }
}

/** Small uppercase section label, as in the design's Settings tab. */
@Composable
private fun SectionHeader(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text.uppercase(),
        modifier = modifier
            .padding(horizontal = 4.dp)
            .semantics { heading() },
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

/** "Work schedule" with "37h 30m a week · 5 working days"; opens the editor. */
@Composable
private fun ScheduleRow(uiState: SettingsUiState, onClick: () -> Unit) {
    val summary = scheduleSummary(uiState, spoken = false)
    val spokenSummary = scheduleSummary(uiState, spoken = true)
    val title = stringResource(Res.string.settings_schedule_title)
    Surface(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {
                contentDescription = "$title, $spokenSummary"
                role = Role.Button
            },
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
    ) {
        Row(
            modifier = Modifier
                .heightIn(min = 56.dp)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = summary,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Icon(
                painter = painterResource(Res.drawable.ic_chevron_right),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun scheduleSummary(uiState: SettingsUiState, spoken: Boolean): String {
    val days = uiState.workingDays.size
    if (days == 0) return stringResource(Res.string.settings_schedule_none)
    val total = if (spoken) speakDuration(uiState.weeklyExpected) else formatDuration(uiState.weeklyExpected)
    return stringResource(
        Res.string.settings_schedule_summary,
        total,
        pluralStringResource(Res.plurals.settings_working_days, days, days),
    )
}

/** "Week starts on" with a chip per weekday. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WeekStartCard(weekStart: DayOfWeek, onSelect: (DayOfWeek) -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = stringResource(Res.string.settings_week_starts_on),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            FlowRow(
                modifier = Modifier.selectableGroup(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                DayOfWeek.entries.forEach { day ->
                    val name = dayName(day)
                    FilterChip(
                        selected = day == weekStart,
                        onClick = { onSelect(day) },
                        label = { Text(shortDayName(day)) },
                        modifier = Modifier.semantics {
                            contentDescription = name
                            role = Role.RadioButton
                        },
                    )
                }
            }
        }
    }
}

private val MaxContentWidth = 600.dp

// Previews

private val DefaultState = SettingsUiState(
    isLoading = false,
    workingDays = listOf(
        DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY, DayOfWeek.FRIDAY,
    ),
    weeklyExpected = 37.hours + 30.minutes,
)

@Preview
@Composable
private fun SettingsScreenLoadingPreview() {
    BareMinimumTheme { SettingsScreen(uiState = SettingsUiState(), onEvent = {}) }
}

@Preview
@Composable
private fun SettingsScreenPreview() {
    BareMinimumTheme { SettingsScreen(uiState = DefaultState, onEvent = {}) }
}

@Preview
@Composable
private fun SettingsScreenDarkPreview() {
    BareMinimumTheme(darkTheme = true) { SettingsScreen(uiState = DefaultState, onEvent = {}) }
}

@Preview
@Composable
private fun SettingsScreenNoWorkingDaysPreview() {
    BareMinimumTheme {
        SettingsScreen(
            uiState = SettingsUiState(isLoading = false, weekStart = DayOfWeek.SUNDAY),
            onEvent = {},
        )
    }
}
