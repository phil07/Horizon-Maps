package com.headunit.launcher

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** The MapLibre map's style with satellite photos and in the neon look's colours. */
class SatStyleTest {
    private fun layers(style: JSONObject) = style.getJSONArray("layers").let { a -> (0 until a.length()).map { a.getJSONObject(it) } }

    @Test fun photosLieOverTheGroundAndUnderTheRoads() {
        val sat = SatelliteSources.look(SatProvider.EOX, SatelliteSources.EOX_TILES, true, "strong") { null }
        val style = JSONObject(MapLibreEngine.withScenery(OsmStyle.json(true), true, sat = sat))
        val l = layers(style); val ids = l.map { it.optString("id") }
        val photos = ids.indexOf("satellite")
        assertEquals("background", ids[photos - 1])
        assertEquals("satellite-bw", ids[photos + 1])
        assertTrue(ids.indexOfFirst { it.startsWith("road-") } > ids.indexOf("satellite-th"))
        assertFalse("water" in ids || "building-3d" in ids)
        assertEquals(12, l[photos + 1].getInt("minzoom"))
        assertEquals(4, style.getJSONObject("sources").getJSONObject("satellite-by").getJSONArray("bounds").length())
        assertEquals(sat.lines, l.first { it.optString("id") == "road-minor" }.getJSONObject("paint").getDouble("line-opacity"), 0.0)
    }

    @Test fun neonColoursReachTheMap() {
        val c = NEON_CITY
        val theme = MapLibreEngine.themeFor(c.base, true, false, CustomLook.parse(c.night).colours, "#8A5AD0", 40)!!
        val style = MapLibreEngine.withScenery(MapLibreEngine.themed(OsmStyle.json(true), theme), true, theme = theme)
        for (hex in CustomLook.parse(c.night).colours.values) assertTrue(hex, style.contains(hex, ignoreCase = true))
        assertEquals("#FCEE0A", CustomLook.parse(c.night).route)
    }
}
