package com.dontsaybojio.reisje.data

internal actual inline fun <T> browserErrorsAsIo(block: () -> T): T = block()
