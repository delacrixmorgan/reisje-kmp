plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.compose.compiler)
    alias(libs.plugins.kotlin.serialization)
}

android {
    namespace = "com.dontsaybojio.reisje.android"
    compileSdk { version = release(libs.versions.android.compileSdk.get().toInt()) { minorApiLevel = 1 } }

    defaultConfig {
        applicationId = "com.dontsaybojio.reisje.android"
        minSdk = libs.versions.android.minSdk.get().toInt()
        targetSdk = libs.versions.android.targetSdk.get().toInt()
        versionCode = 1
        versionName = "0.1.0"
    }

    buildTypes {
        debug {
            // Local proxy (`npm run dev` in proxy/), reached via `adb reverse tcp:8787 tcp:8787` (emulator or phone).
            buildConfigField("String", "PROXY_BASE_URL", "\"http://localhost:8787\"")
        }
        release {
            isMinifyEnabled = false
            // TODO(phase 0): set to the deployed proxy URL once `wrangler deploy` has run.
            buildConfigField("String", "PROXY_BASE_URL", "\"https://reisje-proxy.example.workers.dev\"")
        }
    }

    buildFeatures {
        buildConfig = true
    }
}

dependencies {
    implementation(project(":shared"))
    implementation(libs.androidx.activity.compose)
    implementation(libs.compose.runtime)
    implementation(libs.androidx.glance.appwidget)
    implementation(libs.androidx.work.runtime)
    implementation(libs.kotlinx.serialization.json)
    // Phase 6: the widget code uses the shared countdown rules (kotlinx-datetime) and the app's graph (Koin).
    implementation(libs.kotlinx.datetime)
    implementation(libs.koin.core)
}
