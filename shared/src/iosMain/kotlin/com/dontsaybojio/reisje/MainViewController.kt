package com.dontsaybojio.reisje

import androidx.compose.ui.window.ComposeUIViewController
import com.dontsaybojio.reisje.platform.AppVersion
import com.dontsaybojio.reisje.platform.IosLinkOpener
import com.dontsaybojio.reisje.platform.IosLocationProvider
import com.dontsaybojio.reisje.platform.PlatformHooks
import com.dontsaybojio.reisje.platform.WidgetBridge
import com.dontsaybojio.reisje.ui.debug.DeveloperScreens
import kotlinx.cinterop.ExperimentalForeignApi
import platform.Foundation.NSApplicationSupportDirectory
import platform.Foundation.NSBundle
import platform.Foundation.NSFileManager
import platform.Foundation.NSProcessInfo
import platform.Foundation.NSTemporaryDirectory
import platform.Foundation.NSUserDomainMask
import platform.UIKit.UIViewController

/** Called from Swift (iosApp/iosApp/SceneDelegate.swift): the window's root view controller. */
fun MainViewController(proxyBaseUrl: String, isDebugBuild: Boolean, widgetBridge: WidgetBridge): UIViewController {
    val hooks = PlatformHooks(
        proxyBaseUrl = proxyBaseUrl,
        widgetBridge = widgetBridge,
        dataDirectory = dataDirectory(),
        debugScreens = if (isDebugBuild) DeveloperScreens else null,
        location = IosLocationProvider(),
        links = IosLinkOpener(),
        version = AppVersion(name = infoText("CFBundleShortVersionString"), build = infoText("CFBundleVersion")),
        // Debug builds: UI tests pass these as launch arguments.
        launchFlags = NSProcessInfo.processInfo.arguments.filterIsInstance<String>().filter { it.startsWith("-reisje") }.toSet(),
    )
    return ReisjeRootViewController(ComposeUIViewController { App(hooks) })
}

private fun infoText(key: String): String = NSBundle.mainBundle.objectForInfoDictionaryKey(key) as? String ?: ""

/**
 * The App Group container, shared with the WidgetKit extension. Falls back to the app's own
 * Application Support folder if the entitlement is missing (e.g. an unsigned build).
 */
@OptIn(ExperimentalForeignApi::class)
private fun dataDirectory(): String {
    val files = NSFileManager.defaultManager
    // Same Info.plist key the Swift widget bridge and the widget extension read.
    val group = (NSBundle.mainBundle.objectForInfoDictionaryKey("ReisjeAppGroup") as? String)
        ?.let { files.containerURLForSecurityApplicationGroupIdentifier(it)?.path }
    val base = group ?: files.URLForDirectory(NSApplicationSupportDirectory, NSUserDomainMask, null, true, null)?.path
    return "${base ?: NSTemporaryDirectory()}/data"
}
