import java.util.Properties

// The Google Maps API key is read from local.properties — a file Git never
// commits, so the key stays out of the repository. Add the line
//   MAPS_API_KEY=your_key_here
// next to sdk.dir in local.properties, then sync and rebuild. Until the key
// is set the app still compiles and runs; the map itself renders blank with
// a log asking for the key.
val localProperties = Properties().apply {
    val localPropertiesFile = rootProject.file("local.properties")
    if (localPropertiesFile.exists()) {
        localPropertiesFile.inputStream().use { stream -> load(stream) }
    }
}

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.google.services)
    alias(libs.plugins.ksp)

}

android {
    namespace = "com.fcitu.smartfix"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.fcitu.smartfix"
        minSdk = 26
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        // Injected into AndroidManifest's com.google.android.geo.API_KEY meta-data.
        manifestPlaceholders["MAPS_API_KEY"] = localProperties.getProperty("MAPS_API_KEY") ?: ""
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }

    kotlinOptions {
        jvmTarget = "11"
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }
}

dependencies {
    // -- Room (local image storage metadata) --
    implementation(libs.room.runtime)
    implementation(libs.room.ktx)
    ksp(libs.room.compiler)
    // ── Firebase ────────────────────────────────────
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.firestore)             // Firestore (no -ktx)
    implementation(libs.firebase.auth)                  // Auth (no -ktx)
    implementation(libs.firebase.realtime.database)     // Realtime DB for tracking
    implementation(libs.firebase.messaging)
    implementation(libs.firebase.appcheck)
    implementation(libs.firebase.functions)

// ── Google Play Services Location & Maps ───────
    implementation(libs.play.services.location)
    implementation(libs.play.services.maps)
    implementation(libs.maps.compose)                   // Jetpack Compose wrappers for Google Maps
    implementation(libs.play.services.auth)
    // ── Core ──────────────────────────────────────────
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel)
    implementation(libs.androidx.activity.compose)
    implementation(libs.kotlinx.datetime)

    // ── Compose ───────────────────────────────────────
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.compose.navigation)
    implementation(libs.compose.lifecycle.runtime)

    // ── Squircle Shape ───────────────────────────────────────
    implementation(libs.squircle.shape)

    // ── Koin ──────────────────────────────────────────
    implementation(libs.koin.android)
    implementation(libs.koin.compose)

    // ── Networking ────────────────────────────────────
    implementation(libs.retrofit.core)
    implementation(libs.okhttp.core)
    implementation(libs.retrofit2.kotlinx.serialization.converter)
    implementation(libs.okhttp.logging)

    // ── Serialization ─────────────────────────────────
    implementation(libs.kotlinx.serialization.json)

    // ── DataStore ─────────────────────────────────────
    implementation(libs.androidx.datastore.preferences)

    // ── Coroutines ────────────────────────────────────
    implementation(libs.coroutines.core)
    implementation(libs.coroutines.android)
    implementation(libs.kotlinx.coroutines.play.services)

    // ── Image Loading ─────────────────────────────────
    implementation(libs.coil.compose)
    implementation("com.google.android.gms:play-services-location:21.3.0")

    // ── Testing ───────────────────────────────────────
    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
}
