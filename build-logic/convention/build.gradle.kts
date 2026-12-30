import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    `kotlin-dsl`
}

group = "dev.ridill.bareminimum.buildlogic"

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

kotlin {
    compilerOptions {
        jvmTarget = JvmTarget.JVM_17
    }
}

dependencies {
    compileOnly(libs.android.gradlePlugin)
    compileOnly(libs.kotlin.gradlePlugin)
    compileOnly(libs.compose.gradlePlugin)
    compileOnly(libs.composeCompiler.gradlePlugin)
    compileOnly(libs.ksp.gradlePlugin)
    compileOnly(libs.room.gradlePlugin)
}

gradlePlugin {
    plugins {
        register("kmpLibrary") {
            id = libs.plugins.bareminimum.kmp.library.get().pluginId
            implementationClass = "KmpLibraryConventionPlugin"
        }
        register("kmpCompose") {
            id = libs.plugins.bareminimum.kmp.compose.get().pluginId
            implementationClass = "KmpComposeConventionPlugin"
        }
        register("room") {
            id = libs.plugins.bareminimum.room.get().pluginId
            implementationClass = "RoomConventionPlugin"
        }
        register("koin") {
            id = libs.plugins.bareminimum.koin.get().pluginId
            implementationClass = "KoinConventionPlugin"
        }
        register("featureApi") {
            id = libs.plugins.bareminimum.feature.api.get().pluginId
            implementationClass = "FeatureApiConventionPlugin"
        }
        register("featureImpl") {
            id = libs.plugins.bareminimum.feature.impl.get().pluginId
            implementationClass = "FeatureImplConventionPlugin"
        }
        register("standards") {
            id = libs.plugins.bareminimum.standards.get().pluginId
            implementationClass = "StandardsConventionPlugin"
        }
        register("konsist") {
            id = libs.plugins.bareminimum.konsist.get().pluginId
            implementationClass = "KonsistConventionPlugin"
        }
    }
}
