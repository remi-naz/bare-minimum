package dev.ridill.bareminimum.buildlogic

import org.gradle.api.Project
import org.gradle.api.artifacts.MinimalExternalModuleDependency
import org.gradle.api.artifacts.VersionCatalog
import org.gradle.api.artifacts.VersionCatalogsExtension
import org.gradle.api.provider.Provider
import org.gradle.kotlin.dsl.getByType

val Project.libs: VersionCatalog
    get() = extensions.getByType<VersionCatalogsExtension>().named("libs")

fun VersionCatalog.library(alias: String): Provider<MinimalExternalModuleDependency> =
    findLibrary(alias).get()

fun VersionCatalog.version(alias: String): String =
    findVersion(alias).get().requiredVersion

/** Namespace from the Gradle path, for example `:core:database` -> `dev.ridill.bareminimum.core.database`. */
val Project.defaultNamespace: String
    get() = "dev.ridill.bareminimum." + path.removePrefix(":").replace(':', '.').replace('-', '_')
