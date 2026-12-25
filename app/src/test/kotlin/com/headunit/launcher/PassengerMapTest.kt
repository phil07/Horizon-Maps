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
            assertEquals(l.indexOfFirst { it.getString("type") == "symbol" } - 1, at)
            assertTrue(j.getJSONObject("sources").has(MapExtras.TRAFFIC))
        }
    }

    @Test fun noKeyNoTraffic() {
        val j = JSONObject(flatStyle(OsmStyle.json(false), null, false))
        assertTrue(layers(j).none { it.getString("id") == "traffic" }); assertFalse(j.getJSONObject("sources").has(MapExtras.TRAFFIC))
    }
}
