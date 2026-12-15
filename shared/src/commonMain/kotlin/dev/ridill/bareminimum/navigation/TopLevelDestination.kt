package dev.ridill.bareminimum.navigation

import androidx.navigation3.runtime.NavKey
import bareminimum.shared.generated.resources.Res
import bareminimum.shared.generated.resources.ic_calendar
import bareminimum.shared.generated.resources.ic_settings
import bareminimum.shared.generated.resources.ic_timer
import bareminimum.shared.generated.resources.ic_timesheet
import bareminimum.shared.generated.resources.tab_calendar
import bareminimum.shared.generated.resources.tab_settings
import bareminimum.shared.generated.resources.tab_timer
import bareminimum.shared.generated.resources.tab_timesheet
import dev.ridill.bareminimum.feature.calendar.api.CalendarRoute
import dev.ridill.bareminimum.feature.settings.api.SettingsRoute
import dev.ridill.bareminimum.feature.timer.api.TimerRoute
import dev.ridill.bareminimum.feature.timesheet.api.TimesheetRoute
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.StringResource

/** The bottom bar tabs, in display order. Each tab keeps its own back stack. */
internal enum class TopLevelDestination(
    val route: NavKey,
    val label: StringResource,
    val icon: DrawableResource,
) {
    Timer(TimerRoute, Res.string.tab_timer, Res.drawable.ic_timer),
    Timesheet(TimesheetRoute, Res.string.tab_timesheet, Res.drawable.ic_timesheet),
    Calendar(CalendarRoute, Res.string.tab_calendar, Res.drawable.ic_calendar),
    Settings(SettingsRoute, Res.string.tab_settings, Res.drawable.ic_settings),
    ;

    companion object {
        /** The tab the app opens on, and the one the user always exits through. */
        val Start: TopLevelDestination = Timer
    }
}
