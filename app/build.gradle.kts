plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jetbrains.kotlin.kapt")
}

android {
    namespace = "dev.focusdown.app"
    compileSdk = 35

    defaultConfig {
        applicationId = "dev.focusdown.app"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "0.1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    signingConfigs {
        // Local-only key so `installRelease` works out of the box on any dev machine.
        // AGP will not even create an `installRelease` task for an unsigned release
        // build type, so this is what makes that task exist at all.
        // This is NOT the key you ship a real release with — swap it for a proper
        // keystore (kept out of version control) before publishing anywhere.
        create("localRelease") {
            storeFile = file("keystore/local-release.keystore")
            storePassword = "focusdown-local"
            keyAlias = "focusdownLocal"
            keyPassword = "focusdown-local"
        }
    }

    buildTypes {
        debug {
            // Default debug signing config + debuggable flag are supplied by AGP already.
        }
        release {
            signingConfig = signingConfigs.getByName("localRelease")
            // R8 matters a lot for Compose: it inlines and strips debug-only code paths, which
            // is what keeps animations smooth on a fresh install, before anything has warmed up.
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
        // Optimised like a release (not debuggable, so animations run at real speed), but signed
        // with the debug key so it installs over a debug build and keeps the app's data.
        // `./gradlew :app:installBenchmark` to judge smoothness on a device.
        create("benchmark") {
            initWith(getByName("release"))
            signingConfig = signingConfigs.getByName("debug")
            matchingFallbacks += listOf("release")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    buildFeatures {
        compose = true
    }

    sourceSets["main"].kotlin.srcDirs("src/main/kotlin")
    sourceSets["test"].kotlin.srcDirs("src/test/kotlin")
}

dependencies {
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")

    // Compose BOM pins every androidx.compose.* artifact below to compatible versions —
    // bump this one line instead of each dependency individually.
    implementation(platform("androidx.compose:compose-bom:2024.09.03"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.activity:activity-compose:1.9.2")
    implementation("androidx.lifecycle:lifecycle-viewmodel-ktx:2.8.7")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
    implementation("androidx.lifecycle:lifecycle-service:2.8.7")
    // LifecycleEventEffect: re-check permissions when returning from system settings.
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")

    // Room: room-runtime + room-ktx for the runtime/Flow support, kapt for the compiler
    // since it generates DAO implementations. Not using KSP here — KSP releases are
    // pinned to exact Kotlin patch versions, and kapt (bundled with the Kotlin Gradle
    // plugin itself) avoids needing to guess a matching KSP version string.
    implementation("androidx.room:room-runtime:2.6.1")
    implementation("androidx.room:room-ktx:2.6.1")
    kapt("androidx.room:room-compiler:2.6.1")

    // Per-app language (AppCompatDelegate.setApplicationLocales) on Android 8+; on 13+ it
    // delegates to the system's per-app language setting.
    implementation("androidx.appcompat:appcompat:1.7.0")

    // App settings (theme, ring style, timer options) — small key/value store with a Flow API.
    implementation("androidx.datastore:datastore-preferences:1.1.1")
    // Writing backups into a user-chosen folder (Storage Access Framework tree URI).
    implementation("androidx.documentfile:documentfile:1.0.1")
    // Full Material 3 colour schemes from a single seed colour (custom accent colours).
    // 2.0.0 is the last release built against Kotlin 2.0.20, matching this project.
    implementation("com.materialkolor:material-kolor:2.0.0")
    debugImplementation("androidx.compose.ui:ui-tooling")
    implementation("androidx.compose.ui:ui-tooling-preview")

    testImplementation("junit:junit:4.13.2")
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.9.0")
}

// `installDebug` and `installRelease` already exist thanks to the signingConfig above —
// this just bundles both into one command for convenience.
tasks.register("installAllVariants") {
    group = "install"
    description = "Builds and installs both the debug and release APKs on every adb-connected device."
    dependsOn("installDebug", "installRelease")
}
