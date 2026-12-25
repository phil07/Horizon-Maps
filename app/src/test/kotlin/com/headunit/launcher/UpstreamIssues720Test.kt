package com.headunit.launcher

import org.junit.Assert.*
import org.junit.Test

/** The original's issues #715 to #720: heights from tiles, one-way arrows, the hazard strip, several limits ahead and exit numbers. */
class UpstreamIssues720Test {
    private fun argb(h: Double): Int { val v = ((h + 32768.0) * 256.0).toInt(); return (255 shl 24) or ((v shr 16 and 255) shl 16) or ((v shr 8 and 255) shl 8) or (v and 255) }

    @Test fun heightsFromTiles() {
        assertEquals(1234.5f, ElevationTiles.metres(argb(1234.5)), 1e-2f); assertEquals(-50.25f, ElevationTiles.metres(argb(-50.25)), 1e-2f)
        assertEquals(1.0, ElevationTiles.tileX(0.0, 1), 1e-9); assertEquals(1.0, ElevationTiles.tileY(0.0, 1), 1e-9)
        val t = FloatArray(256 * 256) { (it % 256).toFloat() }
        val h = ElevationTiles.sample(listOf(LL(0.0, 0.0), LL(0.0, 90.0)), 0) { _, _ -> t }!!
        assertEquals(127.5, h[0], 1e-6); assertEquals(191.5, h[1], 1e-6)
        assertNull(ElevationTiles.sample(listOf(LL(0.0, 0.0), LL(1.0, 1.0)), 3) { _, _ -> null })
        // nothing kept and no connection: no heights, and nothing asked for
        assertNull(Elevation.along(20_000.0, online = false) { LL(48.0 + it / 111320.0, 11.0) })
        assertEquals(1500, Elevation.sampleOffsets(600_000.0, 1500, 200.0).size)
        assertEquals(400.0, Elevation.sampleOffsets(600_000.0, 1500, 200.0)[1], 1.0)
    }

    @Test fun theStripFollowsTheSpeedWithoutJumping() {
        assertEquals(1, HazardReach.step(50.0, 0)); assertEquals(2, HazardReach.step(80.0, 0)); assertEquals(3, HazardReach.step(120.0, 0))
        assertEquals(1, HazardReach.step(60.0, 1)); assertEquals(2, HazardReach.step(60.0, 2)); assertEquals(1, HazardReach.step(50.0, 2))
        assertEquals(3, HazardReach.step(95.0, 3)); assertEquals(2, HazardReach.step(95.0, 2)); assertEquals(1, HazardReach.step(0.0, 3)); assertEquals(3, HazardReach.step(130.0, 1))
        assertEquals(1000.0, HazardReach.metres(1, false), 0.0); assertEquals("0.5 mi", HazardReach.label(1, true)); assertEquals("3 km", HazardReach.label(3, false))
        // crossings every 20 m: one for each icon's width, the nearest always there, and a camera among them never lost
        val items = (0..49).map { "crossing" to it * 20.0 } + ("camera" to 505.0)
        val thin = HazardReach.thin(items.sortedBy { it.second }, 1000.0, { it.first }) { it.second }
        assertEquals("crossing" to 0.0, thin.first()); assertTrue("camera" to 505.0 in thin); assertTrue(thin.size in 14..17)
    }

    @Test fun severalLimitsInARow() {
        val secs = listOf(LimitSec(0.0, 100.0, 27.78), LimitSec(100.0, 200.0, 19.44), LimitSec(200.0, 300.0, 13.89), LimitSec(300.0, 400.0, 13.89), LimitSec(400.0, 900.0, 8.33), LimitSec(900.0, 950.0, 27.78))
        val next = { d: Double, reach: Double, cur: Double -> RouteLimitsAhead.nextChange(secs, d, reach, cur) }
        val first = RouteLimitsAhead.nextChange(secs, 0.0, 250.0, 27.78)!!
        assertEquals(listOf(13.89 to 200.0, 8.33 to 400.0), RouteLimitsAhead.after(first, 500.0, 2, next))
        assertEquals(listOf(13.89 to 200.0), RouteLimitsAhead.after(first, 350.0, 2, next))
        assertTrue(RouteLimitsAhead.after(8.33 to 400.0, 500.0, 2, next).isEmpty())
    }

    @Test fun exitNumbers() {
        val p = LL(50.0, 8.0); fun at(m: Double, n: String) = LL(50.0 + m / 111320.0, 8.0) to n
        assertEquals("44", MotorwayExits.pick(p, listOf(at(60.0, "44"), at(80.0, "44"), at(900.0, "45"))))
        assertEquals("44", MotorwayExits.pick(p, listOf(at(60.0, "44"), at(200.0, "45"))))
        assertEquals("", MotorwayExits.pick(p, listOf(at(60.0, "44a"), at(90.0, "44b")))); assertEquals("", MotorwayExits.pick(p, listOf(at(300.0, "44")))); assertEquals("", MotorwayExits.pick(p, emptyList()))
        assertTrue(MotorwayExits.wants(Step(0.0, "MOTORWAY_EXIT_RIGHT", "", ""))); assertFalse(MotorwayExits.wants(Step(0.0, "MOTORWAY_EXIT_RIGHT", "", "", exitNo = "5"))); assertFalse(MotorwayExits.wants(Step(0.0, "TURN_RIGHT", "", "")))
    }

    @Test fun oneWayArrowsLieOnTheRoadsUnderTheBuildings() {
        for (dark in listOf(true, false)) {
            val ls = org.json.JSONObject(MapLibreEngine.withScenery(OsmStyle.json(dark), dark, "key")).getJSONArray("layers")
            val ids = (0 until ls.length()).map { ls.getJSONObject(it).getString("id") }
            val i = ids.indexOf(MapExtras.ONEWAY_LAYER)
            assertTrue(i > ids.indexOf("road-primary-bridge") && i > ids.indexOf("lanes-0-road") && i > ids.indexOf("traffic") && i < ids.indexOf("building") && i < ids.indexOf("road-label"))
        }
        val sat = SatelliteSources.look(SatProvider.EOX, SatelliteSources.EOX_TILES, true, "strong") { null }
        assertFalse(MapExtras.ONEWAY_LAYER in MapLibreEngine.withScenery(OsmStyle.json(true), true, sat = sat))
    }
}
