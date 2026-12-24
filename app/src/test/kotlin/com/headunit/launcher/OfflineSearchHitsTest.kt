package com.headunit.launcher

import org.junit.Assert.assertEquals
import org.junit.Test

/** What the offline search keeps from what the files found. */
class OfflineSearchHitsTest {
    @Test fun aHospitalPinnedInTheWrongPlaceIsLeftOut() {
        fun h(name: String, lat: Double, cat: String, open: Boolean) = OfflineSearchDb.Hit(Place(name, cat, LL(lat, -1.4)), lat, open = open, cat = cat)
        val l = OfflineSearchDb.tidy(listOf(h("Southampton General Hospital", 50.92, "Hospital", true), h("Southampton General Hospital", 50.94, "Hospital", false), h("Costa", 50.92, "Coffee shop", true), h("Costa", 50.94, "Cafe", false)))
        assertEquals(listOf(50.94, 50.92, 50.94), l.map { it.pos.lat })
    }

    @Test fun aKnownHouseTakesOverFromAGuess() {
        val out = ArrayList<OfflineSearchDb.Hit>()
        fun h(name: String, lat: Double, approx: Boolean) = OfflineSearchDb.Hit(Place(name, "", LL(lat, -1.4)), 0.0, approx = approx, exact = true)
        OfflineSearchDb.add(out, listOf(h("4 Lodge Road", 50.92, true)), "4 lodge road"); OfflineSearchDb.add(out, listOf(h("4 Lodge Road", 50.921, false)), "4 lodge road")
        OfflineSearchDb.add(out, listOf(h("4 Lodge Road", 50.922, true)), "4 lodge road")
        assertEquals(listOf(50.921), out.map { it.place.pos.lat })
    }
}
