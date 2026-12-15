import org.jetbrains.compose.desktop.application.dsl.TargetFormat

plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.compose.multiplatform)
}

// Sonora for Mac, Windows and Linux. Run with: ./gradlew :desktopApp:run
kotlin {
    jvm("desktop")

    // The media-controls library is built with Kotlin 2.4 (metadata 2.4.0); this project compiles with
    // 2.2. Its API is plain, so reading it with the version check off is safe, and this only affects
    // the desktop launcher module.
    compilerOptions {
        freeCompilerArgs.add("-Xskip-metadata-version-check")
    }

    sourceSets {
        val desktopMain by getting {
            dependencies {
                implementation(project(":shared"))
                implementation(project(":core:designsystem"))
                implementation(project(":ui"))
                implementation(compose.desktop.currentOs)
                implementation(compose.foundation)
                implementation(compose.animation)
                implementation(libs.kotlinx.coroutines.swing)
                // Shows Sonora in the system media controls (Control Center, Windows media flyout, MPRIS).
                implementation(libs.nucleus.media.control)
            }
        }
    }
}

compose.desktop {
    application {
        mainClass = "com.kyawzinlinn.sonora.desktop.MainKt"
        nativeDistributions {
            targetFormats(TargetFormat.Dmg, TargetFormat.Msi, TargetFormat.Deb)
            packageName = "Sonora"
            packageVersion = "1.0.0"
            description = "Sonora music player"
            vendor = "Kyaw Zin Linn"
            macOS {
                // Needed for the macOS Now Playing widget and media keys.
                infoPlist {
                    // Also registers sonora:// so tapped Sonora links open the app.
                    extraKeysRawXml = "<key>LSApplicationCategoryType</key><string>public.app-category.music</string>" +
                        "<key>CFBundleURLTypes</key><array><dict><key>CFBundleURLName</key><string>Sonora</string>" +
                        "<key>CFBundleURLSchemes</key><array><string>sonora</string></array></dict></array>"
                }
            }
        }
    }
}
