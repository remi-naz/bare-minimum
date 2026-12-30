package dev.ridill.bareminimum.tools.konsist

import com.lemonappdev.konsist.api.Konsist
import com.lemonappdev.konsist.api.declaration.KoFileDeclaration
import kotlin.test.assertTrue

/** Every Kotlin file of the app that ships, without tests. Paths use `/` and start at the project root. */
internal object ProjectSources {

    val files: List<KoFileDeclaration> = Konsist
        .scopeFromDirectories(listOf("androidApp", "shared", "core", "feature"))
        .files
        .filterNot { "/build/" in it.path || testSourceSet.containsMatchIn(it.path) }

    /** Files under [directory]. Fails when there are none, so a moved folder cannot turn a rule off. */
    fun under(directory: String): List<KoFileDeclaration> =
        files.filter { directory in it.path }.also { assertTrue(it.isNotEmpty(), "No files under $directory") }
}

private val testSourceSet = Regex("""/src/(test|androidHostTest|androidDeviceTest|[a-zA-Z0-9]+Test)/""")

private val comments = Regex("""/\*[\s\S]*?\*/|//[^\n]*""")

/** The file's code without comments, so that a comment naming a forbidden call is not a violation. */
internal val KoFileDeclaration.code: String get() = text.replace(comments, "")

internal val KoFileDeclaration.importNames: List<String> get() = imports.map { it.name }

/** Fails with one line per violation and the [rule] it breaks. */
internal fun assertNoViolations(rule: String, violations: List<String>) {
    assertTrue(violations.isEmpty(), violations.joinToString(separator = "\n", prefix = "$rule\n"))
}
