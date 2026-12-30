package com.headunit.launcher

import org.json.JSONObject
import org.junit.Assert.assertTrue
import org.junit.Test

/** The app's 3D buildings go just under the map's first name: that has to be above the flat building outlines, or those are painted over them. */
class BuildingOrderTest {
    @Test fun `the 3D buildings lie over the flat outlines, with live traffic and without`() {
        for (dark in listOf(false, true)) for (key in listOf(null, "akey")) for (grey in listOf(false, true)) {
            val a = JSONObject(MapLibreEngine.withScenery(OsmStyle.json(dark, false), dark, key, greyRoads = grey)).getJSONArray("layers")
            val l = (0 until a.length()).map { a.getJSONObject(it) }
            val first = l.indexOfFirst { it.optString("type") == "symbol" && !MapExtras.onRoad(it.optString("id")) }
            val flat = l.indexOfLast { it.optString("source-layer") == "building" }
            assertTrue("$dark $key $grey: ${l[first].optString("id")} at $first, outlines at $flat", flat in 0 until first)
            if (key != null) assertTrue(l.any { it.optString("id") == MapExtras.CLOSED_SIGN })
        }
    }
}
