import dev.ridill.bareminimum.buildlogic.libs
import dev.ridill.bareminimum.buildlogic.library
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension

/** Koin core (through the BOM) for modules that declare their own Koin module. */
class KoinConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply("bareminimum.kmp.library")

        extensions.configure<KotlinMultiplatformExtension> {
            sourceSets.apply {
                commonMain.dependencies {
                    implementation(project.dependencies.platform(libs.library("koin-bom")))
                    implementation(libs.library("koin-core"))
                }
                commonTest.dependencies {
                    implementation(libs.library("koin-test"))
                }
            }
        }
    }
}
