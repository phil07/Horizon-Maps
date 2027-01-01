package com.headunit.launcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Malaysia's fuel prices, Britain's toilets and the price at a fuel stop (original #926, #921, #928). */
class StopsAndPlacesTest {
    private val my = """[{"date":"2026-12-31","ron95":0.0,"ron97":0.0,"diesel":0.0,"series_type":"change_weekly"},
        {"date":"2026-12-24","ron95":3.3,"ron97":3.6,"diesel":4.1,"series_type":"level","ron95_budi95":1.99,"diesel_eastmsia":4.1},
        {"date":"2026-12-31","ron95":3.37,"ron97":3.7,"diesel":4.22,"series_type":"level","ron95_budi95":1.99,"diesel_eastmsia":2.15}]"""
    private val kl = LL(3.14, 101.69); private val kuching = LL(1.55, 110.34)

    @Test fun malaysiaHasOnePriceForEveryStation() {
        val p = MyFuel.read(my)!!
        assertEquals("2026-12-31", p.day)
        assertEquals(337.0, MyFuel.sen(p, "E10", kl)!!, 0.01); assertEquals(370.0, MyFuel.sen(p, "E5", kl)!!, 0.01)
        assertEquals(422.0, MyFuel.sen(p, "B7", kl)!!, 0.01); assertEquals(215.0, MyFuel.sen(p, "B7", kuching)!!, 0.01)
        assertNull(MyFuel.sen(p, "LPG", kl))
        assertEquals("RON95 RM 3.37 (BUDI95 RM 1.99)", MyFuel.words(p, "E10", kl)); assertEquals("RON97 RM 3.70", MyFuel.words(p, "E5", kl))
        assertNull(MyFuel.read("{}")); assertNull(MyFuel.read("[]"))
        assertTrue(MyFuel.fresh("2026-12-31", 1798761600000L)); assertFalse(MyFuel.fresh("2026-10-31", 1798761600000L))
    }

    @Test fun theToiletMapsListIsRead() {
        val w = java.io.StringWriter()
        ToiletMap.convert("""{"data":{"loosByGeohash":["234bb3|gcpu5w450|9","f0956a|gcnrhb85v|57","bad","x|u33dc0000|1"]}}""".byteInputStream(), w)
        val rows = w.toString().trim().lines()
        assertEquals(2, rows.size)   // (one without a place, one in Berlin)
        val at = ToiletMap.place("gcpvj0duq")!!
        assertTrue(Geo.dist(at, LL(51.5074, -0.1278)) < 1500.0)
        assertNull(ToiletMap.place("gcp")); assertNull(ToiletMap.place("aaaaaaaaa"))
    }

    @Test fun theSameToiletIsListedOnce() {
        val a = LL(50.9, -1.4)
        val osm = Nearby(Place("Mayflower Park", "", a), 100.0, "")
        val l = ToiletMap.merge(listOf(osm), listOf(ToiletMap.Loo(LL(50.9003, -1.4), 9), ToiletMap.Loo(LL(50.91, -1.4), 32), ToiletMap.Loo(LL(51.5, -1.4), 1))) { p -> if (p.lat < 51.0) Nearby(Place("Toilets", "", p), 1200.0, "") else null }
        assertEquals(listOf("Mayflower Park", "Toilets"), l.map { it.place.name })
        assertTrue(l[0].extra.contains(" · ")); assertTrue(l[1].extra.contains("RADAR"))
    }

    @Test fun onlyPetrolStationsThatAreStops() {
        val shell = Place("Shell", "", LL(48.1, 11.5)); val shop = Place("Carrefour", "", LL(48.2, 11.5)); val cafe = Place("Cafe Star", "", LL(48.3, 11.5))
        assertTrue(FuelStop.isStation(shell)); assertFalse(FuelStop.isStation(shop)); assertFalse(FuelStop.isStation(cafe)); assertTrue(FuelStop.isStation(Place("Petronas Jalan Ampang", "", kl)))
        FuelStop.listed(listOf(shop)); assertTrue(FuelStop.isStation(shop))
        var asks = 0; var answer = ""
        val f = FuelStop({ asks++; answer }) { job -> kotlinx.coroutines.runBlocking { job() } }
        f.tick(shell, 5_000.0, true, 0L); assertEquals(0, asks)
        f.tick(shell, 3_000.0, true, 1_000L); f.tick(shell, 2_900.0, true, 2_000L); assertEquals(1, asks); assertNull(f.shown)
        answer = "Diesel 1.60"
        f.tick(shell, 2_000.0, true, 40_000L); assertEquals(2, asks); assertNull(f.shown)        // (known, but still too far to show)
        f.tick(shell, 900.0, true, 41_000L); assertEquals("Diesel 1.60", f.shown?.price)
        f.tick(shell, 0.0, true, 42_000L); assertEquals(2, asks)
        f.tick(cafe, 100.0, true, 43_000L); assertNull(f.shown)
        f.tick(shell, 100.0, false, 44_000L); assertNull(f.shown)
    }
}
