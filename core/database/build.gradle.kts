plugins {
    alias(libs.plugins.bareminimum.room)
    alias(libs.plugins.bareminimum.koin)
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(projects.core.common)
        }
    }
}
