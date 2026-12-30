package dev.ridill.bareminimum.buildlogic

import com.android.build.api.dsl.KotlinMultiplatformAndroidLibraryTarget
import org.gradle.api.Project
import org.gradle.api.plugins.ExtensionAware
import org.gradle.kotlin.dsl.configure
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension

/**
 * Targets and Android settings shared by every KMP module: Android (host tests on), iosArm64 and
 * iosSimulatorArm64. Test dependencies go to commonTest.
 */
internal fun Project.configureKotlinMultiplatform(
    extension: KotlinMultiplatformExtension,
) = extension.apply {
    (this as ExtensionAware).extensions.configure<KotlinMultiplatformAndroidLibraryTarget>("android") {
        namespace = defaultNamespace
        compileSdk {
            version = release(libs.version("android-compileSdk").toInt()) {
                minorApiLevel = libs.version("android-compileSdkMinor").toInt()
            }
        }
        minSdk = libs.version("android-minSdk").toInt()
        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_11)
        }
        withHostTest {}
    }

    iosArm64()
    iosSimulatorArm64()

    applyDefaultHierarchyTemplate()
    // Every public declaration says so, which makes leaving out `internal` a compile error (DEV-16).
    explicitApi()

    compilerOptions {
        // Room's generated database constructor is an expect/actual object.
        freeCompilerArgs.add("-Xexpect-actual-classes")
    }

    sourceSets.apply {
        commonMain.dependencies {
            implementation(libs.library("kotlinx-coroutines-core"))
        }
        commonTest.dependencies {
            implementation(libs.library("kotlin-test"))
            implementation(libs.library("kotlinx-coroutines-test"))
        }
    }
}
