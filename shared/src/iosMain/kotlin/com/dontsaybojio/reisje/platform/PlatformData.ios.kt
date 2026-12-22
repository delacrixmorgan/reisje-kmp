package com.dontsaybojio.reisje.platform

import platform.Foundation.NSURLCache
import platform.Foundation.NSUserDefaults

actual fun clearPlatformData() {
    NSUserDefaults.standardUserDefaults.removeObjectForKey(LANGUAGES)
    // iOS keeps answers from the proxy, whose addresses name the stations.
    NSURLCache.sharedURLCache.removeAllCachedResponses()
}
