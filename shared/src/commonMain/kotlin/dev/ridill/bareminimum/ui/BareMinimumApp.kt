package dev.ridill.bareminimum.ui

import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteItem
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.ui.NavDisplay
import dev.ridill.bareminimum.feature.calendar.impl.navigation.calendarEntries
import dev.ridill.bareminimum.feature.settings.api.ScheduleRoute
import dev.ridill.bareminimum.feature.settings.impl.navigation.settingsEntries
import dev.ridill.bareminimum.feature.timer.impl.navigation.timerEntries
import dev.ridill.bareminimum.feature.timesheet.impl.navigation.timesheetEntries
import dev.ridill.bareminimum.navigation.Navigator
import dev.ridill.bareminimum.navigation.TopLevelDestination
import dev.ridill.bareminimum.navigation.rememberNavigationState
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/**
 * The app shell: the M3 Expressive adaptive navigation (a short bottom bar on phones, a wide
 * navigation rail on wider windows, chosen from the window size class)
 * around a `NavDisplay` that shows the selected tab's back stack.
 */
@Composable
fun BareMinimumApp(modifier: Modifier = Modifier) {
    val navigationState = rememberNavigationState()
    val navigator = remember(navigationState) { Navigator(navigationState) }

    val entryProvider = entryProvider {
        // The entry editor is not built yet, so tapping an entry does nothing for now.
        timerEntries(onOpenEntry = {})
        timesheetEntries()
        calendarEntries()
        settingsEntries(
            onOpenSchedule = { navigator.navigate(ScheduleRoute) },
            onBack = navigator::goBack,
        )
    }

    NavigationSuiteScaffold(
        modifier = modifier,
        navigationItems = {
            TopLevelDestination.entries.forEach { destination ->
                NavigationSuiteItem(
                    selected = destination.route == navigationState.topLevelRoute,
                    onClick = { navigator.navigate(destination.route) },
                    icon = { Icon(painterResource(destination.icon), contentDescription = null) },
                    label = { Text(stringResource(destination.label)) },
                )
            }
        },
    ) {
        NavDisplay(
            entries = navigationState.toDecoratedEntries(entryProvider),
            onBack = navigator::goBack,
        )
    }
}
