package dev.ridill.bareminimum.buildlogic.standards

import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.file.ConfigurableFileCollection
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.tasks.InputFiles
import org.gradle.api.tasks.Internal
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction
import org.gradle.work.DisableCachingByDefault

/** Finds dependency and plugin versions written in build scripts instead of the version catalog. */
@DisableCachingByDefault(because = "Reading a few build files is faster than the cache")
abstract class CheckDependencyVersionsTask : DefaultTask() {

    @get:InputFiles
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val buildFiles: ConfigurableFileCollection

    @get:Internal
    abstract val rootDirectory: DirectoryProperty

    @TaskAction
    fun check() {
        val root = rootDirectory.get().asFile
        val violations = buildFiles.files.sorted().flatMap { file ->
            file.readLines().mapIndexedNotNull { index, line ->
                if (hasHardcodedVersion(line)) "${file.relativeTo(root)}:${index + 1}: ${line.trim()}" else null
            }
        }
        if (violations.isNotEmpty()) {
            throw GradleException(
                "Versions belong only in gradle/libs.versions.toml (ARCH-02):\n" + violations.joinToString("\n"),
            )
        }
    }
}

private val hardcodedVersionPatterns = listOf(
    // "group:name:1.2.3", also with an interpolated version
    Regex(""""[\w.\-]+:[\w.\-]+:[^"\s]*[\d$][^"\s]*""""),
    // id("x") version "1.2.3", version("1.2.3"), version = "1.2.3"
    Regex("""\bversion\b\s*(=\s*|\(\s*)?"[^"]*\d"""),
    // kotlin("test", "1.2.3")
    Regex("""\bkotlin\(\s*"[^"]+"\s*,\s*"[^"]*\d"""),
    // Rich versions and resolution rules
    Regex("""\b(strictly|prefer|require|useVersion)\(\s*"[^"]*\d"""),
)

private fun hasHardcodedVersion(line: String): Boolean {
    val trimmed = line.trim()
    val isComment = trimmed.startsWith("//") || trimmed.startsWith("*") || trimmed.startsWith("/*")
    return !isComment && hardcodedVersionPatterns.any { it.containsMatchIn(line) }
}
