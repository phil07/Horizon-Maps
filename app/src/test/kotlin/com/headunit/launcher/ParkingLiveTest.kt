package com.headunit.launcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ParkingLiveTest {
    private val d = LL(49.0094, 8.4044)

    @Test fun levels() {
        assertEquals(1, Garage("a", "A", d, 400, 200).level())
        assertEquals(2, Garage("a", "A", d, 400, 30).level())
        assertEquals(2, Garage("a", "A", d, 50, 15).level())
        assertEquals(3, Garage("a", "A", d, 400, 0).level())
        assertEquals(3, Garage("a", "A", d, 400, 200, open = false).level())
        assertEquals(0, Garage("a", "A", d, 400, null).level())
    }

    @Test fun mergeKeepsLiveOne() {
        val a = listOf(Garage("m1", "Parkhaus Schlossplatz", d, 900, null))
        val b = listOf(Garage("p1", "Schlossplatz", LL(d.lat + 0.0003, d.lon), 912, 587), Garage("p2", "Far", LL(d.lat + 0.01, d.lon), 100, 5))
        val m = ParkingLive.merge(a, b)
        assertEquals(2, m.size)
        assertEquals(587, m[0].free)
        assertEquals("Schlossplatz", m[0].name)
    }

    @Test fun fullOnesLast() {
        val full = Nearby(Place("Full", "", d), 100.0, "", garage = Garage("a", "A", d, 300, 0))
        val unknown = Nearby(Place("Unknown", "", d), 300.0, "")
        val far = Nearby(Place("Far", "", d), 500.0, "", garage = Garage("b", "B", d, 300, 50))
        assertEquals(listOf("Unknown", "Far", "Full"), ParkingLive.fullLast(listOf(full, unknown, far)).map { it.place.name })
    }

    @Test fun enrichAddsCountsAndExtraGarages() {
        val found = listOf(Nearby(Place("Tiefgarage Markt", "", d), 120.0, "Tiefgarage"))
        val gs = listOf(Garage("m1", "Markt", LL(d.lat + 0.0002, d.lon), 300, 120), Garage("m2", "Bahnhof", LL(d.lat + 0.005, d.lon), 500, 10))
        val out = ParkingLive.enrich(found, gs, d)
        assertEquals(listOf(120, 10), out.map { it.garage?.free })
        assertEquals("Tiefgarage Markt", out[0].place.name)
        assertEquals(556.0, out[1].dist, 5.0)
        assertEquals(found, ParkingLive.enrich(found, emptyList(), d))
    }

    @Test fun nobodyOutsideTheAreaIsAskedAbout() = assertEquals(emptyList<Garage>(), ParkingLive.around(LL(51.5, -0.12), 2000))

    @Test fun readsMobidata() {
        val now = ParkingLive.parseIso("2026-12-23T10:00:00Z")
        fun site(id: Int, more: String) = "{\"id\":$id,\"name\":\"Parkhaus Mitte\",\"type\":\"CAR_PARK\",\"lat\":48.7,\"lon\":9.1,\"capacity\":300$more}"
        val live = ",\"has_realtime_data\":true,\"realtime_free_capacity\":"
        val l = ParkingLive.parseMobidata("{\"items\":[" + listOf(
            site(1, live + "12,\"realtime_data_updated_at\":\"2026-12-23T09:58:00Z\""),
            site(2, live + "12,\"realtime_data_updated_at\":\"2026-12-20T09:58:00Z\""),
            site(3, live + "0,\"realtime_data_updated_at\":\"2026-12-23T09:58:00Z\",\"realtime_opening_status\":\"CLOSED\""),
            site(4, ",\"restrictions\":[{\"type\":\"WOMEN\",\"capacity\":10},{\"type\":\"TRUCK\"}]"),
            // a rest area's lorry bays
            site(5, ",\"restrictions\":[{\"type\":\"TRUCK\"}]")).joinToString(",") + "]}", now)
        assertEquals(listOf(12, null, 0, null), l.map { it.free })
        assertEquals(listOf(true, true, false, true), l.map { it.open })
        assertEquals("Mitte", l[0].name)
    }

    @Test fun readsParkendd() {
        val now = ParkingLive.parseIso("2026-12-23T10:00:00Z")
        val l = ParkingLive.parseParkendd("Dresden", """{"last_updated":"2026-12-23T09:59:00","lots":[
            {"id":"a","name":"Altmarkt","free":451,"total":400,"state":"open","coords":{"lat":51.05,"lng":13.73}},
            {"id":"b","name":"Zu","free":0,"total":100,"state":"closed","coords":{"lat":51.05,"lng":13.73}},
            {"id":"c","name":"Still","free":0,"total":100,"state":"nodata","coords":{"lat":51.05,"lng":13.73}},
            {"id":"d","name":"Ohne Ort","free":5,"total":100,"state":"open","coords":null}]}""", now)
        assertEquals(listOf(1, 3, 0), l.map { it.level() })
    }

    @Test fun isoTimes() {
        assertEquals(0L, ParkingLive.parseIso(""))
        assertEquals(ParkingLive.parseIso("2026-11-02T15:25:00Z"), ParkingLive.parseIso("2026-11-02T15:25:00"))
        assertTrue(ParkingLive.parseIso("2026-11-02T15:25:00Z") > 0L)
    }
}
