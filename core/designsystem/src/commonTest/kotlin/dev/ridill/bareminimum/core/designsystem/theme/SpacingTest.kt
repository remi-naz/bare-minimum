package dev.ridill.bareminimum.core.designsystem.theme

import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

internal class SpacingTest {

    private val steps = with(BareMinimumSpacing) {
        listOf(
            extraSmall,
            small,
            smallIncreased,
            medium,
            mediumIncreased,
            large,
            extraLarge,
            extraExtraLarge,
        )
    }

    @Test
    fun everyStepSitsOnTheFourDpGrid() {
        steps.forEach { step -> assertEquals(0f, step.value % 4f, "$step is not on the 4 dp grid") }
    }

    @Test
    fun stepsGrowFromSmallestToLargest() {
        steps.zipWithNext().forEach { (smaller, larger) -> assertTrue(smaller < larger, "$smaller >= $larger") }
    }

    @Test
    fun aliasesMatchTheDesign() {
        assertEquals(20.dp, BareMinimumSpacing.screenPadding)
        assertEquals(8.dp, BareMinimumSpacing.screenVerticalPadding)
        assertEquals(16.dp, BareMinimumSpacing.sectionGap)
    }
}
