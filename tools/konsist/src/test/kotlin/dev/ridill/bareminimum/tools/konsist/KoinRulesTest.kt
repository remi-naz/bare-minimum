package dev.ridill.bareminimum.tools.konsist

import kotlin.test.Test

internal class KoinRulesTest {

    @Test
    fun koinDefinitionsUseConstructorReferences() {
        val violations = ProjectSources.files
            .filter { file -> file.importNames.any { it.startsWith("org.koin.") } }
            .flatMap { file -> lambdaDefinition.findAll(file.code).map { "${file.path}: ${it.value}" } }

        assertNoViolations("Use singleOf, factoryOf, viewModelOf or scopedOf, never a lambda (ARCH-30)", violations)
    }
}

// Type arguments and a parameter list, such as single<Foo>(named("x")) { }, may come before the lambda.
private val lambdaDefinition =
    Regex("""\b(single|factory|viewModel|scoped)\b\s*(<[^{}()]*>)?\s*(\((?:[^()]|\([^()]*\))*\))?\s*\{""")
