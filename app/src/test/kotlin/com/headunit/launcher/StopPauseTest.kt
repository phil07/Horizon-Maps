package com.headunit.launcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class StopPauseTest {
    private val dest = LL(48.3, 11.5); private val stop = Place("Bäcker", "", LL(48.1, 11.5))
    private fun north(m: Double) = LL(stop.pos.lat + m / 111_195.0, stop.pos.lon)
    private var now = 1_000_000L
    private fun StopPause.at(m: Double, kmh: Double, still: Boolean = false, acc: Double = 5.0, known: Boolean = true): Boolean { now += 1000; return tick(north(m), kmh / 3.6, still, acc, now, known, dest) }
    private fun rested(left: Int = 1) = StopPause().also { p -> p.reached(stop, left, dest); repeat(25) { _ -> p.at(30.0, 0.0) }; assertNotNull(p.on) }

    @Test fun onlyStandingThereForAWhileIsARest() {
        val p = StopPause(); p.reached(stop, 1, dest)
        for (m in -70..400 step 10) assertFalse(p.at(m.toDouble(), 36.0))
        assertNull("driven past", p.on)
        p.at(600.0, 36.0); repeat(60) { p.at(600.0, 0.0) }
        assertNull("lights further on", p.on)
        val q = StopPause(); q.reached(stop, 1, dest)
        repeat(15) { q.at(20.0, 0.0) }; q.at(30.0, 15.0); repeat(15) { q.at(40.0, 0.0) }
        assertNull("two short waits", q.on)
        repeat(8) { q.at(40.0, 4.0, still = true) }
        assertEquals("small made-up speeds while standing count as standing", stop, q.on?.place)
    }

    @Test fun drivingOffEndsItButWalkingAndDriftDoNot() {
        val p = rested()
        for (m in 30..330 step 2) assertFalse(p.at(m.toDouble(), 6.0))
        assertFalse("one jump of the GPS", p.at(400.0, 40.0)); assertFalse(p.at(30.0, 0.0))
        assertFalse("too rough to tell", p.at(90.0, 30.0, acc = 80.0)); assertFalse(p.at(100.0, 30.0, acc = 80.0))
        assertNotNull(p.on)
        assertFalse(p.at(60.0, 20.0)); assertTrue(p.at(70.0, 25.0)); assertNull(p.on)
        repeat(60) { p.at(75.0, 0.0) }; assertNull("the same stop isn't rested at twice", p.on)
        val q = rested(); assertTrue("a unit that gives no speed", q.at(300.0, 0.0, known = false))
    }

    @Test fun theStopsAreCountedAndTheButtonGoesOn() {
        val p = rested(left = 1); assertEquals(1 to 2, p.on!!.no to p.on!!.of)
        p.go(); repeat(60) { p.at(30.0, 0.0) }; assertNull("pressed while parked: stays off", p.on)
        p.reached(stop, 0, dest); repeat(25) { p.at(30.0, 0.0) }; assertEquals(2 to 2, p.on!!.no to p.on!!.of)
        now += 1000; assertFalse(p.tick(north(30.0), 0.0, true, 5.0, now, true, LL(50.0, 8.0))); assertNull("another destination", p.on)
        p.reached(stop, 2, LL(50.0, 8.0)); assertNull(p.on)
    }
}
