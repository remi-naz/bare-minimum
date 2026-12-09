plugins {
    alias(libs.plugins.bareminimum.kmp.library)
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            api(libs.datastore.preferences.core)
        }
    }
}
