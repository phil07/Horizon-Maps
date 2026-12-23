package com.headunit.launcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class PoiSearchTest {
    @Test fun kinds() {
        for (q in listOf("Supermarkt", " apotheken ", "Café", "gas station", "Bäcker")) assertNotNull(q, PoiSearch.kindOf(q))
        for (q in listOf("Edeka", "Apotheke am Markt", "Bankstraße", "")) assertNull(q, PoiSearch.kindOf(q))
        assertEquals("pharmacy", PoiSearch.kindOf("Apotheke")!!.tomtom)
    }

    @Test fun kindFirstAfterYourOwn() {
        fun p(name: String, lat: Double) = Place(name, "", LL(lat, 9.0))
        val own = p("Post", 48.5); val far = p("Post", 52.0); val near = p("Postfiliale Ulm", 48.01)
        assertEquals(listOf(own, near, far), PoiSearch.kindFirst("post", listOf(far, own), listOf(near)) { it === own })
        assertEquals("nothing near: as found", listOf(far), PoiSearch.kindFirst("post", listOf(far), emptyList()) { false })
    }
}
