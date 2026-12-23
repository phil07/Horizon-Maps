package com.headunit.launcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** The charging stops of a trip. The car here takes 0.2 kWh a km all the way and has a 60 kWh battery, so 300 km of range. */
class EvPlannerTest {
    private fun planner(km: Int, nowKwh: Double = 60.0, fromKm: Int = 0) = EvPlanner(
        DoubleArray(km + 1) { it * 0.2 }, km * 1000.0, fromKm * 1000.0, nowKwh, 60.0, destKwh = 10.0, chargerKwh = 6.0,
    ) { from, to, kw, _ -> Math.round((to - from) / 100.0 * 60.0 / (kw ?: 50) * 60.0).toInt() }

    private fun charger(km: Int, kw: Int? = 150, name: String = "A", detour: Int = 2) =
        Nearby(Place(name, "", LL(50.0, 10.0 + km / 100.0)), km * 1000.0, "", detourMin = detour, kw = kw, op = name)
    private val liked = { n: Nearby -> n.op == "B" }

    @Test fun noStopWhenTheBatteryReaches() {
        assertTrue(planner(250).reaches())
        assertTrue(planner(250).plan(listOf(charger(100))).stops.isEmpty())
        assertFalse(planner(251).reaches())
        assertFalse(planner(240).reaches(spareKwh = 4.8))
    }

    @Test fun theFurthestChargerInReachAndOnlyTheChargeNeeded() {
        val p = planner(400).plan(listOf(charger(100), charger(260), charger(280)))
        assertNull(p.short)
        // 280 km would leave 4 kWh, less than the 6 wanted
        assertEquals(listOf(260_000.0), p.stops.map { it.n.dist })
        // 60 - 52 = 8 kWh on arrival; 140 km take 28 and 10 are to be left
        assertEquals(13, p.stops[0].arrPct); assertEquals(63, p.stops[0].toPct)
        assertEquals(12, p.stops[0].minutes)
        assertEquals((12 + EvPlan.PLUG_MIN + 2) * 60.0, p.extraSecs, 0.01)
    }

    @Test fun severalStopsOnALongTrip() {
        val p = planner(900).plan((50..850 step 50).map { charger(it) })
        assertNull(p.short)
        assertEquals(listOf(250, 500, 750), p.stops.map { (it.n.dist / 1000).toInt() })
        assertEquals(100, p.stops[0].toPct)
    }

    @Test fun aChargerOfUnknownPowerOnlyWhenThereIsNoOther() {
        assertEquals(200_000.0, planner(400).plan(listOf(charger(200), charger(250, kw = null))).stops[0].n.dist, 0.0)
        assertEquals(250_000.0, planner(400).plan(listOf(charger(250, kw = null))).stops[0].n.dist, 0.0)
    }

    @Test fun saysWhenItFallsShort() {
        assertEquals(EvShort.NO_CHARGER, planner(400).plan(listOf(charger(290))).short)
        val second = planner(700).plan(listOf(charger(250)))
        assertEquals(EvShort.NO_CHARGER, second.short); assertEquals(1, second.stops.size)
        assertEquals(EvShort.TOO_MANY, planner(2500).plan((50..2450 step 50).map { charger(it) }).short)
    }

    @Test fun aPreferredNetworkWhenItCostsLittle() {
        val near = planner(400).plan(listOf(charger(260), charger(240, name = "B")), liked, 10)
        assertEquals("B", near.stops.single().n.op); assertTrue(near.stops.single().preferred)
        // a slow charger or a long detour isn't worth it, nor is an extra stop
        assertEquals("A", planner(400).plan(listOf(charger(260), charger(240, name = "B", detour = 20)), liked, 10).stops.single().n.op)
        assertEquals("A", planner(500).plan(listOf(charger(260), charger(100, name = "B")), liked, 60).stops.first().n.op)
    }

    @Test fun onlyChargersAheadCountUnderWay() {
        val p = planner(400, nowKwh = 20.0, fromKm = 200).plan(listOf(charger(190), charger(230), charger(260)))
        assertEquals(260_000.0, p.stops.single().n.dist, 0.0)
        assertEquals(13, p.stops.single().arrPct)
    }

    @Test fun theStopsOnTheTripAreKeptWhileTheyWork() {
        val stops = planner(400).plan(listOf(charger(260))).stops
        // a little less than planned: the same stop, charged for longer
        val now = planner(400, nowKwh = 35.0, fromKm = 100).follow(stops)
        assertNotNull(now)
        assertTrue(now!!.single().arrPct < stops.single().arrPct && now.single().minutes > stops.single().minutes)
        // too little to get there
        assertNull(planner(400, nowKwh = 33.0, fromKm = 100).follow(stops))
        // the last stop no longer gets you to the destination
        assertNull(planner(900).follow(planner(400).plan(listOf(charger(260))).stops))
    }
}
