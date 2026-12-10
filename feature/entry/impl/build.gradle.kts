plugins {
    alias(libs.plugins.bareminimum.feature.impl)
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            // System back with unsaved changes asks to discard.
            implementation(libs.navigationevent.compose)
            // DialogSceneStrategy, so the editor opens as a dialog on wide windows.
            implementation(libs.navigation3.ui)
        }
    }
}
