import dev.ridill.bareminimum.buildlogic.standards.CheckCalcTestsTask
import dev.ridill.bareminimum.buildlogic.standards.CheckDependencyVersionsTask
import dev.ridill.bareminimum.buildlogic.standards.FEATURE_DEPENDENCIES_TASK
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.register

/**
 * Applied to the root project only. Adds `verifyStandards`, which fails when the code breaks a
 * development rule that can be checked by a tool, and makes the root `check` depend on it.
 */
class StandardsConventionPlugin : Plugin<Project> {
    override fun apply(target: Project): Unit = with(target) {
        // Gives the root project its own `check`.
        pluginManager.apply("base")

        val checkDependencyVersions = tasks.register<CheckDependencyVersionsTask>("checkDependencyVersions") {
            group = VERIFICATION_GROUP
            description = "Fails on a dependency or plugin version outside gradle/libs.versions.toml (ARCH-02)."
            rootDirectory.set(layout.projectDirectory)
            buildFiles.from(
                fileTree(projectDir) {
                    include("**/*.gradle.kts", "build-logic/**/*.kt")
                    exclude("**/build/**", "**/.gradle/**")
                },
            )
        }

        val checkCalcTests = tasks.register<CheckCalcTestsTask>("checkCalcTests") {
            group = VERIFICATION_GROUP
            description = "Fails when a file in core:domain calc has no matching commonTest file (DEV-63)."
            val calcPath = "kotlin/dev/ridill/bareminimum/core/domain/calc"
            calcFiles.from(fileTree("core/domain/src/commonMain/$calcPath") { include("**/*.kt") })
            testFiles.from(fileTree("core/domain/src/commonTest/$calcPath") { include("**/*Test.kt") })
        }

        val verifyStandards = tasks.register("verifyStandards") {
            group = VERIFICATION_GROUP
            description = "Checks the code against the development rules that a tool can check."
            dependsOn(checkDependencyVersions, checkCalcTests, ":tools:konsist:test")
            // Group projects such as `:feature:timer` have no build file and no tasks.
            dependsOn(
                subprojects
                    .filter { it.path.startsWith(":feature:") && it.buildFile.exists() }
                    .map { "${it.path}:$FEATURE_DEPENDENCIES_TASK" },
            )
        }

        tasks.named("check") { dependsOn(verifyStandards) }
    }

    private companion object {
        const val VERIFICATION_GROUP = "verification"
    }
}
