plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.compose.compiler)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.androidx.baselineprofile)
}

android {
    namespace = "com.dontsaybojio.reisje.android"
    compileSdk { version = release(libs.versions.android.compileSdk.get().toInt()) { minorApiLevel = 1 } }

    defaultConfig {
        applicationId = "com.dontsaybojio.reisje.android"
        minSdk = libs.versions.android.minSdk.get().toInt()
        targetSdk = libs.versions.android.targetSdk.get().toInt()
        versionCode = 1
        versionName = "2026.1"
    }

    buildTypes {
        debug {
            // The deployed proxy. To test proxy changes, use http://localhost:8787 with `npm run dev` in proxy/
            // and `adb reverse tcp:8787 tcp:8787`.
            buildConfigField("String", "PROXY_BASE_URL", "\"https://reisje-api.dontsaybojio.com\"")
        }
        release {
            isMinifyEnabled = false
            // The deployed proxy: the custom domain in proxy/wrangler.jsonc.
            buildConfigField("String", "PROXY_BASE_URL", "\"https://reisje-api.dontsaybojio.com\"")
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
    // Installs the baseline profile when the app didn't come from Google Play.
    implementation(libs.androidx.profileinstaller)
    baselineProfile(project(":baselineprofile"))
}
