package com.dontsaybojio.reisje.platform

import kotlin.test.Test
import kotlin.test.assertEquals

class BrowserDataSafetyTest {
    @Test
    fun onlyWebKitClearsDataByItself() {
        assertEquals(DataSafety.Expires, dataSafetyOf(installed = false, vendor = "Apple Computer, Inc."))
        assertEquals(DataSafety.InBrowser, dataSafetyOf(installed = false, vendor = "Google Inc."))
        assertEquals(DataSafety.InBrowser, dataSafetyOf(installed = false, vendor = ""), "Firefox names no vendor")
    }

    @Test
    fun installedIsSafeEverywhere() {
        assertEquals(DataSafety.Safe, dataSafetyOf(installed = true, vendor = "Apple Computer, Inc."))
        assertEquals(DataSafety.Safe, dataSafetyOf(installed = true, vendor = "Google Inc."))
    }
}
