plugins {
    alias(libs.plugins.bareminimum.koin)
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            api(libs.datastore.preferences.core)
        }
    }
}
