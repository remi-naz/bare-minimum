package dev.ridill.bareminimum.tools.konsist

import com.lemonappdev.konsist.api.declaration.KoFileDeclaration
import kotlin.test.Test

internal class DataLayerRulesTest {

    @Test
    fun flowsAreTransformedWithMapLatest() {
        val violations = (ProjectSources.under("/core/data/src/") + ProjectSources.under("/core/datastore/src/"))
            .filter { it.usesFlowMap && !it.explainsAMap }
            .map { it.path }

        assertNoViolations("Use mapLatest, or say above the map why every value must be delivered (ARCH-29)", violations)
    }
}

// `map` on a Flow needs this import and `map` on a List needs none, so the import tells them apart without types.
private val KoFileDeclaration.usesFlowMap: Boolean
    get() = importNames.any { it == "kotlinx.coroutines.flow.map" || it == "kotlinx.coroutines.flow.*" } &&
        mapCall.containsMatchIn(code)

private val KoFileDeclaration.explainsAMap: Boolean
    get() = text.lines().zipWithNext().any { [above, line] ->
        mapCall.containsMatchIn(line) && above.trim().let { it.startsWith("//") || it.endsWith("*/") }
    }

private val mapCall = Regex("""\.map\s*[({]""")
