package com.headunit.launcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Warnings without a route, voice assistants, the order of stops, jams, a trip for the car, and an emergency. */
class EverydayTest {
    // driving north on the A 7 at 120 km/h
    private val me = Fix(LL(53.0, 10.0), 0.0, 33.0, 0.0)
    private fun km(north: Double, east: Double = 0.0) = LL(53.0 + north / 111.2, 10.0 + east / 66.9)

    @Test fun onlyWhatIsAheadAndYourWay() {
        assertEquals(5000.0, MotorwayWatch.freeAhead(me, listOf(km(5.0), km(8.0)))!!, 30.0)
        assertNull(MotorwayWatch.freeAhead(me, listOf(km(-5.0), km(-2.0))))
        // the other carriageway
        assertNull(MotorwayWatch.freeAhead(me, listOf(km(8.0), km(5.0))))
        assertNull(MotorwayWatch.freeAhead(me, listOf(km(20.0), km(25.0)))); assertNull(MotorwayWatch.freeAhead(me, listOf(km(1.0, 6.0))))
        // a wrong-way driver on either one, from where the stretch is nearest
        assertEquals(5000.0, MotorwayWatch.freeAhead(me, listOf(km(8.0), km(5.0)), eitherWay = true)!!, 30.0)
        assertNull(MotorwayWatch.freeAhead(me, emptyList()))
    }

    @Test fun theSameRoadByItsNumber() {
        assertTrue(MotorwayWatch.sameRoad("Stau, B 27 Tübingen", "B27 Stuttgarter Straße")); assertFalse(MotorwayWatch.sameRoad("B 270", "B 27"))
        assertFalse(MotorwayWatch.sameRoad("Hauptstraße", "Hauptstraße")); assertFalse(MotorwayWatch.sameRoad("A 7", ""))
        fun inc(cat: String, delay: Int) = Incident("x", cat, "", delay, emptyList())
        assertTrue(MotorwayWatch.worthSaying(inc("jam", 300))); assertFalse(MotorwayWatch.worthSaying(inc("jam", 60))); assertFalse(MotorwayWatch.worthSaying(inc("roadWorks", 600)))
        assertTrue(MotorwayWatch.worthSaying(inc("roadClosed", 0)))
    }

    @Test fun whatAssistantsAsk() {
        val p = VoiceActions.params("geo.action:?act=report_hazard&hazard_type=construction&road_direction=this_side")
        assertEquals("report_hazard", p["act"]); assertEquals("roadworks", VoiceActions.report(p))
        assertEquals("accident", VoiceActions.report(VoiceActions.params("geo.action:?act=report_crash&accident_type=major")))
        assertNull(VoiceActions.report(VoiceActions.params("geo.action:?act=mute"))); assertTrue(VoiceActions.params("geo.action:").isEmpty())
    }

    @Test fun shortestOrderOfStops() {
        val stops = listOf(km(30.0), km(10.0), km(20.0))
        assertEquals(listOf(1, 2, 0), TripHelpers.order(km(0.0), stops, km(40.0)))
        assertEquals(listOf(0), TripHelpers.order(km(0.0), stops.take(1), km(40.0)))
        val many = (1..9).map { km((it * 7 % 10) * 5.0, (it % 3) * 4.0) }; val best = TripHelpers.order(km(0.0), many, km(60.0))
        assertEquals((0..8).toList(), best.sorted()); assertTrue(TripHelpers.length(km(0.0), best.map { many[it] }, km(60.0)) <= TripHelpers.length(km(0.0), many, km(60.0)))
    }

    @Test fun theRouteWithTheLeastJam() {
        assertEquals(1, TripHelpers.leastJam(listOf(3600.0, 4200.0), listOf(1200.0, 60.0)))
        // much longer, or hardly less jam: the quickest
        assertEquals(0, TripHelpers.leastJam(listOf(3600.0, 5400.0), listOf(1200.0, 60.0))); assertEquals(0, TripHelpers.leastJam(listOf(3600.0, 3700.0), listOf(300.0, 100.0)))
    }

    @Test fun aTripForTheCar() {
        val now = 1_700_000_000_000L
        val t = KeptTrip.Trip(Place("Ziel", "Ort", LL(48.1, 11.5)), listOf(Place("Halt", "", LL(48.0, 11.0))), "A 8", now)
        val back = KeptTrip.parse(KeptTrip.text(t), now + 60_000L)!!
        assertEquals("Ziel", back.dest.name); assertEquals(11.0, back.stops.single().pos.lon, 1e-9); assertEquals("A 8", back.via)
        assertNull(KeptTrip.parse(KeptTrip.text(t), now + 25 * 3600_000L)); assertNull(KeptTrip.parse("kaputt", now)); assertNotNull(back)
    }

    @Test fun emergencyNumbersAndDirections() {
        assertEquals("112", Emergency.number("DE")); assertEquals("911", Emergency.number("us"))
        assertEquals("north", Emergency.way(359.0)); assertEquals("south-east", Emergency.way(130.0)); assertEquals("north-west", Emergency.way(-45.0))
        assertEquals("48.10000, 11.50000", Emergency.coordinates(LL(48.1, 11.5)))
    }
}
