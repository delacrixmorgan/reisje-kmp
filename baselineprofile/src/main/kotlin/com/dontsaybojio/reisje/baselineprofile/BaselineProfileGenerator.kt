package com.dontsaybojio.reisje.baselineprofile

import androidx.benchmark.macro.junit4.BaselineProfileRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Writes the app's baseline profile: the code ART compiles ahead of time at install, so the first
 * launches don't run it interpreted. Run it with `./gradlew :androidApp:generateBaselineProfile`.
 */
@RunWith(AndroidJUnit4::class)
class BaselineProfileGenerator {
    @get:Rule
    val rule = BaselineProfileRule()

    /** Cold start to Home with its trains. Also the startup profile, for the dex layout once R8 is on. */
    @Test
    fun startup() = rule.collect(packageName = targetAppId, includeInStartupProfile = true) {
        pressHome()
        openHomeWithFavourite()
    }

    /** A new install: Welcome, Nearest station, New favourite, then Home. */
    @Test
    fun firstLaunch() = rule.collect(packageName = targetAppId, includeInStartupProfile = false) {
        pressHome()
        resetToNewInstall()
        openHomeWithFavourite()
    }

    /** What people do next: open a route, look at later trains, open Settings. */
    @Test
    fun browse() = rule.collect(packageName = targetAppId, includeInStartupProfile = false) {
        pressHome()
        openHomeWithFavourite()
        browse()
    }
}
