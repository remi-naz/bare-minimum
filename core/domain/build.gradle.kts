plugins {
    alias(libs.plugins.bareminimum.kmp.library)
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            api(projects.core.model)
            api(projects.core.common)
        }
    }
}
