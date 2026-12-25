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

    /** A car that charges at 200 kW up to 50 % and slower and slower after, and a battery of 60 kWh. */
    private fun real(km: Int, now: Double = 60.0) = EvPlanner(DoubleArray(km + 1) { it * 0.2 }, km * 1000.0, 0.0, now, 60.0, 6.0, 6.0) { from, to, kw, _ ->
        var min = 0.0; var p = from
        while (p < to) { val q = minOf(p + 1.0, to); min += (q - p) * 0.6 / minOf(if (p < 50) 200.0 else 200.0 - (p - 50) * 3.6, (kw ?: 50).toDouble()) * 60.0; p = q }
        Math.round(min).toInt()
    }
    private val many = (40..960 step 20).map { charger(it, kw = 300).copy(points = 8) }

    @Test fun severalShortStopsBeatOneLongOne() {
        val few = real(520).plan(many); val fast = real(520).quickest(many)
        assertNull(fast.short)
        assertTrue("${fast.extraSecs / 60} against ${few.extraSecs / 60}", fast.extraSecs <= few.extraSecs)
        val far = real(900); assertTrue(far.quickest(many).extraSecs < far.plan(many).extraSecs - 300)
        // never charged to the brim when it needn't be
        assertTrue(far.quickest(many).stops.all { it.toPct <= 90 && it.arrPct >= 9 })
        // and those stops hold when they are looked at again
        val again = far.follow(far.quickest(many).stops)!!
        assertEquals(far.quickest(many).stops.map { it.toPct }, again.map { it.toPct })
        assertTrue(real(250).quickest(many).stops.isEmpty())
    }

    @Test fun fewestStopsIfWanted() {
        val p = real(900).quickest(many, fewest = true)
        assertEquals(real(900).plan(many).stops.size, p.stops.size); assertTrue(p.stops.size <= real(900).quickest(many).stops.size)
    }

    @Test fun theChargerYouChoseIsKept() {
        val mine = charger(130, kw = 100, name = "M")
        val p = real(520).quickest(many + mine, must = { it === mine })
        assertTrue(p.stops.any { it.n === mine }); assertNull(p.short)
        // out of reach: planned without it, rather than not at all
        assertNull(real(520).quickest(many + charger(330, name = "M"), must = { it.n() == "M" && it.dist > 1e9 }).short)
    }
    private fun Nearby.n() = place.name

    @Test fun preferredAndCheaperOnesMayCostALittleTime() {
        val b = (50..850 step 40).map { charger(it, kw = 250, name = "B").copy(points = 8) }
        val p = real(700).quickest(many + b, liked, 15)
        assertTrue(p.stops.all { it.preferred })
        assertFalse(real(700).quickest(many + b.map { it.copy(kw = 50) }, liked, 5).stops.all { it.preferred })
        val cheap = real(700).quickest(many + b, { false }, 15, price = { if (it.op == "B") 0.39 else 0.79 })
        assertTrue(cheap.stops.all { it.n.op == "B" })
        // a price that isn't known: the quickest
        assertEquals(real(700).quickest(many + b).stops.map { it.n.dist }, real(700).quickest(many + b, price = { null }).stops.map { it.n.dist })
    }

    @Test fun aBigSiteRatherThanASinglePillar() {
        val l = listOf(charger(200, kw = 300).copy(points = 1), charger(199, kw = 300, name = "Big").copy(points = 12))
        assertEquals("Big", real(400).quickest(l).stops.single().n.place.name)
    }

    @Test fun itFallsShortAsBefore() {
        assertEquals(EvShort.NO_CHARGER, real(400).quickest(listOf(charger(290))).short)
        assertEquals(200_000.0, real(400).quickest(listOf(charger(200, kw = null))).stops.single().n.dist, 0.0)
    }

    @Test fun aLongTripIsPlannedQuickly() {
        val l = (0 until 1500).map { charger(20 + it, kw = 150 + it % 5 * 50).copy(points = 1 + it % 9) }
        val t0 = System.nanoTime(); val p = real(1500).quickest(l, { it.dist % 7000 == 0.0 }, 10, price = { 0.5 + it.dist % 3 / 10 })
        val ms = (System.nanoTime() - t0) / 1e6
        assertNull(p.short); assertTrue("$ms ms", ms < 3000)
        println("EVPLAN $ms ms ${p.stops.map { "${(it.n.dist / 1000).toInt()}km ${it.arrPct}-${it.toPct}" }}")
    }
}
