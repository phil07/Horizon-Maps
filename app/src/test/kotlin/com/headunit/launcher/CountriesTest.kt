package com.headunit.launcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CountriesTest {
    @Test fun places() {
        val at = mapOf("AT" to LL(48.2082, 16.3738), "CH" to LL(47.3769, 8.5417), "CZ" to LL(50.0755, 14.4378), "HU" to LL(47.4979, 19.0402), "DE" to LL(48.1374, 11.5755),
            "LI" to LL(47.1410, 9.5215), "LU" to LL(49.6116, 6.1319), "SM" to LL(43.9424, 12.4578), "FR" to LL(48.8566, 2.3522), "NO" to LL(59.9139, 10.7522), "GB" to LL(51.5074, -0.1278),
            "NL" to LL(52.3676, 4.9041), "DK" to LL(55.6761, 12.5683), "IT" to LL(45.4642, 9.1900), "PL" to LL(52.2297, 21.0122), "ES" to LL(40.4168, -3.7038), "IE" to LL(53.3498, -6.2603), "HR" to LL(43.51, 16.44))
        at.forEach { (cc, p) -> assertEquals(cc, Countries.at(p)) }
        assertEquals("IT", Countries.at(LL(45.44, 12.33)))   // Venezia
        assertEquals("NL", Countries.at(LL(51.45, 3.57)))    // Vlissingen
        assertEquals("GB", Countries.at(LL(53.41, -2.99)))   // Liverpool
        assertNull(Countries.at(LL(55.0, 3.0)))        // the North Sea
        assertNull(Countries.at(LL(40.71, -74.0)))     // New York
        assertNull(Countries.at(LL(47.6597, 9.1755), Countries.INSIDE_M))    // Konstanz, right at the Swiss border
        assertNull(Countries.at(LL(47.6130, 12.1890), Countries.INSIDE_M))   // Kiefersfelden
    }

    private fun road(vararg p: LL): Route {
        val pts = p.toList().zipWithNext().flatMap { (a, b) -> (0 until 400).map { i -> LL(a.lat + (b.lat - a.lat) * i / 400, a.lon + (b.lon - a.lon) * i / 400) } } + p.last()
        val cum = DoubleArray(pts.size); for (i in 1 until pts.size) cum[i] = cum[i - 1] + Geo.dist(pts[i - 1], pts[i])
        return Route(pts, cum, emptyList(), cum.last(), 3600.0, 0.0)
    }

    @Test fun munichToVerona() {
        val cs = Countries.along(road(LL(48.137, 11.575), LL(47.60, 12.18), LL(47.27, 11.40), LL(47.0, 11.5), LL(46.5, 11.35), LL(45.44, 10.99)))
        assertEquals(listOf("DE", "AT", "IT"), cs.map { it.cc })
        assertEquals(0.0, cs[0].off, 0.0)
        assertTrue(cs[1].off in 55_000.0..85_000.0)
    }

    /** (the border is hundreds of metres from the end: it still counts as arriving there, and an ordinary trip names one country) */
    @Test fun shortTrips() {
        assertEquals(listOf("DE"), Countries.along(road(LL(48.10, 11.60), LL(47.85, 12.10))).map { it.cc })
        assertEquals(listOf("DE", "CH"), Countries.along(road(LL(47.70, 9.12), LL(47.6480, 9.1720))).map { it.cc })
    }

    @Test fun whatIsSaid() {
        L.set("de")
        try {
            val de = BorderDrivingInfo.forCountry("DE")!!
            assertEquals("50 / 100 / frei (Richtwert 130) km/h · Notruf 112 Rettung und Feuerwehr · 110 Polizei · Euro · Deutsch", de.short(limits = true))
            assertEquals("Nächstes Land: Deutschland. Richtwerte für das Tempo: 50 im Ort, 100 auf Landstraßen und 130 auf Autobahnen. Notruf 112 Rettung und Feuerwehr, 110 Polizei.", de.spoken(limits = true))
            assertEquals("Nächstes Land: Frankreich. Richtwerte für das Tempo: 50 im Ort, 80 bis 90 auf Landstraßen und 130 auf Autobahnen. Notruf 112.", BorderDrivingInfo.forCountry("FR")!!.spoken(limits = true))
            assertEquals("Nächstes Land: Österreich. Notruf 112.", BorderDrivingInfo.forCountry("AT")!!.spoken(limits = false))
            // no country's text keeps an English word
            for (cc in java.util.Locale.getISOCountries()) {
                val i = BorderDrivingInfo.forCountry(cc)!!
                val said = i.short(true).replace("Northern Territory", "") + i.spoken(true).removePrefix("Nächstes Land: ${i.country}. ")
                assertFalse("$cc: $said", Regex("\\b(by|at|in the|up to|none|or|police|fire|ambulance|motorways?|wet|day|night|rules|sections|state|verified|varies|to)\\b", RegexOption.IGNORE_CASE).containsMatchIn(said))
            }
        } finally { L.set("en") }
        assertEquals("Next country: Germany. Usual limits: 50 in towns, 100 on country roads and 130 advised on motorways. Emergency number 112 ambulance/fire, 110 police.", BorderDrivingInfo.forCountry("DE")!!.spoken(limits = true))
    }
}
