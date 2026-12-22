package com.dontsaybojio.reisje.platform

import platform.Foundation.NSURL
import platform.UIKit.UIApplication

class IosLinkOpener : LinkOpener {
    override fun open(url: String, onFailed: () -> Unit) {
        val nsUrl = NSURL.URLWithString(url) ?: return onFailed()
        UIApplication.sharedApplication.openURL(nsUrl, options = emptyMap<Any?, Any>()) { opened -> if (!opened) onFailed() }
    }
}
