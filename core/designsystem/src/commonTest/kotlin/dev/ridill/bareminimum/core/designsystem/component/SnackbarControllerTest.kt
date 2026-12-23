package dev.ridill.bareminimum.core.designsystem.component

import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

@OptIn(ExperimentalCoroutinesApi::class)
internal class SnackbarControllerTest {

    private val hostState = SnackbarHostState()

    private val showing: MessageSnackbarVisuals?
        get() = hostState.currentSnackbarData?.visuals as MessageSnackbarVisuals?

    private fun TestScope.controller() = SnackbarController(hostState, backgroundScope)

    @Test
    fun showsTheMessageWithItsOptions() = runTest {
        controller().showSnackbar(
            message = "Failed",
            type = SnackbarType.Error,
            actionLabel = "Retry",
            withDismissAction = true,
            duration = SnackbarDuration.Indefinite,
        )
        runCurrent()

        assertEquals(
            MessageSnackbarVisuals(
                message = "Failed",
                type = SnackbarType.Error,
                actionLabel = "Retry",
                withDismissAction = true,
                duration = SnackbarDuration.Indefinite,
            ),
            showing,
        )
    }

    @Test
    fun messageWithAnActionStaysLongerByDefault() = runTest {
        val controller = controller()

        controller.showSnackbar(message = "Saved")
        runCurrent()
        assertEquals(SnackbarDuration.Short, showing?.duration)

        controller.showSnackbar(message = "Deleted", actionLabel = "Undo")
        runCurrent()
        assertEquals(SnackbarDuration.Long, showing?.duration)
    }

    @Test
    fun newMessageReplacesTheOneShowingWithoutAResultForIt() = runTest {
        val controller = controller()
        val results = mutableListOf<Pair<String, SnackbarResult>>()

        controller.showSnackbar(message = "First", onResult = { results += "First" to it })
        runCurrent()
        controller.showSnackbar(message = "Second", onResult = { results += "Second" to it })
        runCurrent()
        assertEquals("Second", showing?.message)

        hostState.currentSnackbarData?.dismiss()
        runCurrent()
        assertNull(showing)
        assertEquals(listOf("Second" to SnackbarResult.Dismissed), results)
    }

    @Test
    fun onlyTheLastOfSeveralMessagesSentAtOnceShows() = runTest {
        val controller = controller()

        controller.showSnackbar(message = "First")
        controller.showSnackbar(message = "Second")
        runCurrent()
        assertEquals("Second", showing?.message)

        hostState.currentSnackbarData?.dismiss()
        runCurrent()
        assertNull(showing)
    }

    @Test
    fun tappingTheActionReportsIt() = runTest {
        val results = mutableListOf<SnackbarResult>()

        controller().showSnackbar(message = "Deleted", actionLabel = "Undo", onResult = { results += it })
        runCurrent()
        hostState.currentSnackbarData?.performAction()
        runCurrent()

        assertEquals(listOf(SnackbarResult.ActionPerformed), results)
    }

    @Test
    fun resultCanShowTheNextMessage() = runTest {
        val controller = controller()

        controller.showSnackbar(
            message = "Deleted",
            actionLabel = "Undo",
            onResult = { controller.showSnackbar(message = "Couldn’t restore", type = SnackbarType.Error) },
        )
        runCurrent()
        hostState.currentSnackbarData?.performAction()
        runCurrent()

        assertEquals("Couldn’t restore", showing?.message)
    }
}
