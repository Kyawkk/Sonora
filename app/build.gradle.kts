import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
}

android {
    namespace = "com.kyawzinlinn.sonora"
    compileSdk = 37

    defaultConfig {
        applicationId = "com.kyawzinlinn.sonora"
        minSdk = 24
        targetSdk = 37
        // CI passes -PversionName=1.2.3 from the release tag; local builds default to 1.0.0.
        // versionCode = major*10000 + minor*100 + patch, so it always grows with the version.
        val appVersionName = (project.findProperty("versionName") as String?) ?: "1.0.0"
        val semver = appVersionName.substringBefore('-').split('.').map { it.toIntOrNull() ?: 0 }
        versionName = appVersionName
        versionCode = (project.findProperty("versionCode") as String?)?.toIntOrNull()
            ?: (semver.getOrElse(0) { 0 } * 10000 + semver.getOrElse(1) { 0 } * 100 + semver.getOrElse(2) { 0 })

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        androidResources {
            localeFilters += listOf("en", "my", "vi", "ko", "ja", "th", "b+zh+CN", "b+zh+TW")
        }
    }

    signingConfigs {
        create("release") {
            val localProps = Properties().apply {
                val file = rootProject.file("local.properties")
                if (file.exists()) file.inputStream().use(::load)
            }
            val storePath = localProps.getProperty("SONORA_STORE_FILE")
                ?: System.getenv("SONORA_STORE_FILE")
                ?: "sonora-test.jks"
            storeFile = file(storePath)
            storePassword = localProps.getProperty("SONORA_STORE_PASSWORD")
                ?: System.getenv("SONORA_STORE_PASSWORD")
                ?: "sonora123"
            keyAlias = localProps.getProperty("SONORA_KEY_ALIAS")
                ?: System.getenv("SONORA_KEY_ALIAS")
                ?: "sonora-test"
            keyPassword = localProps.getProperty("SONORA_KEY_PASSWORD")
                ?: System.getenv("SONORA_KEY_PASSWORD")
                ?: "sonora123"
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            // Phones are arm; x86 only matters for emulators, which use debug builds.
            ndk {
                abiFilters += listOf("arm64-v8a", "armeabi-v7a")
            }
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
            signingConfig = signingConfigs.getByName("release")
        }
        create("benchmark") {
            initWith(buildTypes.getByName("release"))
            signingConfig = signingConfigs.getByName("debug")
            matchingFallbacks += listOf("release")
            isDebuggable = false
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
    }
    packaging {
        resources {
            excludes += setOf(
                "/META-INF/{AL2.0,LGPL2.1}",
                "META-INF/*.version",
                "META-INF/*.kotlin_module",
                "META-INF/*.properties",
                "META-INF/DEPENDENCIES",
                "META-INF/INDEX.LIST",
                "META-INF/com.android.tools/**",
                "DebugProbesKt.bin",
                "kotlin-tooling-metadata.json",
                "**/*.kotlin_builtins",
                // Licence texts and build metadata the app never reads.
                "META-INF/androidx/**",
                "META-INF/NOTICE*",
                "META-INF/LICENSE*",
                "META-INF/version-control-info.textproto",
            )
        }
    }
}

dependencies {
    implementation(project(":core:designsystem"))
    implementation(project(":playback"))
    implementation(project(":shared"))

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.androidx.compose.material3.window.size)
    implementation(project(":ui"))
    implementation(platform(libs.koin.bom))
    implementation(libs.koin.android)
    implementation(libs.koin.compose.viewmodel)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.coil.compose)
    implementation(libs.coil.network.okhttp)
    implementation(libs.okhttp)

    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)
    implementation(libs.androidx.hilt.navigation.compose)
    implementation(libs.androidx.hilt.work)
    ksp(libs.androidx.hilt.compiler)

    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.work.runtime.ktx)
    implementation(libs.androidx.palette.ktx)
    implementation(libs.androidx.constraintlayout.compose)
    implementation(libs.haze)
    implementation(libs.haze.materials)
    implementation(libs.androidx.profileinstaller)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.splashscreen)
    debugImplementation(libs.androidx.compose.ui.tooling)
}

composeCompiler {
    // Immutable types from outside this module (collections, playback models) – see the file.
    stabilityConfigurationFiles.add(rootProject.layout.projectDirectory.file("compose_stability.conf"))
}

// Compose compiler reports (which composables can't skip, which classes are unstable).
// Off by default; run: ./gradlew :app:assembleRelease -Psonora.composeReports=true
// and read app/build/compose_compiler/*-composables.txt and *-classes.txt.
if (providers.gradleProperty("sonora.composeReports").orNull == "true") {
    composeCompiler {
        reportsDestination = layout.buildDirectory.dir("compose_compiler")
        metricsDestination = layout.buildDirectory.dir("compose_compiler")
    }
}
