plugins {
    alias(libs.plugins.bareminimum.kmp.compose)
}

compose.resources {
    packageOfResClass = "dev.ridill.bareminimum.core.designsystem.generated.resources"
}
