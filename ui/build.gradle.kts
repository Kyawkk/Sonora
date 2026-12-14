import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.kotlin.multiplatform.library)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.compose.multiplatform)
}

// Sonora's screens, shared by Android, Desktop and iOS.
kotlin {
    android {
        namespace = "com.kyawzinlinn.sonora.ui"
        compileSdk = 37
        minSdk = 24
        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_11)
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
            api(project(":core:designsystem"))
            api(libs.koin.compose.viewmodel)
            api(libs.androidx.lifecycle.runtime.compose.kmp)
            api(libs.haze)
            api(libs.haze.materials)
        }
        androidMain.dependencies {
            implementation(libs.androidx.palette.ktx)
            implementation(libs.androidx.activity.compose)
        }
    }
}
