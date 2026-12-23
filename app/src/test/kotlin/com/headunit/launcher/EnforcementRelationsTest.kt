package com.headunit.launcher

import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Test

/** Cameras and average speed checks mapped as relations on OpenStreetMap. */
class EnforcementRelationsTest {
    private fun rel(kind: String, vararg members: Triple<String, String, Long>) = JSONObject().put("type", "relation").put("id", 9).put("tags", JSONObject().put("enforcement", kind))
        .put("members", JSONArray().also { a -> for ((t, role, ref) in members) a.put(JSONObject().put("type", t).put("role", role).put("ref", ref)) })

    @Test fun camerasNamedByARelationAreFound() {
        val els = JSONArray().put(rel("maxspeed", Triple("node", "device", 1L), Triple("node", "from", 2L)))
            .put(rel("traffic_signals", Triple("node", "device", 3L))).put(rel("maxspeed", Triple("node", "device", 3L)))
        assertEquals(mapOf(1L to false, 3L to true), Overpass.relationCams(els))
    }

    @Test fun aCheckMappedByItsRoadsHasAStartAndAnEnd() {
        val a = LL(40.0, -3.0); val b = LL(40.01, -3.0); val c = LL(40.02, -3.0)
        val r = rel("average_speed", Triple("way", "section", 1L), Triple("way", "section", 2L), Triple("node", "device", 5L))
        val d = RouteExtras.parseAvgs(listOf(r), mapOf(5L to b), mapOf(1L to (a to b), 2L to (b to c))).single()
        assertEquals(listOf(a), d.starts); assertEquals(listOf(c), d.ends)
        // its own start and end points come first
        val own = rel("average_speed", Triple("node", "from", 6L), Triple("node", "to", 7L), Triple("way", "section", 1L))
        val o = RouteExtras.parseAvgs(listOf(own), mapOf(6L to b, 7L to c), mapOf(1L to (a to b))).single()
        assertEquals(listOf(b), o.starts); assertEquals(listOf(c), o.ends)
    }
}
