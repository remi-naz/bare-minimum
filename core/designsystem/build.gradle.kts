plugins {
    alias(libs.plugins.bareminimum.kmp.compose)
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(libs.androidx.lifecycle.viewmodelCompose)
        }
    }
}

compose.resources {
    packageOfResClass = "dev.ridill.bareminimum.core.designsystem.generated.resources"
}
