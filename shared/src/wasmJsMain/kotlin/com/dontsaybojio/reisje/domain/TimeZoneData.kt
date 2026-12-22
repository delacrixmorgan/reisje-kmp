@file:OptIn(ExperimentalWasmJsInterop::class)

package com.dontsaybojio.reisje.domain

/** The time zones themselves: without this npm package, "Europe/Amsterdam" ([Amsterdam]) throws in a browser. */
@JsModule("@js-joda/timezone")
private external object JsJodaTimeZoneModule

// Loading it is all that's needed: it adds its zones to the js-joda that kotlinx-datetime uses.
@Suppress("unused")
private val timeZones = JsJodaTimeZoneModule
