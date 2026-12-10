plugins {
    alias(libs.plugins.bareminimum.koin)
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            api(projects.core.model)
            api(projects.core.common)
        }
    }
}
