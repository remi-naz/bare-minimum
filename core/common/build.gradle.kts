plugins {
    alias(libs.plugins.bareminimum.koin)
    alias(libs.plugins.kotlinSerialization)
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            api(libs.kotlinx.coroutines.core)
            api(libs.kotlinx.datetime)
            implementation(libs.androidx.lifecycle.viewmodelSavedstate)
            implementation(libs.kotlinx.serialization.core)
        }
    }
}
