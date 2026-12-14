import org.jetbrains.compose.desktop.application.dsl.TargetFormat

plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.compose.multiplatform)
}

// Sonora for Mac, Windows and Linux. Run with: ./gradlew :desktopApp:run
kotlin {
    jvm("desktop")

    sourceSets {
        val desktopMain by getting {
            dependencies {
                implementation(project(":shared"))
                implementation(project(":core:designsystem"))
                implementation(project(":ui"))
                implementation(compose.desktop.currentOs)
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
                    extraKeysRawXml = "<key>LSApplicationCategoryType</key><string>public.app-category.music</string>"
                }
            }
        }
    }
}
