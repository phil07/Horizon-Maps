package com.headunit.launcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RoadRefsTest {
    @Test fun nationalNumberFirst() {
        assertEquals("A 4", RoadRefs.street("E40", listOf("E40", "A4"), "DE"))
        assertEquals("A 4", RoadRefs.street("", listOf("E40/A4"), "DE"))
        assertEquals("E40", RoadRefs.street("E40", emptyList(), "PL"))
        assertEquals("A 4", RoadRefs.street("A 4 (E 40)", emptyList(), "DE"))
        assertEquals("", RoadRefs.street("", emptyList(), "DE"))
    }

    @Test fun namesStay() {
        assertEquals("Hauptstraße", RoadRefs.street("Hauptstraße", listOf("B27"), "DE"))
        assertEquals("Lee Rd/Main St", RoadRefs.street("Lee Rd/Main St", emptyList(), "US"))
        assertEquals("A1(M)", RoadRefs.street("A1(M)", emptyList(), "GB"))
        assertEquals("B 27", RoadRefs.beside("Hauptstraße", listOf("B27"), "DE"))
        assertEquals("", RoadRefs.beside("A 4", listOf("E40", "A4"), "DE"))
        assertEquals("", RoadRefs.beside("", listOf("A4"), "DE"))
    }

    @Test fun whatCountsAsANumber() {
        for (s in listOf("A4", "B 27", "M25", "A34(M)", "E 40", "St 2045")) assertTrue(s, RoadRefs.isRef(s))
        for (s in listOf("Ring 1a b", "Hauptstraße", "Straße des 17. Juni")) assertFalse(s, RoadRefs.isRef(s))
        assertTrue(RoadRefs.isEuro("E 40")); assertFalse(RoadRefs.isEuro("A 4"))
    }

    @Test fun platesOncePerRoad() {
        val steps = listOf(Step(0.0, "DEPART", "Hauptstraße", ""), Step(500.0, "TURN_LEFT", "Ring", "", ref = "B 27"), Step(600.0, "TURN_LEFT", "B 27", ""),
            Step(2000.0, "TURN_LEFT", "A 8", ""), Step(9000.0, "TURN_LEFT", "E 52", ""))
        val r = Route(listOf(LL(48.0, 9.0), LL(48.1, 9.0)), doubleArrayOf(0.0, 11_000.0), steps, 11_000.0, 600.0, 0.0)
        val at = ArrayList<Double>()
        val plates = RoadRefs.plates(r, "DE") { at += it; LL(48.0, 9.0) }
        assertEquals(listOf("B 27", "A 8"), plates.map { it.text })
        assertEquals(listOf(550.0, 2080.0), at)
        assertTrue(plates[0].back != plates[1].back)
    }
}
