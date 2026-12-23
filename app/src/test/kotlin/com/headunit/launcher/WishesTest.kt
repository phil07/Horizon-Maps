package com.headunit.launcher

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.headunit.launcher.ui.underWhite
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** The wishes from the original's issues: studded tyres, tunnel codes, own cameras, waypoints, the voice's language and blended traffic. */
class WishesTest {
    private fun route(vararg p: LL): Route {
        val cum = DoubleArray(p.size); for (i in 1 until p.size) cum[i] = cum[i - 1] + Geo.dist(p[i - 1], p[i])
        return Route(p.toList(), cum, emptyList(), cum.last(), 60.0, 0.0)
    }

    @Test fun drivingAlongAClosedStreetIsFoundAndCrossingItIsNot() {
        // Fleminggatan in Stockholm: along it from beyond one end to beyond the other
        val along = route(LL(59.3354, 18.0240), LL(59.33500, 18.02845), LL(59.33375, 18.03826), LL(59.33212, 18.04939), LL(59.3310, 18.0560))
        val h = StuddedBans.along(along, 20261223)
        assertEquals(1, h.size)
        assertTrue(h[0].end - h[0].start > 1000.0)
        val (sw, ne) = StuddedBans.box(h[0])
        assertTrue(h[0].middle.lat in sw.lat..ne.lat && h[0].middle.lon in sw.lon..ne.lon && Geo.dist(sw, ne) < 30.0)
        // straight across it, by Scheelegatan
        assertTrue(StuddedBans.along(route(LL(59.3300, 18.0440), LL(59.33279, 18.04526), LL(59.3360, 18.0467)), 20261223).isEmpty())
    }

    @Test fun aClosedStreetWhereTheTripEndsIsLeft() {
        assertTrue(StuddedBans.along(route(LL(59.3354, 18.0240), LL(59.33500, 18.02845), LL(59.33375, 18.03826)), 20261223).isEmpty())
    }

    @Test fun theStreetsAddedIn2027WaitForTheirDay() {
        // in by Hamngatan, up Sveavägen, out by Odengatan
        val r = route(LL(59.3330, 18.0700), LL(59.33267, 18.06566), LL(59.33447, 18.06456), LL(59.33557, 18.06367), LL(59.33793, 18.06136), LL(59.34048, 18.05896), LL(59.34408, 18.05554), LL(59.3420, 18.0480))
        assertTrue(StuddedBans.along(r, 20270930).isEmpty())
        assertEquals(1, StuddedBans.along(r, 20271001).size)
    }

    @Test fun theTunnelCodeGoesToTomTomForALorryOnly() {
        try {
            Vehicle.lorry = true; Vehicle.adrTunnel = "C"
            assertTrue(Vehicle.tomtom().contains("&vehicleAdrTunnelRestrictionCode=C"))
            val q = org.json.JSONObject(); Vehicle.valhalla(q)
            assertTrue(q.getJSONObject("costing_options").getJSONObject("truck").getBoolean("hazmat"))
            Vehicle.adrTunnel = ""
            assertFalse(Vehicle.tomtom().contains("Adr"))
            Vehicle.lorry = false; Vehicle.adrTunnel = "C"
            assertFalse(Vehicle.tomtom().contains("Adr"))
        } finally { Vehicle.lorry = false; Vehicle.adrTunnel = "" }
    }

    @Test fun ownCamerasAreKeptAsWritten() {
        val l = OwnCameras.parse(OwnCameras.write(listOf(OwnCameras.Cam(LL(50.1, 8.2), 91.4, 5L), OwnCameras.Cam(LL(-1.5, 3.0), null, 6L))))
        assertEquals(listOf(91.0, null), l.map { it.dir }); assertEquals(listOf(5L, 6L), l.map { it.t }); assertEquals(LL(50.1, 8.2), l[0].pos)
        assertTrue(OwnCameras.parse("").isEmpty()); assertTrue(OwnCameras.parse("x,y,,1;3").isEmpty())
    }

    @Test fun waypointsBecomeStopsInTheOrderOfTheTrack() {
        val track = (0..20).map { LL(50.0 + it * 0.01, 8.0) }
        fun p(n: String, la: Double, lo: Double = 8.001) = Place(n, "", LL(la, lo))
        val s = GpxStore.along(track, listOf(p("late", 50.15), p("early", 50.05), p("far off", 50.1, 8.1), p("start", 50.0), p("end", 50.2)))
        assertEquals(listOf("early", "late"), s.map { it.first.name })
        val a = LL(1.0, 1.0); val b = LL(2.0, 2.0); val c = LL(3.0, 3.0); val x = LL(9.0, 9.0); val y = LL(8.0, 8.0)
        assertEquals(listOf(a, x, b, y, c), GpxStore.merged(listOf(x to 150.0, y to 250.0), listOf(a to 100.0, b to 200.0, c to 300.0)))
        assertEquals(listOf(y, a, x, b), GpxStore.merged(listOf(y to null, x to 150.0), listOf(a to 100.0, b to 200.0)))
        assertEquals(listOf(x, a), GpxStore.merged(listOf(x to null), listOf(a to 1.0)))
    }

    @Test fun theVoiceHasItsOwnLanguage() {
        val was = L.lang
        try {
            L.set("de"); L.setVoice("nl")
            assertEquals("links abbiegen", L.t("turn left"))
            assertEquals("sla linksaf", L.spoken { L.t("turn left") })
            assertEquals("nl", L.spoken { L.locale.language }); assertFalse(L.spoken { Lang.de })
            assertEquals("de", L.lang)
            // English has no table, and the app's own language needs no voice of its own
            L.setVoice("en"); assertEquals("turn left", L.spoken { L.t("turn left") })
            assertTrue(L.setVoice("de")); assertEquals("links abbiegen", L.spoken { L.t("turn left") })
            assertFalse(L.setVoice(""))
        } finally { L.setVoice(""); L.set(was) }
    }

    @Test fun trafficColoursRunIntoEachOtherWhereTheRoadGoesOn() {
        val a = listOf(LL(50.0, 8.0), LL(50.002, 8.0)); val b = listOf(LL(50.002, 8.0), LL(50.004, 8.0)); val side = listOf(LL(50.002, 8.0), LL(50.002, 8.004))
        val j = TrafficBlend.joints(listOf(TrafficBlend.Piece(a, 2, 1), TrafficBlend.Piece(b, 1, 1), TrafficBlend.Piece(side, 0, 1)))
        assertEquals(1, j.size)
        // from red (1) to amber (2): the line is turned round, so it's drawn on its other side
        assertEquals(listOf(1, 2, -1), listOf(j[0].from, j[0].to, j[0].side))
        assertTrue(j[0].pts.first().lat > j[0].pts.last().lat)
        assertEquals(140.0, Geo.dist(j[0].pts.first(), j[0].pts.last()), 2.0)
        assertTrue(TrafficBlend.joints(listOf(TrafficBlend.Piece(a, 2, 1), TrafficBlend.Piece(b, 2, 1))).isEmpty())
        assertEquals(6, TrafficBlend.layers(MapExtras.trafficLayer()).size)
        assertEquals(1, org.json.JSONObject(TrafficBlend.geoJson(j)).getJSONArray("features").length())
    }

    @Test fun whiteWritingStaysReadableOnThePhonesColours() {
        assertTrue(underWhite(Color(0xFFD0BCFF)).luminance() <= 0.28f)
        assertEquals(Color(0xFF6750A4), underWhite(Color(0xFF6750A4)))
    }
}
