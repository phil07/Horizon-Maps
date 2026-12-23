package com.headunit.launcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** With live traffic on, the day map has no yellow roads that look like slow ones; nothing else about the map changes. */
class TrafficRoadsTest {
    private val yellow = listOf("#F4D58F", "#D9B666")
    private val grey = listOf("#A3ABB4", "#8E979F")
    private fun style(dark: Boolean, on: Boolean, theme: MapLibreEngine.MapTheme? = null, sat: SatLook? = null) =
        MapLibreEngine.withScenery(OsmStyle.json(dark, false), dark, "akey", sat = sat, theme = theme, greyRoads = on)

    @Test fun greyByDayWithTraffic() {
        val s = style(false, true)
        for (y in yellow) assertFalse(y, y in s)
        for (g in grey) assertTrue(g, g in s)
    }
    @Test fun yellowWithTrafficOff() { val s = style(false, false); for (y in yellow) assertTrue(y, y in s) }
    @Test fun nightIsTheSame() { assertEquals(style(true, false), style(true, true)) }
    @Test fun satelliteIsTheSame() {
        val sat = SatelliteSources.look(SatProvider.EOX, SatelliteSources.EOX_TILES, false, "strong") { null }
        assertEquals(style(false, false, sat = sat), style(false, true, sat = sat))
    }
    @Test fun ownMainRoadColourIsKept() {
        // (every main road colour becomes the one the driver chose)
        val own = MapLibreEngine.MapTheme("own") { if (it.uppercase() in setOf("#F4D58F", "#A9B5C8")) "#123456" else it }
        assertFalse(grey[0] in style(false, true, own))
    }
}
