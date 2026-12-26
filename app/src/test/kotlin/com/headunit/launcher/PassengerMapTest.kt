package com.headunit.launcher

import com.headunit.launcher.ui.flatStyle
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PassengerMapTest {
    private fun layers(j: JSONObject) = j.getJSONArray("layers").let { a -> (0 until a.length()).map { a.getJSONObject(it) } }

    @Test fun nothingStandsUpAndTrafficIsUnderTheNames() {
        for (dark in listOf(true, false)) {
            val j = JSONObject(flatStyle(OsmStyle.json(dark), "abc", dark))
            val l = layers(j)
            assertTrue(l.none { it.getString("type") == "fill-extrusion" }); assertTrue(l.any { it.getString("id") == "building" })
            val at = l.indexOfFirst { it.getString("id") == "traffic" }
            // (closed roads right over it: their dashes, then their signs, the first thing that isn't flat)
            assertEquals(listOf("traffic", MapExtras.CLOSED_DASH, MapExtras.CLOSED_SIGN), l.subList(at, at + 3).map { it.getString("id") })
            assertEquals(l.indexOfFirst { it.getString("type") == "symbol" } - 2, at)
            assertTrue(j.getJSONObject("sources").has(MapExtras.TRAFFIC))
        }
    }

    @Test fun closedRoadsDontLookLikeStandingTraffic() {
        for (heavy in listOf(false, true)) {
            val c = MapExtras.trafficColour(heavy)
            assertEquals("[\"==\",[\"get\",\"road_closure\"],true]", c.getJSONArray(1).toString()); assertEquals("#111111", c.getString(2))
            assertFalse(c.getJSONArray(3).toString().contains("#111111"))
        }
    }

    @Test fun roadNumbersAndNamesApart() {
        fun parts(t: String, ref: String, uk: Boolean) = com.headunit.launcher.ui.roadParts(t, ref, uk)
        assertEquals("A64" to "Tadcaster Road", parts("A64 Tadcaster Road", "A64", true))
        assertEquals("A1(M)" to "", parts("A1(M)", "", true))
        assertEquals("B 44" to "Mannheim-Sandhofen", parts("Mannheim-Sandhofen", "B 44", false))
        assertEquals("E6" to "", parts("E6", "", false)); assertEquals("" to "Hauptstraße", parts("Hauptstraße", "", false))
    }

    @Test fun noKeyNoTraffic() {
        val j = JSONObject(flatStyle(OsmStyle.json(false), null, false))
        assertTrue(layers(j).none { it.getString("id") == "traffic" }); assertFalse(j.getJSONObject("sources").has(MapExtras.TRAFFIC))
    }
}
