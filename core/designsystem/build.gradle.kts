import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.kotlin.multiplatform.library)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.compose.multiplatform)
}

// Sonora's theme and shared Compose components, for Android, Desktop and iOS.
kotlin {
    android {
        namespace = "com.kyawzinlinn.sonora.core.designsystem"
        compileSdk = 37
        minSdk = 24
        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_11)
        }
        // The Android-only res/font copies (used by the lyrics overlay and share cards).
        androidResources {
            enable = true
        }
    }

    jvm("desktop")
    iosArm64()
    iosSimulatorArm64()

    compilerOptions {
        freeCompilerArgs.add("-Xexpect-actual-classes")
    }

    sourceSets {
        commonMain.dependencies {
            api(project(":shared"))
            api(compose.runtime)
            api(compose.foundation)
            api(compose.material3)
            api(compose.ui)
            api(compose.materialIconsExtended)
            api(compose.components.resources)
            api(libs.coil.compose)
        }
        androidMain.dependencies {
            implementation(compose.components.uiToolingPreview)
        }
        val desktopMain by getting {
            dependencies {
                implementation(libs.coil.network.ktor3)
                implementation(libs.ktor.client.java)
            }
        }
        iosMain.dependencies {
            implementation(libs.coil.network.ktor3)
            implementation(libs.ktor.client.darwin)
        }
    }
}

compose.resources {
    publicResClass = true
    packageOfResClass = "com.kyawzinlinn.sonora.core.designsystem.resources"
    generateResClass = always
}
