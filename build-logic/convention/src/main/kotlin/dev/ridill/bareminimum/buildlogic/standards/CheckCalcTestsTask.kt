package dev.ridill.bareminimum.buildlogic.standards

import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.file.ConfigurableFileCollection
import org.gradle.api.tasks.InputFiles
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction
import org.gradle.work.DisableCachingByDefault

/** Checks that every `Xxx.kt` in `core:domain` `calc` has an `XxxTest.kt` in `commonTest`. */
@DisableCachingByDefault(because = "Comparing file names is faster than the cache")
abstract class CheckCalcTestsTask : DefaultTask() {

    @get:InputFiles
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val calcFiles: ConfigurableFileCollection

    @get:InputFiles
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val testFiles: ConfigurableFileCollection

    @TaskAction
    fun check() {
        // A moved calc package would otherwise leave nothing to check and pass.
        if (calcFiles.isEmpty) throw GradleException("No files found in core:domain calc. Update the path in StandardsConventionPlugin.")

        val testNames = testFiles.files.map { it.nameWithoutExtension }.toSet()
        val untested = calcFiles.files.map { it.nameWithoutExtension }.filter { "${it}Test" !in testNames }.sorted()
        if (untested.isNotEmpty()) {
            throw GradleException(
                "Files in core:domain calc without a commonTest file (DEV-63):\n" +
                    untested.joinToString("\n") { "$it.kt needs ${it}Test.kt" },
            )
        }
    }
}
