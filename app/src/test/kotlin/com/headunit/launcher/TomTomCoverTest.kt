package com.headunit.launcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TomTomCoverTest {
    @Test fun whereTomTomHasNoRoads() {
        val none = mapOf("Kushiro" to LL(42.99, 144.38), "Tokyo" to LL(35.68, 139.77), "Wakkanai" to LL(45.41, 141.67), "Nemuro" to LL(43.33, 145.58), "Fukuoka" to LL(33.59, 130.40),
            "Tsushima" to LL(34.20, 129.29), "Naha" to LL(26.21, 127.68), "Ishigaki" to LL(24.34, 124.16), "Seoul" to LL(37.57, 126.98), "Busan" to LL(35.18, 129.08), "Jeju" to LL(33.50, 126.53), "Sokcho" to LL(38.20, 128.59),
            "Chichijima" to LL(27.09, 142.19), "Pyongyang" to LL(39.03, 125.75), "Beijing" to LL(39.91, 116.40), "Shenzhen" to LL(22.54, 114.06), "Zhuhai" to LL(22.27, 113.57), "Urumqi" to LL(43.82, 87.61), "Lhasa" to LL(29.65, 91.10),
            "Haikou" to LL(20.04, 110.33), "Shanghai" to LL(31.23, 121.47), "Ramallah" to LL(31.90, 35.20), "Gaza" to LL(31.50, 34.46), "Laayoune" to LL(27.15, -13.20), "Dakhla" to LL(23.70, -15.93), "Longyearbyen" to LL(78.22, 15.63))
        for ((n, p) in none) assertFalse(n, TomTomCover.has(p))
        val some = mapOf("Vladivostok" to LL(43.12, 131.89), "Yuzhno-Sakhalinsk" to LL(46.96, 142.73), "Kunashir" to LL(44.03, 145.86), "Taipei" to LL(25.03, 121.57),
            "Ulm" to LL(48.40, 9.99), "Manila" to LL(14.60, 120.98), "Hong Kong" to LL(22.32, 114.17), "Guam" to LL(13.44, 144.79),
            "Macau" to LL(22.195, 113.545), "Kinmen" to LL(24.43, 118.32), "Khabarovsk" to LL(48.48, 135.08), "Blagoveshchensk" to LL(50.27, 127.53), "Hanoi" to LL(21.03, 105.85), "Kathmandu" to LL(27.70, 85.32),
            "Almaty" to LL(43.24, 76.89), "Ulaanbaatar" to LL(47.92, 106.90), "Jerusalem" to LL(31.78, 35.20), "Tel Aviv" to LL(32.08, 34.78), "Tarfaya" to LL(27.94, -12.92), "Tindouf" to LL(27.67, -8.15), "Nouadhibou" to LL(20.94, -17.03), "Tromso" to LL(69.65, 18.96), "Delhi" to LL(28.61, 77.21))
        for ((n, p) in some) assertTrue(n, TomTomCover.has(p))
        assertFalse(TomTomCover.all(listOf(LL(25.03, 121.57), LL(26.21, 127.68)))); assertTrue(TomTomCover.all(emptyList()))
    }

    @Test fun whereTheNewerServiceHas() {
        for ((n, p) in mapOf("Kushiro" to LL(42.99, 144.38), "Tokyo" to LL(35.68, 139.77), "Fukuoka" to LL(33.59, 130.40), "Tsushima" to LL(34.20, 129.29), "Goto" to LL(32.70, 128.84), "Naha" to LL(26.21, 127.68), "Nemuro" to LL(43.33, 145.58)))
            assertTrue(n, TomTomCover.japan(p))
        for ((n, p) in mapOf("Busan" to LL(35.18, 129.08), "Pohang" to LL(36.02, 129.36), "Ulleung" to LL(37.48, 130.90), "Seoul" to LL(37.57, 126.98), "Vladivostok" to LL(43.12, 131.89), "Beijing" to LL(39.91, 116.40), "Ulm" to LL(48.40, 9.99)))
            assertFalse(n, TomTomCover.japan(p))
    }

    @Test fun theTerminalNotTheRunway() {
        val all = java.io.File("src/main/assets/airports.txt").useLines { AirportEnds.parse(it) }
        assertTrue(all.size > 3000)
        fun p(n: String, at: LL = LL(43.0410, 144.1930)) = Place(n, "", at)
        // Kushiro: the road before the terminal, by the car park
        for (n in listOf("Kushiro Airport", "釧路空港", "Kushiro")) { val f = AirportEnds.front(p(n), all)!!; assertEquals(n, 0.0, Geo.dist(f, LL(43.0458, 144.1966)), 30.0) }
        assertNull("at the terminal already", AirportEnds.front(p("Kushiro Airport", LL(43.0453, 144.1964)), all))
        for (n in listOf("Airport Hotel", "Flughafenstraße 3", "Flughafen Parkplatz P1")) assertNull(n, AirportEnds.front(p(n), all))
        assertNull("a farm by the airfield", AirportEnds.front(p("Suzuki", LL(43.0360, 144.1890)), all))
        assertNull("no airport there", AirportEnds.front(p("Airport Café", LL(48.40, 9.99)), all))
    }
}
