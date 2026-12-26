package com.headunit.launcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FuelSearchTest {
    private val here = LL(40.0, -3.7)
    private fun at(m: Double) = LL(40.0 + m / 111_195.0, -3.7)
    private fun priced(m: Double, c: Double) = FuelSearch.Priced(Place("P${m.toInt()}", "Madrid", at(m)), c, "€")

    @Test fun oneStationInBothKeepsItsNameAndGetsThePrice() {
        val plain = listOf(Place("Repsol", "Calle Mayor 1", at(500.0)), Place("Cepsa", "Calle Luna 2", at(900.0)))
        val pr = listOf(priced(540.0, 145.9), priced(2000.0, 139.9))
        val l = FuelSearch.merge(plain, pr, here)
        assertEquals(listOf("Repsol", "Cepsa", "P2000"), l.map { it.name })
        val t = FuelSearch.tags(l, pr)
        assertEquals("€1.459", t[at(500.0)]!!.text); assertFalse(t[at(500.0)]!!.cheapest); assertTrue(t[l[2].pos]!!.cheapest); assertFalse(at(900.0) in t)
    }

    @Test fun theCheapestIsAlwaysInTheList() {
        val pr = (1..30).map { priced(it * 300.0, 150.0 - it) }
        val l = FuelSearch.merge(emptyList(), pr, here)
        assertEquals(12, l.size); assertEquals("P9000", l.last().name); assertEquals("P300", l.first().name)
    }

    @Test fun onePriceIsNoBargain() { val pr = listOf(priced(100.0, 150.0)); assertFalse(FuelSearch.tags(pr.map { it.place }, pr).values.single().cheapest) }

    @Test fun fuelWordsInManyLanguages() {
        for ((l, w) in listOf("es" to "Gasolinera", "fr" to "station-service", "it" to "distributore", "pl" to "stacja paliw", "nl" to "tankstation", "de" to "Tankstelle", "tr" to "benzinlik"))
            assertEquals("$l $w", "fuel", L.kindWord(w, l))
        for (w in listOf("Calle Gasolinera 3", "Madrid", "casa", "")) assertEquals(w, null, L.kindWord(w, "es"))
        assertTrue(FuelSearch.isFuel("petrol station")); assertTrue(FuelSearch.isFuel("Tankstelle")); assertFalse(FuelSearch.isFuel("Shell"))
    }
}
