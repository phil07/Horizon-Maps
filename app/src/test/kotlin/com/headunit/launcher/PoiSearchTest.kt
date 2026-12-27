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

    @Test fun nearMe() {
        fun kind(q: String) = PoiSearch.kindOf(q)?.en
        for (q in listOf("Fitnessstudio in der Nähe", "gym near me", "Gym", "suche ein Fitnessstudio in meiner Nähe", "nearest gym", "Wo ist das nächste Fitnessstudio?", "fitnessstudio um mich herum"))
            assertEquals(q, "Gym", kind(q))
        assertEquals("Pharmacy", kind("die nächste Apotheke")); assertEquals("Cafe", kind("Café in der Nähe von mir"))
        for (q in listOf("Apotheke in der Nähe von Ulm", "Nähe", "in der Nähe", "Edeka in der Nähe", "Parkstraße", "Die Bank", "Barcelona")) assertNull(q, kind(q))
        // only words like these mean round you, even on a route
        assertEquals(listOf(true, true, true, false, false), listOf("gym near me", "nächste Apotheke", "Zoo in der Nähe", "Apotheke", "suche Apotheke").map { PoiKinds.asked(it).near })
    }

    @Test fun everyKindHasItsOwnNameAndWords() {
        val kinds = PoiKinds.all
        assertEquals(kinds.size, kinds.map { it.first.en }.toSet().size)
        val words = kinds.flatMap { it.second }
        assertEquals(emptyList<String>(), words.groupBy { it }.filter { it.value.size > 1 }.keys.toList())
        for ((k, w) in kinds) for (x in w) assertEquals(x, k, PoiSearch.kindOf(x))
        // what the nearby list is asked for leads back to the kind, unless a round button has it
        for ((k, _) in kinds) if (k.nearby.contains('=')) { assertEquals(k, PoiKinds.ofNearby(k.nearby)); assertEquals(k.label, Overpass.kindLabel(k.nearby)) }
        assertEquals("fuel", PoiSearch.kindOf("Tankstelle")!!.nearby); assertNull(PoiKinds.ofNearby("fuel"))
    }

    @Test fun roundTheCornerFirst() {
        val q = Overpass.nearFirst(listOf("[a]"), LL(48.0, 10.0), 10_000, 20)
        assertEquals("[out:json][timeout:20];(nwr(around:2500,48.0,10.0)[a];);out center tags 200;(nwr(around:10000,48.0,10.0)[a];);out center tags 200;", q)
    }
}
