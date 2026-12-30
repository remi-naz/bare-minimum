import dev.ridill.bareminimum.buildlogic.libs
import dev.ridill.bareminimum.buildlogic.library
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.compile.JavaCompile
import org.gradle.api.tasks.testing.Test
import org.gradle.api.tasks.testing.logging.TestExceptionFormat
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.dependencies
import org.gradle.kotlin.dsl.named
import org.gradle.kotlin.dsl.withType
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.dsl.KotlinJvmProjectExtension

/**
 * The JVM-only module that checks every module's source against the architecture rules with Konsist.
 * It is a build tool and never part of the app, so it has no Android or iOS target (ARCH-05).
 */
class KonsistConventionPlugin : Plugin<Project> {
    override fun apply(target: Project): Unit = with(target) {
        pluginManager.apply("org.jetbrains.kotlin.jvm")

        extensions.configure<KotlinJvmProjectExtension> {
            compilerOptions {
                // Konsist's own jar needs JVM 17.
                jvmTarget.set(JvmTarget.JVM_17)
            }
        }
        tasks.withType<JavaCompile>().configureEach {
            options.release.set(17)
        }

        dependencies {
            add("testImplementation", libs.library("konsist"))
            add("testImplementation", libs.library("kotlin-test"))
        }

        tasks.named<Test>("test") {
            useJUnit()
            // Shows the broken rule and the files in the console, not only in the HTML report.
            testLogging.exceptionFormat = TestExceptionFormat.FULL
            testLogging.showStackTraces = false
            // Konsist reads these files itself, so without this input Gradle would call the test up to date after a source change.
            inputs.files(
                rootProject.fileTree(rootProject.projectDir) {
                    include("androidApp/**/*.kt", "shared/**/*.kt", "core/**/*.kt", "feature/**/*.kt")
                    exclude("**/build/**")
                },
            ).withPropertyName("checkedSources").withPathSensitivity(PathSensitivity.RELATIVE)
        }
    }
}
