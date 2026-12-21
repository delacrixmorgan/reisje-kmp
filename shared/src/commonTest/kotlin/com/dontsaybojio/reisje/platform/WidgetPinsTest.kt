package com.dontsaybojio.reisje.platform

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalCoroutinesApi::class)
class WidgetPinsTest {

    @Test
    fun onlyReportsWidgetsPlacedWhileListening() = runTest {
        WidgetPins.onPlaced("before")
        val seen = mutableListOf<String>()
        val job = launch(UnconfinedTestDispatcher(testScheduler)) { WidgetPins.placed.collect { seen += it } }
        WidgetPins.onPlaced("work")
        assertEquals(listOf("work"), seen)
        job.cancel()
    }
}
