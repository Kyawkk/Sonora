// Code shared by the Android, iOS and Desktop apps. Everything in commonMain must be plain
// Kotlin (no Android, Java or Apple APIs); platform code goes in androidMain / iosMain /
// desktopMain. Migration stages: docs/MULTIPLATFORM.md (local notes, not committed).
plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.kotlin.multiplatform.library)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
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

    compilerOptions {
        freeCompilerArgs.add("-Xexpect-actual-classes")
    }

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
            api(libs.androidx.room.runtime)
            api(libs.androidx.lifecycle.viewmodel)
            api(project.dependencies.platform(libs.koin.bom))
            api(libs.koin.core)
            api(libs.koin.core.viewmodel)
            api(libs.androidx.datastore.preferences)
            implementation(libs.okio)
        }
        val desktopMain by getting {
            dependencies {
                implementation(libs.ktor.client.java)
                implementation(libs.androidx.sqlite.bundled)
                // Built-in decoder (FFmpeg through JavaCV): desktop plays without installing VLC.
                // Only the natives for the machine that builds are pulled in.
                val os = System.getProperty("os.name").lowercase()
                val arch = System.getProperty("os.arch").lowercase()
                val nativeClassifier = when {
                    os.contains("mac") && (arch.contains("aarch64") || arch.contains("arm")) -> "macosx-arm64"
                    os.contains("mac") -> "macosx-x86_64"
                    os.contains("win") -> "windows-x86_64"
                    arch.contains("aarch64") -> "linux-arm64"
                    else -> "linux-x86_64"
                }
                implementation("org.bytedeco:javacv:1.5.12")
                implementation("org.bytedeco:javacpp:1.5.12:$nativeClassifier")
                implementation("org.bytedeco:ffmpeg:7.1.1-1.5.12:$nativeClassifier")
            }
        }
        iosMain.dependencies {
            implementation(libs.ktor.client.darwin)
            implementation(libs.androidx.sqlite.bundled)
        }
        commonTest.dependencies {
            implementation(kotlin("test"))
        }
    }
}

// Room generates its code per target.
dependencies {
    add("kspAndroid", libs.androidx.room.compiler)
    add("kspDesktop", libs.androidx.room.compiler)
    add("kspIosArm64", libs.androidx.room.compiler)
    add("kspIosSimulatorArm64", libs.androidx.room.compiler)
}
