package com.dontsaybojio.reisje.android

import android.app.Application
import com.dontsaybojio.reisje.android.widget.AndroidWidgetBridge
import com.dontsaybojio.reisje.android.widget.RouteWidgets
import com.dontsaybojio.reisje.di.initKoin
import com.dontsaybojio.reisje.platform.AndroidLocationProvider
import com.dontsaybojio.reisje.platform.PlatformHooks
import java.io.File

/**
 * Starts the shared graph for the whole process, so the activity, the widgets, their settings screen
 * and background refreshes all use the same favourites and caches (phase 6).
 */
class ReisjeApplication : Application() {
    lateinit var hooks: PlatformHooks
        private set

    override fun onCreate() {
        super.onCreate()
        hooks = PlatformHooks(
            proxyBaseUrl = BuildConfig.PROXY_BASE_URL,
            platformName = "Android",
            widgetBridge = AndroidWidgetBridge(this),
            dataDirectory = dataDirectory(this),
            isDebugBuild = BuildConfig.DEBUG,
            location = AndroidLocationProvider(this),
        )
        initKoin(hooks)
        RouteWidgets.keepRefreshing(this)
    }

    companion object {
        fun dataDirectory(app: Application): String = File(app.filesDir, "data").absolutePath
    }
}
