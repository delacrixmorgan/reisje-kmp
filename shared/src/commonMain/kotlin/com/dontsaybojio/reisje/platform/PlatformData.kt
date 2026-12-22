package com.dontsaybojio.reisje.platform

/**
 * Deletes what the platform keeps for the app outside its data folder (Reset app). iOS: the app's own
 * language and saved web responses. Android keeps nothing there.
 */
expect fun clearPlatformData()
