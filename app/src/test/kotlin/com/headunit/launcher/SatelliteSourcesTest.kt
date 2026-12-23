package com.headunit.launcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SatelliteSourcesTest {
    private fun chain(choice: String, tomtom: String = "", esri: String = "", maptiler: String = "") = SatelliteSources.chain(choice, tomtom, esri, maptiler)

    @Test fun onlySourcesWithAKeyAndAlwaysEoxLast() {
        assertEquals(listOf(SatProvider.EOX), chain("auto", esri = " "))
        assertEquals(listOf(SatProvider.TOMTOM, SatProvider.ESRI, SatProvider.MAPTILER, SatProvider.EOX), chain("auto", "t", "e", "m"))
        assertEquals(listOf(SatProvider.EOX), chain("esri", tomtom = "t"))
        assertEquals(listOf(SatProvider.ESRI, SatProvider.EOX), chain("esri", "t", "e"))
        assertEquals(listOf(SatProvider.EOX), chain("eox", "t", "e", "m"))
        // (the choice of the app before it was rebuilt, no longer there: automatic)
        assertEquals(listOf(SatProvider.TOMTOM, SatProvider.EOX), chain("mapbox", tomtom = "t"))
    }

    @Test fun statePhotosWhenChosenOrNothingSharper() {
        assertTrue(SatelliteSources.withStates("auto", SatProvider.EOX))
        assertFalse(SatelliteSources.withStates("auto", SatProvider.TOMTOM))
        assertTrue(SatelliteSources.withStates("landesamt", SatProvider.TOMTOM))
        assertFalse(SatelliteSources.withStates("eox", SatProvider.EOX))
    }

    @Test fun aRefusedKeyIsToldFromNoAnswer() {
        assertEquals(true, SatelliteSources.verdict(200, "image/jpeg"))
        assertEquals(false, SatelliteSources.verdict(200, "application/json"))
        assertEquals(false, SatelliteSources.verdict(403, null))
        assertEquals(false, SatelliteSources.verdict(429, null))
        assertNull(SatelliteSources.verdict(503, null))
    }

    @Test fun allSixteenStatesWithValidAreas() {
        assertEquals(16, SatelliteSources.states.map { it.code }.toSet().size)
        for (s in SatelliteSources.states) {
            assertTrue(s.code, s.west < s.east && s.south < s.north && s.west > 5.5 && s.east < 15.2 && s.south > 47.0 && s.north < 55.2)
            assertTrue(s.code, SatelliteSources.wmsTiles(s).contains("{bbox-epsg-3857}"))
        }
    }

    @Test fun layersFromTheStoreAndTheirCredits() {
        val l = SatelliteSources.look(SatProvider.EOX, SatelliteSources.EOX_TILES, true, "normal") { "http://127.0.0.1:1/t/$it/{z}/{x}/{y}" }
        assertEquals(17, l.layers.size)
        assertTrue(l.stored && l.layers.all { it.tiles.startsWith("http://127.0.0.1:1/t/") })
        val munich = l.creditAt(48.14, 11.57)
        assertTrue(munich, "Bayerische" in munich && "EOX" in munich && "Sachsen" !in munich)
        assertEquals(SatProvider.EOX.credit, l.creditAt(48.85, 2.35))
        // (no store: straight from the source)
        val tomtom = SatelliteSources.look(SatProvider.TOMTOM, "https://t/{z}", false, "strong") { null }
        assertEquals("https://t/{z}", tomtom.layers.single().tiles)
        assertFalse(tomtom.stored)
        assertTrue(tomtom.lines > l.lines && tomtom.brightness < l.brightness)
    }
}
