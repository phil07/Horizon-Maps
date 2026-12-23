package com.headunit.launcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class VignetteTest {
    @Test fun countries() {
        assertEquals("AT", Vignette.countryOf(LL(48.2082, 16.3738)))   // Wien
        assertEquals("AT", Vignette.countryOf(LL(47.2692, 11.4041)))   // Innsbruck
        assertEquals("CH", Vignette.countryOf(LL(47.3769, 8.5417)))    // Zürich
        assertEquals("CZ", Vignette.countryOf(LL(50.0755, 14.4378)))   // Prag
        assertEquals("HU", Vignette.countryOf(LL(47.4979, 19.0402)))   // Budapest
        assertNull(Vignette.countryOf(LL(48.1374, 11.5755)))          // München
        assertNull(Vignette.countryOf(LL(47.6597, 9.1755), 1500.0))   // Konstanz, right at the Swiss border
        assertNull(Vignette.countryOf(LL(47.6130, 12.1890), 1500.0))  // Kiefersfelden
    }

    @Test fun roads() {
        assertTrue(Vignette.vignetteRoad("AT", "A 12", -1))
        assertTrue(Vignette.vignetteRoad("AT", "Westautobahn", -1))
        assertTrue(Vignette.vignetteRoad("AT", "", 130))
        assertFalse(Vignette.vignetteRoad("AT", "B 179", 100))
        assertTrue(Vignette.vignetteRoad("CZ", "D1", -1))
        assertTrue(Vignette.vignetteRoad("HU", "M1", -1))
        assertTrue(Vignette.vignetteRoad("RO", "DN1", 90))
    }

    @Test fun roadsWithoutOne() {
        assertTrue(Vignette.freeInAustria(LL(47.80, 13.00), "A 1"))      // Walserberg to Salzburg Nord
        assertFalse(Vignette.freeInAustria(LL(47.78, 13.00), "A 10"))    // the Tauern motorway starts in the same corner
        assertFalse(Vignette.freeInAustria(LL(48.20, 14.50), "A 1"))
        assertTrue(Vignette.freeInAustria(LL(47.58, 12.17), "A 12"))     // Kufstein
        assertTrue(Vignette.freeInAustria(LL(47.10, 11.45), "A 13"))     // Brenner: its own toll instead
    }

    /** A straight road between two places, on [street] all the way. */
    private fun road(street: String, vararg p: LL): Route {
        val pts = p.toList().zipWithNext().flatMap { (a, b) -> (0 until 200).map { i -> LL(a.lat + (b.lat - a.lat) * i / 200, a.lon + (b.lon - a.lon) * i / 200) } } + p.last()
        val cum = DoubleArray(pts.size); for (i in 1 until pts.size) cum[i] = cum[i - 1] + Geo.dist(pts[i - 1], pts[i])
        return Route(pts, cum, listOf(Step(0.0, "STRAIGHT", street, "")), cum.last(), 3600.0, 0.0)
    }
    private val munich = LL(48.10, 11.60); private val rosenheim = LL(47.85, 12.10); private val linz = LL(48.25, 14.30)

    @Test fun alongARoute() {
        val r = road("A 1", rosenheim, linz)
        val v = Vignette.along(r)
        assertEquals(listOf("AT"), v.needs.map { it.cc })
        assertTrue(v.needs[0].off > 50_000)
        assertTrue(Vignette.along(road("B 1", rosenheim, linz)).none)
        assertTrue(Vignette.along(road("A 8", munich, rosenheim)).none)
    }

    @Test fun tomtomKnowsBetter() {
        val r = road("A 1", rosenheim, linz)
        r.vignette = emptyList()
        assertTrue(Vignette.along(r).none)
        r.vignette = listOf(r.len - 30_000.0 to r.len)
        assertEquals(r.len - 30_000.0, Vignette.along(r).needs.single().off, 400.0)
    }

    @Test fun brennerIsATollOnly() {
        val v = Vignette.along(road("A 13", LL(47.24, 11.40), LL(47.03, 11.50)))
        assertEquals(emptyList<Vignette.Need>(), v.needs)
        assertEquals(listOf("A 13 Brenner"), v.sections)
    }

    @Test fun avoidsOnlyCountriesPassedThrough() {
        val c = Vignette.passedThrough(listOf(munich, LL(46.05, 14.50)))   // to Ljubljana
        assertTrue("AT" in c); assertFalse("SI" in c)
        val with = road("A 1", rosenheim, linz); val without = road("B 1", rosenheim, linz)
        assertEquals(listOf(without, with), Vignette.fewestFirst(listOf(with, without), c))
        assertEquals(listOf(with, without), Vignette.fewestFirst(listOf(with, without), emptySet()))
    }

    @Test fun tomtomRequest() {
        assertNull(TomTomRest.avoidBody(emptyList()))
        assertEquals("{\"avoidVignette\":[\"AUT\"]}", TomTomRest.avoidBody(emptyList(), Vignette.iso3(setOf("AT"))))
    }
}
