plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.kmp.library)
    alias(libs.plugins.compose.multiplatform)
    alias(libs.plugins.compose.compiler)
    alias(libs.plugins.kotlin.serialization)
}

kotlin {
    android {
        namespace = "com.dontsaybojio.reisje.shared"
        compileSdk { version = release(libs.versions.android.compileSdk.get().toInt()) { minorApiLevel = 1 } }
        minSdk = libs.versions.android.minSdk.get().toInt()
        androidResources { enable = true }
        withHostTest { }
    }

    listOf(iosArm64(), iosSimulatorArm64()).forEach { target ->
        target.binaries.framework {
            baseName = "Shared"
            isStatic = true
        }
    }

    wasmJs {
        browser()
        // Only for the tests: without it, Skiko (Compose's drawing engine) isn't loaded. The site is webApp's.
        binaries.executable()
    }

    applyDefaultHierarchyTemplate()

    sourceSets {
        // Android and iOS: what they share and browsers don't have, which is files.
        val mobileMain = create("mobileMain") { dependsOn(commonMain.get()) }
        val mobileTest = create("mobileTest") { dependsOn(commonTest.get()) }
        androidMain.get().dependsOn(mobileMain)
        iosMain.get().dependsOn(mobileMain)
        getByName("androidHostTest").dependsOn(mobileTest)
        iosTest.get().dependsOn(mobileTest)

        commonMain.dependencies {
            implementation(libs.compose.runtime)
            // SharedTransitionLayout: Home's cards grow into Route's header.
            implementation(libs.compose.animation)
            implementation(libs.compose.foundation)
            implementation(libs.compose.ui)
            implementation(libs.compose.components.resources)
            implementation(libs.navigation3.ui)
            implementation(libs.lifecycle.runtime.compose)
            implementation(libs.lifecycle.viewmodel.compose)
            implementation(libs.lifecycle.viewmodel.navigation3)
            implementation(libs.koin.core)
            implementation(libs.koin.compose.viewmodel)
            implementation(libs.kotlinx.io.core)
            implementation(libs.datastore.core.okio)
            implementation(libs.okio)
            implementation(libs.ktor.client.core)
            implementation(libs.ktor.client.content.negotiation)
            implementation(libs.ktor.serialization.kotlinx.json)
            implementation(libs.kotlinx.serialization.json)
            implementation(libs.kotlinx.datetime)
            implementation(libs.kotlinx.coroutines.core)
        }
        commonTest.dependencies {
            implementation(libs.kotlin.test)
            implementation(libs.kotlinx.coroutines.test)
            implementation(libs.ktor.client.mock)
        }
        androidMain.dependencies {
            implementation(libs.ktor.client.okhttp)
            implementation(libs.kotlinx.coroutines.android)
            implementation(libs.kotlinx.coroutines.play.services)
            implementation(libs.play.services.location)
            // rememberLauncherForActivityResult, for the location prompt.
            implementation(libs.androidx.activity.compose)
        }
        iosMain.dependencies {
            implementation(libs.ktor.client.darwin)
        }
        wasmJsMain.dependencies {
            implementation(libs.ktor.client.js)
            implementation(libs.kotlinx.browser)
            // Browsers give kotlinx-datetime no time zones of their own.
            implementation(npm("@js-joda/timezone", libs.versions.jsJodaTimezone.get()))
        }
    }
}

compose.resources {
    packageOfResClass = "com.dontsaybojio.reisje.resources"
}
