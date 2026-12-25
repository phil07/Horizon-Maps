package com.headunit.launcher

import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test

class LimitTimesTest {
    private val line = listOf(LL(50.0, 8.0), LL(50.01, 8.0))
    private val ways = listOf(Overpass.Way(7, JSONObject("""{"highway":"primary","maxspeed":"50"}"""), line), Overpass.Way(8, JSONObject("""{"highway":"primary","maxspeed":"50"}"""), line))

    @Test fun hoursAreAddedToTheFilesRoads() {
        val times = LimitTimes.read(JSONArray("""[{"type":"way","id":7,"tags":{"highway":"primary","maxspeed":"60","maxspeed:conditional":"30 @ (22:00-06:00)"}}]"""))
        val l = LimitTimes.dress(ways, times)
        assertEquals("30 @ (22:00-06:00)", l[0].tags.optString("maxspeed:conditional")); assertEquals("50", l[0].tags.optString("maxspeed"))
        assertSame(ways[1], l[1]); assertEquals("", ways[0].tags.optString("maxspeed:conditional"))
        assertSame(ways, LimitTimes.dress(ways, emptyMap()))
    }
}
