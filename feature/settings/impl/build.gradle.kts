plugins {
    alias(libs.plugins.bareminimum.feature.impl)
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(libs.navigationevent.compose)
        }
    }
}
