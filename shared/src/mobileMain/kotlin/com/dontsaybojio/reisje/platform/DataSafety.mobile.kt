package com.dontsaybojio.reisje.platform

actual fun dataSafety(): DataSafety = DataSafety.Safe

internal actual fun askToKeepData() {}
