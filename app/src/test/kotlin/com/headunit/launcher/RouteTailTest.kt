package com.headunit.launcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** An online route that stops short of the destination gets its last stretch from OpenStreetMap (original #731). */
class RouteTailTest {
    private val m = 1 / 111_195.0
    private fun p(east: Double, north: Double) = LL(north * m, east * m)
    private fun route(pts: List<LL>, secs: Double, steps: List<Step> = emptyList(), lanes: List<LaneSec> = emptyList(), sev: IntArray = IntArray(0)): Route {
        val cum = DoubleArray(pts.size); for (i in 1 until pts.size) cum[i] = cum[i - 1] + Geo.dist(pts[i - 1], pts[i])
        return Route(pts, cum, steps, cum.last(), secs, 0.0, lanes, sev)
    }
    /** 3 km east. */
    private val online = route((0..30).map { p(it * 100.0, 0.0) }, 300.0,
        listOf(Step(0.0, "DEPART", "", ""), Step(1000.0, "TURN_LEFT", "A", ""), Step(3000.0, "ARRIVE", "", "")), listOf(LaneSec(900.0, 1000.0, emptyList()), LaneSec(2900.0, 3000.0, emptyList())), IntArray(30) { 2 })

    @Test fun onlyALongGapCounts() {
        assertNull(RouteTail.gap(online, p(3000.0, 100.0)))
        assertEquals(1000.0, RouteTail.gap(online, p(3000.0, 1000.0))!!, 5.0)
    }

    @Test fun theEndIsPutOn() {
        val tail = route((0..10).map { p(3000.0, it * 100.0) }, 120.0, listOf(Step(0.0, "DEPART", "", ""), Step(500.0, "TURN_RIGHT", "B", ""), Step(1000.0, "ARRIVE_LEFT", "", "")))
        assertTrue(RouteTail.good(tail, p(3000.0, 1000.0), 1000.0)); assertNull(RouteTail.backTo(online, tail))
        online.from = "tomtom"; online.limits = listOf(LimitSec(0.0, 3000.0, 13.9))
        val r = RouteTail.attach(online, 30, tail)
        assertEquals(4000.0, r.len, 5.0); assertEquals(420.0, r.time, 0.1); assertEquals(1000.0, r.tail, 5.0); assertEquals("tomtom", r.from)
        assertEquals(listOf("DEPART", "TURN_LEFT", "TURN_RIGHT", "ARRIVE_LEFT"), r.steps.map { it.maneuver })
        assertEquals(3500.0, r.steps[2].off, 5.0)
        assertEquals(r.pts.size - 1, r.sev.size); assertEquals(2, r.sev[29]); assertEquals(0, r.sev[30])
        for (i in 1 until r.cum.size) assertTrue(r.cum[i] > r.cum[i - 1])
        assertNull(RouteTail.gap(r, p(3000.0, 1000.0)))
    }

    @Test fun goingBackAlongTheRouteIsNoticed() {
        // (back 800 m the way you came, then off to the north)
        val tail = route((0..8).map { p(3000.0 - it * 100.0, 3.0) } + (1..5).map { p(2200.0, it * 100.0) }, 200.0)
        val back = RouteTail.backTo(online, tail)
        assertNotNull(back); assertTrue("$back", back!! in 2050.0..2250.0)
        // (left at 2 km: what was known about the rest of the route goes)
        val r = RouteTail.attach(online, 20, route(listOf(p(2000.0, 0.0), p(2200.0, 0.0), p(2200.0, 500.0)), 60.0))
        assertEquals(2700.0, r.len, 5.0); assertEquals(260.0, r.time, 1.0); assertEquals(1, r.lanes.size)
    }

    @Test fun aLongWayRoundOrAnotherDeadEndIsNot() {
        assertFalse(RouteTail.good(route(listOf(p(3000.0, 0.0), p(20000.0, 0.0), p(3000.0, 1000.0)), 900.0), p(3000.0, 1000.0), 1000.0))
        assertFalse(RouteTail.good(route(listOf(p(3000.0, 0.0), p(3000.0, 600.0)), 60.0), p(3000.0, 1000.0), 1000.0))
    }

    @Test fun streetNamesComeBeforePlaces() {
        for (sat in listOf(null, SatLook(emptyList(), 1.0, 1.0, 1.0, false))) {
            val ls = org.json.JSONObject(MapLibreEngine.withScenery(OsmStyle.json(true), true, "key", sat = sat)).getJSONArray("layers")
            val ids = (0 until ls.length()).map { ls.getJSONObject(it).getString("id") }
            val name = ids.indexOf("road-label")
            assertEquals(name + 1, ids.indexOf("road-shield")); assertEquals(1, ids.count { it == "road-shield" }); assertEquals(ids.size, ids.toSet().size)
            assertTrue(ids.withIndex().filter { it.value.startsWith("poi-") && it.value != "poi-r1-fuel" }.all { it.index < name })
            assertTrue(ids.indexOf("poi-r1-fuel") > name && ids.indexOf("place-city") > name)
        }
    }
}
