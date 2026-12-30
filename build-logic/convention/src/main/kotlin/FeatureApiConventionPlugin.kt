import dev.ridill.bareminimum.buildlogic.libs
import dev.ridill.bareminimum.buildlogic.library
import dev.ridill.bareminimum.buildlogic.standards.registerFeatureDependenciesCheck
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension

/**
 * A feature's small api module: its `@Serializable` Navigation 3 route keys and nothing else.
 * Other modules depend on it to navigate to the feature without depending on its screens.
 */
class FeatureApiConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply("bareminimum.kmp.library")
        pluginManager.apply("org.jetbrains.kotlin.plugin.serialization")

        extensions.configure<KotlinMultiplatformExtension> {
            sourceSets.apply {
                commonMain.dependencies {
                    api(libs.library("navigation3-runtime"))
                    api(libs.library("kotlinx-serialization-core"))
                }
            }
        }

        registerFeatureDependenciesCheck()
    }
}
