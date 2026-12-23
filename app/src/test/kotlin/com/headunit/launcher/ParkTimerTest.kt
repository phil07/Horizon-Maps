package com.headunit.launcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ParkTimerTest {
    private val min = 60_000L

    @Test fun theReminderIsAskedForInTime() {
        val end = 10_000 * min
        assertEquals(end - 13 * min, ParkTimer.remindAt(end, 120))
        assertEquals(end - 13 * min, ParkTimer.remindAt(end, 30))
        assertEquals(end - 5 * min, ParkTimer.remindAt(end, 10))
    }

    @Test fun aSavedTimeIsReadUntilItEnds() {
        val r = ParkTimer.parse("5000,51.5,7.25,60", 1000)!!
        assertEquals(60, r.minutes); assertEquals(LL(51.5, 7.25), r.car)
        assertNull(ParkTimer.parse("5000,,,60", 1000)!!.car); assertEquals(60, ParkTimer.parse("5000,,,60", 1000)!!.minutes)
        assertEquals(0, ParkTimer.parse("5000,51.5,7.25", 1000)!!.minutes)   // the app from before
        assertNull(ParkTimer.parse("5000,51.5,7.25,60", 5000)); assertNull(ParkTimer.parse("", 0))
    }

    @Test fun theWalkBack() { assertEquals(1, ParkTimer.walkMin(10.0)); assertEquals(16, ParkTimer.walkMin(1000.0)) }
}
