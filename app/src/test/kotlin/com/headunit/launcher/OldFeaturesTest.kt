package com.headunit.launcher

import org.junit.Assert.*
import org.junit.Test

/** The features brought back from the app before the rebuild: rerouting by itself, the tank's range and the German sentences. */
class OldFeaturesTest {
    private fun takes(saved: Int = 6, on: Boolean = true, chosen: Boolean = false, pausedUntil: Long = 0L) = AutoReroute.takes(on, saved, 5, chosen, 1000L, pausedUntil)

    @Test fun reroutesFromTheSetSavingOn() {
        assertTrue(takes(5)); assertFalse(takes(4)); assertFalse(takes(on = false))
    }

    @Test fun leavesTheDriversOwnChoiceAlone() {
        assertFalse(takes(chosen = true)); assertFalse(takes(pausedUntil = 2000L)); assertTrue(takes(pausedUntil = 1000L))
    }

    @Test fun litresLeft() {
        assertEquals(15.0, FuelRange.left(25, 300, 60.0, 7.0)!!, 0.01)
        assertEquals(7.0, FuelRange.left(25, 100, null, 7.0)!!, 0.01)
        assertEquals(12.5, FuelRange.left(25, null, null, 7.0)!!, 0.01)
        assertNull(FuelRange.left(null, null, 60.0, 7.0))
    }

    @Test fun rangeAlongTheRoute() {
        // 7 l/100 km on the route, from km 10 on
        val use = { to: Double -> (to - 10_000.0) / 100_000.0 * 7.0 }
        assertEquals(50.0, FuelRange.along(10_000.0, 200_000.0, 3.5, 7.0, use), 0.1)
        assertTrue(FuelRange.along(10_000.0, 30_000.0, 3.5, 7.0, use) in 20.0..50.1)
    }

    @Test fun germanPlaces() {
        assertEquals("search:ladenburg", GermanVoice.place("fahre nach ladenburg"))
        assertEquals("search:hauptstraße 5 in köln", GermanVoice.place("navigiere mich zur hauptstraße 5 in köln"))
        assertEquals("stop:bäcker kaiser", GermanVoice.place("zwischenstopp beim bäcker kaiser"))
        assertEquals("stop:mannheim", GermanVoice.place("füge einen zwischenstopp in mannheim hinzu"))
        assertEquals("stop:ikea", GermanVoice.place("fahre noch zu ikea"))
    }

    @Test fun germanCommandsStayCommands() {
        for (s in listOf("fahre nach hause", "fahr zur arbeit", "zur nächsten tankstelle", "fahre zur nächsten tankstelle", "fahre zur tankstelle", "wo steht mein auto", "wie schnell darf ich hier fahren"))
            assertNull(s, GermanVoice.place(s))
        assertEquals("search:bäckerei schmidt", GermanVoice.lookFor("suche bäckerei schmidt"))
    }
}
