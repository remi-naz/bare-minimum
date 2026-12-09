import com.android.build.api.dsl.KotlinMultiplatformAndroidLibraryTarget
import dev.ridill.bareminimum.buildlogic.libs
import dev.ridill.bareminimum.buildlogic.library
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.plugins.ExtensionAware
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.dependencies
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension

/** Adds Compose Multiplatform (UI, Material 3, resources, previews) on top of the KMP library convention. */
class KmpComposeConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply("bareminimum.kmp.library")
        pluginManager.apply("org.jetbrains.compose")
        pluginManager.apply("org.jetbrains.kotlin.plugin.compose")

        extensions.configure<KotlinMultiplatformExtension> {
            (this as ExtensionAware).extensions.configure<KotlinMultiplatformAndroidLibraryTarget>("android") {
                androidResources {
                    enable = true
                }
            }
            sourceSets.apply {
                commonMain.dependencies {
                    implementation(libs.library("compose-runtime"))
                    implementation(libs.library("compose-foundation"))
                    implementation(libs.library("compose-material3"))
                    implementation(libs.library("compose-ui"))
                    implementation(libs.library("compose-components-resources"))
                    implementation(libs.library("compose-uiToolingPreview"))
                }
                androidMain.dependencies {
                    implementation(libs.library("compose-uiToolingPreview"))
                }
            }
        }

        dependencies {
            add("androidRuntimeClasspath", libs.library("compose-uiTooling"))
        }
    }
}
