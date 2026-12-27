package com.headunit.launcher

import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

class ExtraPlacesTest {
    private val at = LL(43.0455, 144.1965)

    @Test fun kushirosCarHire() {
        val rows = listOf(ExtraPlaces.Row("Car rental", "トヨタレンタカー", 43.04573, 144.19826), ExtraPlaces.Row("Car rental", "日産レンタカー", 43.04546, 144.19831),
            ExtraPlaces.Row("Car rental", "日産レンタカー", 43.04546, 144.19831), ExtraPlaces.Row("Restaurant", "レストラン", 43.0453, 144.1963), ExtraPlaces.Row("Car wash", "", 43.045, 144.196))
        fun names(ja: Boolean) = JSONObject(ExtraPlaces.geoJson(rows, at, ja)).getJSONArray("features").let { f -> (0 until f.length()).map { f.getJSONObject(it).getJSONObject("properties").getString("name") } }
        assertEquals(setOf("Toyota Rent a Car", "Nissan Rent a Car"), names(false).toSet()); assertEquals(2, names(false).size)
        assertTrue("トヨタレンタカー" in names(true))
    }

    @Test fun everyKindHasItsPicture() {
        val icons = MapExtras.poiIconNames(true).map { it.substringAfterLast('|') }.toSet()
        for ((c, k) in ExtraPlaces.KINDS) { assertTrue(c, k.cls in icons); assertTrue(c, ExtraPlaces.STEPS.any { it.second == k.from }) }
    }

    @Test fun theMapHasTheirLayers() {
        val j = JSONObject(MapLibreEngine.withScenery(OsmStyle.json(true), true)); val l = j.getJSONArray("layers")
        val ids = (0 until l.length()).map { l.getJSONObject(it).getString("id") }
        assertTrue(j.getJSONObject("sources").has(ExtraPlaces.SOURCE))
        for ((id, _) in ExtraPlaces.STEPS) {
            val x = l.getJSONObject(ids.indexOf(id))
            assertEquals(ExtraPlaces.SOURCE, x.getString("source")); assertFalse(x.has("source-layer")); assertEquals(id != "poi-x15", ids.indexOf(id) < ids.indexOf("poi-r1"))
        }
    }
}
