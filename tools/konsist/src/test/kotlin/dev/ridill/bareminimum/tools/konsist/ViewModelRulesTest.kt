package dev.ridill.bareminimum.tools.konsist

import com.lemonappdev.konsist.api.declaration.KoClassDeclaration
import com.lemonappdev.konsist.api.declaration.KoPropertyDeclaration
import kotlin.test.Test
import kotlin.test.assertTrue

internal class ViewModelRulesTest {

    private val viewModels: List<KoClassDeclaration> = ProjectSources.files
        .flatMap { it.classes(includeNested = false) }
        .filter { it.name.endsWith("ViewModel") }
        .also { assertTrue(it.isNotEmpty(), "No ViewModels found") }

    @Test
    fun screenViewModelsExposeOneStateFlowOfTheirState() {
        val violations = viewModels
            .filter { it.packageName in screenPackages }
            .filterNot { viewModel ->
                val prefix = viewModel.name.removeSuffix("ViewModel")
                // BACK-16: older screens still name their state XxxUiState.
                val stateTypes = setOf("StateFlow<${prefix}State>", "StateFlow<${prefix}UiState>")
                viewModel.exposedProperties.count { it.type?.text in stateTypes } == 1
            }
            .map { "${it.path}: ${it.name}" }

        assertNoViolations("A screen's ViewModel exposes one StateFlow<XxxState> with a declared type (ARCH-60)", violations)
    }

    @Test
    fun viewModelsExposeNoOtherHotFlow() {
        val violations = viewModels.flatMap { viewModel ->
            val [states, others] = viewModel.exposedProperties.partition { it.type?.text?.startsWith("StateFlow<") == true }
            (states.drop(1) + others.filter { hotFlow.containsMatchIn(it.text) })
                .map { "${viewModel.path}: ${viewModel.name}.${it.name}" }
        }

        assertNoViolations("A ViewModel exposes no second StateFlow, SharedFlow or MutableStateFlow (ARCH-60, ARCH-61)", violations)
    }

    @Test
    fun eachScreenHasOneViewModel() {
        val violations = viewModels.groupBy { it.packageName }
            .filterValues { it.size > 1 }
            .map { [name, classes] -> "$name: ${classes.joinToString { it.name }}" }

        assertNoViolations("One ViewModel per screen, each in its own package (ARCH-60)", violations)
    }
}

/** Packages with an `XxxScreen.kt`. A ViewModel elsewhere, such as the app-wide Undo, has no screen state to expose. */
private val screenPackages: Set<String> =
    ProjectSources.files.filter { it.name.endsWith("Screen") }.mapNotNull { it.packagee?.name }.toSet()

private val KoClassDeclaration.packageName: String? get() = packagee?.name

private val KoClassDeclaration.exposedProperties: List<KoPropertyDeclaration>
    get() = properties(includeNested = false).filterNot { it.hasPrivateModifier || it.hasProtectedModifier }

private val hotFlow = Regex("""\b(SharedFlow<|MutableStateFlow\b|savedStateFlow\b|getStateFlow\b|toStateFlow\b|toSharedFlow\b|stateIn\b|shareIn\b)""")
