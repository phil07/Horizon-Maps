package com.headunit.launcher

import org.junit.Assert.*
import org.junit.Test

class SearchTidyTest {
    private val jp = java.io.File("src/main/assets/warnareas.txt").useLines { WarnAreas.read(it, "JP") }
    private val near = LL(43.13, 144.43)
    private fun tidy(l: List<Place>) = SearchTidy.distinct(l.map { SearchTidy.japan(it, jp, false, "Japan") }, near)

    @Test fun kushiroOnceAndNotInSapporo() {
        val l = tidy(listOf(Place("Kushiro Airport", "Japan", LL(43.041, 144.193)), Place("Kushiro Airport", "Sapporo", LL(43.046, 144.180)),
            Place("Kushiro", "Sapporo", LL(42.985, 144.382)), Place("Kushiro", "Sapporo", LL(42.981, 144.385)), Place("Kushiro-eki", "Hokkaidō", LL(42.990, 144.382))))
        assertEquals(listOf("Kushiro Airport", "Kushiro", "Kushiro-eki"), l.map { it.name })
        assertTrue(l.all { it.sub == "Hokkaido, Japan" })
    }

    @Test fun prefecturesAllOverJapan() {
        fun at(la: Double, lo: Double) = SearchTidy.prefecture(LL(la, lo), jp, false)
        assertEquals("Tokyo", at(35.681, 139.767)); assertEquals("Kyoto", at(35.011, 135.768)); assertEquals("Osaka", at(34.434, 135.244))
        assertEquals("Kagoshima", at(28.377, 129.494))
        assertEquals("Okinawa", at(26.206, 127.646)); assertEquals("Fukuoka", at(33.590, 130.401)); assertEquals("Hokkaido", at(43.062, 141.354))
        assertEquals("北海道", SearchTidy.prefecture(LL(43.041, 144.193), jp, true))
    }

    @Test fun realAddressesAndOtherCountriesStay() {
        val a = Place("Lawson", "1-2 Kita-odori, Kushiro", LL(42.985, 144.382)); val b = Place("Aldi", "München", LL(48.137, 11.575))
        assertEquals(listOf(a, b), listOf(a, b).map { SearchTidy.japan(it, jp, false, "Japan") })
    }

    @Test fun branchesStayApart() {
        val here = LL(48.137, 11.575)
        val shops = listOf(Place("Aldi", "München", LL(48.140, 11.575)), Place("Aldi", "München", LL(48.150, 11.575)),
            Place("Lidl", "Hauptstraße 1, München", LL(48.200, 11.575)), Place("Lidl", "Hauptstraße 90, München", LL(48.203, 11.575)))
        assertEquals(shops, SearchTidy.distinct(shops, here))
        // two towns of one name
        val towns = listOf(Place("Neustadt", "Germany", LL(49.35, 8.14)), Place("Neustadt", "Germany", LL(49.73, 11.99)))
        assertEquals(towns, SearchTidy.distinct(towns, here))
    }
}
