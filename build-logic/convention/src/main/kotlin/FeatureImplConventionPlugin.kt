import dev.ridill.bareminimum.buildlogic.defaultNamespace
import dev.ridill.bareminimum.buildlogic.libs
import dev.ridill.bareminimum.buildlogic.library
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.plugins.ExtensionAware
import org.jetbrains.compose.ComposeExtension
import org.jetbrains.compose.resources.ResourcesExtension
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.project
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension

/**
 * A feature's impl module: its screens, ViewModels, Koin module and Navigation 3 entries. Depends
 * on its own api module (the sibling `:api` project), the design system, the domain layer and
 * Koin's Compose ViewModel support. Feature impl modules never depend on each other.
 */
class FeatureImplConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply("bareminimum.kmp.compose")
        pluginManager.apply("bareminimum.koin")

        // Every impl module is named "impl", so give each its own package for the generated Res class.
        extensions.configure<ComposeExtension> {
            (this as ExtensionAware).extensions.configure<ResourcesExtension> {
                packageOfResClass = "$defaultNamespace.generated.resources"
            }
        }

        val apiPath = path.substringBeforeLast(':') + ":api"

        extensions.configure<KotlinMultiplatformExtension> {
            sourceSets.apply {
                commonMain.dependencies {
                    api(project(apiPath))
                    implementation(project(":core:designsystem"))
                    implementation(project(":core:domain"))
                    implementation(libs.library("navigation3-runtime"))
                    implementation(libs.library("androidx-lifecycle-viewmodelCompose"))
                    implementation(libs.library("androidx-lifecycle-runtimeCompose"))
                    implementation(libs.library("koin-compose-viewmodel"))
                }
            }
        }
    }
}
