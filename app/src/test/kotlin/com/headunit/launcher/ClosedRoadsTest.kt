package com.headunit.launcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Closed roads drawn dashed, on the map and on the route (original #728). */
class ClosedRoadsTest {
    @Test fun onlyClosedRoadsAreDashed() {
        val t = MapExtras.trafficLayer(); val l = MapExtras.closedLayers(t)
        for (x in l) {
            assertEquals("[\"==\",[\"get\",\"road_closure\"],true]", x.getJSONArray("filter").toString())
            assertEquals(MapExtras.TRAFFIC, x.getString("source")); assertEquals("Traffic flow", x.getString("source-layer"))
        }
        // (on the same side of the road as the traffic colours they cover)
        assertEquals(t.getJSONObject("paint").get("line-offset").toString(), l[0].getJSONObject("paint").get("line-offset").toString())
        assertTrue(l[0].getJSONObject("paint").has("line-dasharray"))
    }

    @Test fun aRouteKeepsItsClosedStretches() {
        val r = Route(listOf(LL(51.0, 0.0), LL(51.1, 0.0)), doubleArrayOf(0.0, 11000.0), emptyList(), 11000.0, 600.0, 0.0)
        r.closed = listOf(100.0 to 400.0); r.closedInc = listOf(900.0 to 1200.0)
        val n = r.withTime(700.0)
        assertEquals(r.closed, n.closed); assertEquals(r.closedInc, n.closedInc)
    }
}
