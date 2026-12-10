plugins {
    alias(libs.plugins.bareminimum.kmp.compose)
    alias(libs.plugins.bareminimum.koin)
}

kotlin {
    listOf(
        iosArm64(),
        iosSimulatorArm64(),
    ).forEach { iosTarget ->
        iosTarget.binaries.framework {
            baseName = "Shared"
            isStatic = true
        }
    }

    sourceSets {
        commonMain.dependencies {
            implementation(projects.core.common)
            implementation(projects.core.model)
            implementation(projects.core.domain)
            implementation(projects.core.data)
            implementation(projects.core.database)
            implementation(projects.core.datastore)
            implementation(projects.core.designsystem)
            implementation(libs.androidx.lifecycle.viewmodelCompose)
            implementation(libs.androidx.lifecycle.runtimeCompose)
            implementation(libs.androidx.lifecycle.viewmodelNavigation3)
            implementation(libs.navigation3.runtime)
            implementation(libs.navigation3.ui)
            implementation(libs.kotlinx.serialization.core)
            implementation(libs.compose.material3.adaptiveNavigationSuite)

            implementation(projects.feature.timer.api)
            implementation(projects.feature.timer.impl)
            implementation(projects.feature.timesheet.api)
            implementation(projects.feature.timesheet.impl)
            implementation(projects.feature.calendar.api)
            implementation(projects.feature.calendar.impl)
            implementation(projects.feature.settings.api)
            implementation(projects.feature.settings.impl)
            implementation(projects.feature.entry.api)
            implementation(projects.feature.entry.impl)
        }
    }
}
