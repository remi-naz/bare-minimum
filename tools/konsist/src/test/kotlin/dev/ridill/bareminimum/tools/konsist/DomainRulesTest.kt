package dev.ridill.bareminimum.tools.konsist

import com.lemonappdev.konsist.api.declaration.KoFileDeclaration
import kotlin.test.Test

internal class DomainRulesTest {

    @Test
    fun domainHasNoFrameworkImports() {
        assertNoViolations(
            "core:domain never imports Compose, Room or Android (ARCH-50)",
            importsStartingWith(ProjectSources.under(DOMAIN), "androidx.", "android.", "org.jetbrains.compose."),
        )
    }

    @Test
    fun calcHasNoKoinImports() {
        assertNoViolations(
            "calc holds pure functions without Koin (ARCH-50)",
            importsStartingWith(ProjectSources.under("$DOMAIN$CALC"), "org.koin."),
        )
    }

    @Test
    fun calcTakesNowAndZonesAsParameters() {
        val violations = ProjectSources.under("$DOMAIN$CALC")
            .filter { file -> deviceTimeCalls.any { it in file.code } || "TimeProvider" in file.code }
            .map { it.path }

        assertNoViolations("calc takes now and zones as parameters (ARCH-50, ARCH-53)", violations)
    }

    @Test
    fun domainFunctionsLiveInCalc() {
        val violations = ProjectSources.under(DOMAIN)
            .filterNot { CALC in it.path }
            .flatMap { file -> file.functions(includeNested = false).map { "${file.path}: ${it.name}" } }

        assertNoViolations("Top-level functions of core:domain are business rules and live in calc (ARCH-50)", violations)
    }

    /** Only names can show a business rule outside calc, so this catches `XxxRules`, `XxxProblem` and `validateXxx`. */
    @Test
    fun rulesProblemsAndValidationLiveInCalc() {
        val violations = ProjectSources.files
            .filterNot { DOMAIN in it.path && CALC in it.path }
            .flatMap { file ->
                val types = file.classesAndInterfacesAndObjects(includeNested = false).map { it.name }
                    .filter { it.endsWith("Rules") || it.endsWith("Problem") }
                val functions = file.functions(includeNested = true).map { it.name }.filter(validateName::matches)
                (types + functions).map { "${file.path}: $it" }
            }

        assertNoViolations("Business rules live in core:domain calc (ARCH-17, ARCH-50, ARCH-59)", violations)
    }
}

private fun importsStartingWith(files: List<KoFileDeclaration>, vararg prefixes: String): List<String> =
    files.flatMap { file ->
        file.importNames.filter { name -> prefixes.any(name::startsWith) }.map { "${file.path}: $it" }
    }

private const val DOMAIN = "/core/domain/src/commonMain/"
private const val CALC = "kotlin/dev/ridill/bareminimum/core/domain/calc/"
private val deviceTimeCalls = listOf("Clock.System", "currentSystemDefault")
private val validateName = Regex("validate([A-Z].*)?")
