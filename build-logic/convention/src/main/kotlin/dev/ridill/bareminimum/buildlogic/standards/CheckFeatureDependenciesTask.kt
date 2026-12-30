package dev.ridill.bareminimum.buildlogic.standards

import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.Project
import org.gradle.api.artifacts.ProjectDependency
import org.gradle.api.provider.Property
import org.gradle.api.provider.SetProperty
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.TaskAction
import org.gradle.kotlin.dsl.register
import org.gradle.kotlin.dsl.withType
import org.gradle.work.DisableCachingByDefault

internal const val FEATURE_DEPENDENCIES_TASK = "checkFeatureDependencies"

private val featureImplPath = Regex(""":feature:[^:]+:impl""")

/** Checks that a feature module depends on other features only through their api modules. */
@DisableCachingByDefault(because = "Comparing module paths is faster than the cache")
abstract class CheckFeatureDependenciesTask : DefaultTask() {

    @get:Input
    abstract val modulePath: Property<String>

    @get:Input
    abstract val projectDependencies: SetProperty<String>

    @TaskAction
    fun check() {
        val forbidden = projectDependencies.get()
            .filter { it != modulePath.get() && featureImplPath.matches(it) }
            .sorted()
        if (forbidden.isNotEmpty()) {
            throw GradleException(
                "${modulePath.get()} must depend on a feature's api module, never its impl (ARCH-12):\n" +
                    forbidden.joinToString("\n"),
            )
        }
    }
}

internal fun Project.registerFeatureDependenciesCheck() {
    val check = tasks.register<CheckFeatureDependenciesTask>(FEATURE_DEPENDENCIES_TASK) {
        group = "verification"
        description = "Fails when this feature depends on a feature's impl module (ARCH-12)."
        modulePath.set(project.path)
        // A provider, because the module's own script adds dependencies after this plugin has run.
        projectDependencies.set(
            project.provider {
                project.configurations
                    .flatMap { it.dependencies.withType<ProjectDependency>() }
                    .map { it.path }
                    .toSet()
            },
        )
    }
    tasks.named("check") { dependsOn(check) }
}
