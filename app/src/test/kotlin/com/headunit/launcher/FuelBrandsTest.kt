package com.headunit.launcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FuelBrandsTest {
    @Test fun stationsAreKnownByWholeWords() {
        fun of(s: String) = FuelBrands.find(s)?.id
        assertEquals("aral", of("ARAL Tankstelle")); assertEquals("total", of("TotalEnergies Express De Meern")); assertEquals("total", of("Total")); assertEquals("bp", of("BP-Tankstelle Nord"))
        assertEquals("superu", of("Station U, Lyon")); assertEquals("star", of("star Tankstelle")); assertEquals("sainsburys", of("Sainsbury's Petrol"))
        for (s in listOf("Tankstelle Starnberg", "Totalphone", "Freie Tankstelle", "Molkerei", "Rhembach", "")) assertNull(s, of(s))
    }

    @Test fun everyBrandIsListedOnce() {
        assertEquals(FuelBrands.all.size, FuelBrands.all.map { it.id }.toSet().size)
        val words = FuelBrands.all.flatMap { it.aliases }
        assertEquals(words.size, words.toSet().size); assertTrue(words.all { it == it.lowercase() })
        for (b in FuelBrands.all) for (w in b.aliases) assertEquals(w, b.id, FuelBrands.find(w)?.id)
    }
}
