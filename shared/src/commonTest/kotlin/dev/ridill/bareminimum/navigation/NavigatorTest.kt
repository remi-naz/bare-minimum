package dev.ridill.bareminimum.navigation

import androidx.compose.runtime.mutableStateOf
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import dev.ridill.bareminimum.feature.calendar.api.CalendarRoute
import dev.ridill.bareminimum.feature.settings.api.ScheduleRoute
import dev.ridill.bareminimum.feature.settings.api.SettingsRoute
import dev.ridill.bareminimum.feature.timer.api.TimerRoute
import dev.ridill.bareminimum.feature.timesheet.api.TimesheetRoute
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

internal class NavigatorTest {

    private data object Detail : NavKey

    private data object DialogDetail : NavKey

    private val noDialogs: (NavKey) -> Boolean = { false }

    private fun state(): NavigationState {
        val tabs = listOf(TimerRoute, TimesheetRoute, CalendarRoute, SettingsRoute)
        return NavigationState(
            startRoute = TimerRoute,
            topLevelRoute = mutableStateOf(TimerRoute),
            backStacks = tabs.associateWith { NavBackStack(it) },
        )
    }

    /** T-TODAY-081 · REQ-TODAY-032 */
    @Test
    fun tToday081StartsOnTimerWithOnlyItsStackInUse() {
        val state = state()
        assertEquals(TimerRoute, state.topLevelRoute)
        assertEquals(listOf<NavKey>(TimerRoute), state.topLevelRoutesInUse)
    }

    @Test
    fun navigatingToATabSelectsItAndKeepsTheStartTabUnderIt() {
        val state = state()
        Navigator(state).navigate(CalendarRoute)
        assertEquals(CalendarRoute, state.topLevelRoute)
        assertEquals(listOf<NavKey>(TimerRoute, CalendarRoute), state.topLevelRoutesInUse)
    }

    @Test
    fun navigatingToANonTabRoutePushesOntoTheSelectedTab() {
        val state = state()
        val navigator = Navigator(state)
        navigator.navigate(TimesheetRoute)
        navigator.navigate(Detail)
        assertEquals(listOf<NavKey>(TimesheetRoute, Detail), state.backStacks.getValue(TimesheetRoute).toList())
        assertEquals(listOf<NavKey>(TimerRoute), state.backStacks.getValue(TimerRoute).toList())
    }

    @Test
    fun backPopsTheSelectedTabFirstThenReturnsToTheStartTab() {
        val state = state()
        val navigator = Navigator(state)
        navigator.navigate(SettingsRoute)
        navigator.navigate(Detail)

        navigator.goBack()
        assertEquals(SettingsRoute, state.topLevelRoute)
        assertEquals(listOf<NavKey>(SettingsRoute), state.backStacks.getValue(SettingsRoute).toList())

        navigator.goBack()
        assertEquals(TimerRoute, state.topLevelRoute)
    }

    @Test
    fun switchingTabsKeepsEachTabsStack() {
        val state = state()
        val navigator = Navigator(state)
        navigator.navigate(TimesheetRoute)
        navigator.navigate(Detail)
        navigator.navigate(CalendarRoute)
        navigator.navigate(TimesheetRoute)
        assertEquals(listOf<NavKey>(TimesheetRoute, Detail), state.backStacks.getValue(TimesheetRoute).toList())
    }

    @Test
    fun backAtTheStartTabRootDoesNothing() {
        val state = state()
        Navigator(state).goBack()
        assertEquals(TimerRoute, state.topLevelRoute)
        assertEquals(listOf<NavKey>(TimerRoute), state.backStacks.getValue(TimerRoute).toList())
    }

    @Test
    fun navigationShowsOnEveryTabRoot() {
        val state = state()
        val navigator = Navigator(state)
        listOf(TimerRoute, TimesheetRoute, CalendarRoute, SettingsRoute).forEach { tab ->
            navigator.navigate(tab)
            assertTrue(state.showsNavigation(noDialogs), "on $tab")
        }
    }

    @Test
    fun navigationHidesOnAPushedScreenAndReturnsOnBack() {
        val state = state()
        val navigator = Navigator(state)
        navigator.navigate(SettingsRoute)
        navigator.navigate(Detail)
        assertFalse(state.showsNavigation(noDialogs))

        navigator.goBack()
        assertTrue(state.showsNavigation(noDialogs))
    }

    @Test
    fun navigationStaysUnderAScreenShownAsADialog() {
        val state = state()
        val navigator = Navigator(state)
        navigator.navigate(DialogDetail)
        assertTrue(state.showsNavigation(isDialog = { it == DialogDetail }))
        assertFalse(state.showsNavigation(noDialogs))
    }

    @Test
    fun navigationHidesUnderADialogOpenedFromAPushedScreen() {
        val state = state()
        val navigator = Navigator(state)
        navigator.navigate(Detail)
        navigator.navigate(DialogDetail)
        assertFalse(state.showsNavigation(isDialog = { it == DialogDetail }))
    }

    @Test
    fun navigationFollowsTheSelectedTabsStack() {
        val state = state()
        val navigator = Navigator(state)
        navigator.navigate(TimesheetRoute)
        navigator.navigate(Detail)
        navigator.navigate(CalendarRoute)
        assertTrue(state.showsNavigation(noDialogs))
        navigator.navigate(TimesheetRoute)
        assertFalse(state.showsNavigation(noDialogs))
    }

    /** T-SCHED-054 · REQ-SCHED-031 */
    @Test
    fun tSched054TheScheduleOpensOnTheSettingsStackWithoutTheNavigationBar() {
        val state = state()
        val navigator = Navigator(state)
        navigator.navigate(SettingsRoute)

        navigator.navigate(ScheduleRoute)
        assertEquals(listOf<NavKey>(SettingsRoute, ScheduleRoute), state.backStacks.getValue(SettingsRoute).toList())
        assertEquals(SettingsRoute, state.topLevelRoute)
        assertFalse(state.showsNavigation(noDialogs))

        navigator.goBack()
        assertEquals(listOf<NavKey>(SettingsRoute), state.backStacks.getValue(SettingsRoute).toList())
        assertTrue(state.showsNavigation(noDialogs))
    }
}
