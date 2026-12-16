plugins {
    id("com.android.library")
    id("org.jetbrains.kotlin.android")
}

// Updating from GitHub, shared by the launcher (:app) and People (:phone): one fix reaches both apps.
// A change here rebuilds and releases both, so both workflows watch this folder.
android {
    namespace = "codes.gibber.updates"
    compileSdk = 35

    defaultConfig {
        minSdk = 26
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
    testOptions {
        unitTests.isReturnDefaultValues = true
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.7.3")
    testImplementation("junit:junit:4.13.2")
    // The real org.json, so tests can read GitHub's answers: Android's stub returns empty values.
    testImplementation("org.json:json:20240303")
}
