package com.headunit.launcher

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

/** The answers here follow TomTom's own description of the service (Calculate Route and Guidance Instructions, version 3). */
class OrbisRoutesTest {
    private val a = LL(42.9900, 144.3800); private val b = LL(43.0000, 144.3900)

    @Test fun whatIsAsked() {
        val j = JSONObject(OrbisRoutes.body(a, b, listOf(LL(42.995, 144.385)), 2, "", 370.0, listOf("tollRoads", "carpools"), listOf(LL(43.1, 144.5) to LL(43.0, 144.4)), "eco"))
        val p = j.getJSONObject("routePlanningLocations")
        assertEquals("[144.38,42.99]", p.getJSONObject("origin").getJSONArray("coordinates").toString())
        assertEquals("[[144.385,42.995]]", p.getJSONObject("waypoints").getJSONArray("coordinates").toString())
        assertEquals("instructions", j.getString("guidance")); assertEquals("ipa", j.getString("instructionPhonetics"))
        assertEquals("efficient", j.getString("routeType")); assertEquals("[\"tollRoads\"]", j.getJSONArray("avoids").toString())
        assertEquals(10, j.getInt("vehicleHeadingInDegrees")); assertEquals(2, j.getInt("maxPathAlternativeRoutes")); assertFalse(j.has("departureDateTime"))
        assertEquals("[144.4,43,144.5,43.1]", j.getJSONObject("avoidAreas").getJSONArray("rectangles").getJSONObject(0).getJSONArray("bbox").toString().replace(".0", ""))
        val plain = JSONObject(OrbisRoutes.body(a, b, emptyList(), 0, "", -1.0, emptyList(), emptyList(), "fastest"))
        assertEquals(setOf("routePlanningLocations", "guidance", "instructionPhonetics", "traffic", "routeType"), plain.keys().asSequence().toSet())
    }

    private fun answer(instructions: String) = JSONObject("""{"summary":{"lengthInMeters":1390,"travelDurationInSeconds":180,"trafficDelayDurationInSeconds":60},
        "legs":[{"path":{"type":"LineString","coordinates":[[144.38,42.99],[144.38,42.995],[144.385,42.995]]}},{"path":{"type":"LineString","coordinates":[[144.385,42.995],[144.39,43.0]]}}],
        "instructions":[$instructions],
        "sections":{"traffic":[{"startPathIndex":0,"endPathIndex":1,"iconCategory":"jam","effectiveSpeedInKilometersPerHour":12,"delayDurationInSeconds":60,"delayMagnitude":"major"}],
          "speedLimit":[{"startPathIndex":1,"endPathIndex":4,"speedRestrictions":[{"type":"maximum","inKilometersPerHour":40}]}],
          "toll":[{"startPathIndex":1,"endPathIndex":2}],"tunnel":[{"startPathIndex":0,"endPathIndex":1}]}}""")
    private val turns = """{"routeOffsetInMeters":0,"maneuver":"depart"},
        {"routeOffsetInMeters":556,"maneuver":"turnRight","changeOfAngleInDegrees":90,"drivingSide":"left","nextRoadInformation":{"properties":["urban"],"roadNumbers":[{"identifier":{"text":"38"},"source":"road","roadAttribute":"nationalRoad"}],"roadNames":[{"identifier":{"text":"Kitaodori"},"source":"road"}]}},
        {"routeOffsetInMeters":700,"maneuver":"passTollgate","tollgateName":{"text":"Kushiro"}},
        {"routeOffsetInMeters":800,"maneuver":"roundaboutSlightRight","changeOfAngleInDegrees":40,"roundaboutExitNumber":2,"nextRoadInformation":{"streetName":{"text":"Suehiro"},"roadShields":[]}},
        {"routeOffsetInMeters":830,"maneuver":"exitRoundabout"},
        {"routeOffsetInMeters":900,"maneuver":"exitMotorwayLeft","signpost":{"exitNumber":{"text":"3"},"exitName":{"text":"Akan"},"towardName":{"text":"Kitami"}},"nextRoadInformation":{"roadShields":[{"roadNumber":{"text":"E38"},"countryCodeIso2":"JP"}]}},
        {"routeOffsetInMeters":1390,"maneuver":"arriveLeft"}"""

    @Test fun readLikeTheOlderOne() {
        val r = TomTomRest.parse(OrbisRoutes.older(answer(turns)))
        OrbisRoutes.check(r, a, b)
        assertEquals(5, r.pts.size); assertEquals(a, r.pts.first()); assertEquals(b, r.pts.last())
        assertEquals(180.0, r.time, 0.0); assertEquals(60.0, r.delay, 0.0); assertEquals("measured on its own line", r.cum.last(), r.len, 0.0)
        assertEquals(listOf("DEPART", "TURN_RIGHT", "ROUNDABOUT_RIGHT", "MOTORWAY_EXIT_LEFT", "ARRIVE_LEFT"), r.steps.map { it.maneuver })
        val turn = r.steps[1]; assertEquals("Kitaodori", turn.street); assertEquals(556.0 * r.len / 1390.0, turn.off, 0.5)
        assertEquals(2, r.steps[2].roundExit); assertEquals("Suehiro", r.steps[2].street)
        assertEquals("3", r.steps[3].exitNo); assertEquals("Akan, Kitami", r.steps[3].sign)
        assertEquals("the jam", 2, r.sev[0]); assertEquals(0, r.sev[1]); assertEquals(1, r.delays.size)
        assertEquals(40.0 / 3.6, r.limits.single().ms, 0.01); assertTrue(r.toll); assertEquals(1, r.tunnels.size)
    }

    @Test fun noRouteToDriveBy() {
        val none = TomTomRest.parse(OrbisRoutes.older(answer("")))
        assertThrows(java.io.IOException::class.java) { OrbisRoutes.check(none, a, b) }
        val good = TomTomRest.parse(OrbisRoutes.older(answer(turns)))
        assertThrows("ends kilometres away", java.io.IOException::class.java) { OrbisRoutes.check(good, a, LL(43.04, 144.19)) }
    }

    @Test fun leftAloneAfterFailing() {
        val now = 1_000_000L; val at = listOf(a, b)
        OrbisRoutes.worked(); assertTrue(OrbisRoutes.serves("k", at, now)); assertFalse("not in Japan", OrbisRoutes.serves("k", listOf(a, LL(48.4, 10.0)), now))
        OrbisRoutes.failed("k", java.io.IOException("no route"), now)
        assertFalse(OrbisRoutes.serves("k", at, now + 60_000)); assertTrue(OrbisRoutes.serves("k", at, now + 6 * 60_000)); assertTrue("another key", OrbisRoutes.serves("k2", at, now))
        OrbisRoutes.failed("k", java.io.IOException("TomTom didn't accept the API key."), now)
        assertFalse(OrbisRoutes.serves("k", at, now + 3600_000)); OrbisRoutes.worked()
    }
}
