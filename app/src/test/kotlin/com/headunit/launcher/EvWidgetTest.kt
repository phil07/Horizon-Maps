package com.headunit.launcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** The battery level from the car maker's widget. */
class EvWidgetTest {
    @Test fun readsTheLevelAndNotTheTarget() {
        assertEquals(63, EvWidget.findPct(listOf("Ladeziel 80 %", "Akku: 63 %")))
        assertEquals(78, EvWidget.findPct(listOf("ID.7", "78%", "312 km")))
        assertNull(EvWidget.findPct(listOf("Ladelimit 80 %", "312 km")))
    }

    @Test fun readsTheRange() {
        assertEquals(212, EvWidget.findKm(listOf("63 %", "212", "km")))
        assertNull(EvWidget.findKm(listOf("63 %")))
    }
}
