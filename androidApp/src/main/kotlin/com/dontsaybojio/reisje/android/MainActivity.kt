package com.dontsaybojio.reisje.android

import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.dontsaybojio.reisje.App
import com.dontsaybojio.reisje.platform.DeepLinks

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        // The launch theme was for the system's splash; the app draws its own from here (ui/splash/Splash.kt).
        setTheme(R.style.Theme_Reisje)
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        val hooks = (application as ReisjeApplication).hooks.copy(
            // Debug builds: `adb shell am start -n …/.MainActivity --esa reisje -reisjeFirstLaunch`.
            launchFlags = intent?.getStringArrayExtra("reisje")?.toSet().orEmpty(),
        )
        // A widget tap (reisje://route/<id>); not again when the activity is re-created.
        if (savedInstanceState == null) DeepLinks.open(intent?.dataString)
        // The same picture is already underneath, so the system's splash goes at once, without its own
        // exit animation. A restored activity has no splash of its own and keeps the system's.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && savedInstanceState == null) {
            splashScreen.setOnExitAnimationListener { it.remove() }
        }
        setContent { App(hooks) }
    }

    /** A widget tapped while the app is open (singleTop): its route comes to the front. */
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        DeepLinks.open(intent.dataString)
    }
}
