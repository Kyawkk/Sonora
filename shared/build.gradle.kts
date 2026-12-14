// Code shared by the Android, iOS and Desktop apps. Everything in commonMain must be plain
// Kotlin (no Android, Java or Apple APIs); platform code goes in androidMain / iosMain /
// desktopMain. Migration stages: docs/MULTIPLATFORM.md (local notes, not committed).
plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.kotlin.multiplatform.library)
    alias(libs.plugins.kotlin.serialization)
}

kotlin {
    android {
        namespace = "com.kyawzinlinn.sonora.shared"
        compileSdk = 37
        minSdk = 24
        // Match the app (Java 11), so the app can inline shared helpers.
        compilerOptions {
            jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_11)
        }
    }

    jvm("desktop")

    listOf(iosArm64(), iosSimulatorArm64()).forEach { target ->
        target.binaries.framework {
            baseName = "SonoraShared"
            isStatic = true
        }
    }

    sourceSets {
        commonMain.dependencies {
            implementation(libs.kotlinx.coroutines.core)
            api(libs.kotlinx.serialization.json)
            implementation(libs.ktor.client.core)
        }
        val desktopMain by getting {
            dependencies { implementation(libs.ktor.client.java) }
        }
        iosMain.dependencies {
            implementation(libs.ktor.client.darwin)
        }
        commonTest.dependencies {
            implementation(kotlin("test"))
        }
    }
}
