import androidx.room.gradle.RoomExtension
import dev.ridill.bareminimum.buildlogic.libs
import dev.ridill.bareminimum.buildlogic.library
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.dependencies
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension

/** Room KMP with the bundled SQLite driver. Runs the Room compiler through KSP for every target. */
class RoomConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply("bareminimum.kmp.library")
        pluginManager.apply("com.google.devtools.ksp")
        pluginManager.apply("androidx.room")

        extensions.configure<RoomExtension> {
            schemaDirectory("$projectDir/schemas")
        }

        extensions.configure<KotlinMultiplatformExtension> {
            sourceSets.apply {
                commonMain.dependencies {
                    api(libs.library("room-runtime"))
                    implementation(libs.library("sqlite-bundled"))
                }
            }
        }

        dependencies {
            val roomCompiler = libs.library("room-compiler")
            add("kspAndroid", roomCompiler)
            add("kspIosArm64", roomCompiler)
            add("kspIosSimulatorArm64", roomCompiler)
        }
    }
}
