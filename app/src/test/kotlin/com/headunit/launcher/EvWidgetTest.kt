package com.headunit.launcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** The battery level from the car maker's widget. */
class EvWidgetTest {
    @Test fun readsTheLevelAndNotTheTarget() {
        assertEquals(63, EvWidget.findPct(listOf("Ladeziel 80 %", "Akku: 63 %")))
        assertEquals(78, EvWidget.findPct(listOf("ID.7", "78%", "312 km")))
        assertNull(EvWidget.findPct(listOf("Ladelimit 80 %", "312 km")))
    }

    @Test fun readsTheRange() {
        assertEquals(212, EvWidget.findKm(listOf("63 %", "212", "km")))
        assertNull(EvWidget.findKm(listOf("63 %")))
    }

    @Test fun theTargetInATextOfItsOwn() {
        assertEquals(63, EvWidget.findPct(listOf("Ladeziel", "80 %", "63 %")))
        assertEquals(63, EvWidget.findPct(listOf("63 %", "Ladeziel", "80 %")))
        assertEquals(63, EvWidget.findPct(listOf("Charge limit:", "80%", "Battery", "63%")))
        assertNull(EvWidget.findPct(listOf("Ladelimit", "80 %")))
        // (another word with "Ziel" in it says nothing about the figure after it)
        assertEquals(63, EvWidget.findPct(listOf("Zielort Berlin", "63 %")))
        assertEquals(63, EvWidget.findPct(listOf("%63", "312 km")))
    }

    @Test fun theSameLevelAgain() {
        val min = 60_000L
        // on the road: the old figure shown again, however little was used
        assertTrue(EvWidget.sameIsOld(false, 100 * min, 99 * min, 100 * min))
        // parked for a while, or never driven since: a new reading
        assertFalse(EvWidget.sameIsOld(false, 100 * min, 99 * min, 111 * min)); assertFalse(EvWidget.sameIsOld(false, 90 * min, 99 * min, 100 * min))
        assertTrue(EvWidget.sameIsOld(true, 0L, 99 * min, 111 * min))
    }

    private fun b(words: String = "", id: String = "", inside: String = "", area: Long = 100) = EvWidget.Button(words, id, inside, area)

    @Test fun onlyTheRefreshButtonIsTapped() {
        // Glance (VW): no names, the small one; the big one opens the app
        assertEquals(1, EvWidget.refreshButton(listOf(b(id = "glance_view_id_001", area = 900), b(id = "glance_view_id_016", area = 50)), 1000))
        // one that says so comes first, whatever its size
        assertEquals(1, EvWidget.refreshButton(listOf(b(area = 10), b("Status aktualisieren", area = 300)), 1000))
        assertEquals(0, EvWidget.refreshButton(listOf(b(id = "btn_refresh")), 1000))
        // never one that does something with the car
        assertNull(EvWidget.refreshButton(listOf(b("Entriegeln", area = 50), b(id = "btn_climate", area = 50), b(inside = "Unlock", area = 50), b("Hupen", area = 40)), 1000))
        assertEquals(2, EvWidget.refreshButton(listOf(b("Entriegeln", area = 50), b(inside = "Klima", area = 40), b(area = 80)), 1000))
        assertNull(EvWidget.refreshButton(listOf(b(area = 0), b(area = 400)), 1000))
    }

    @Test fun whichWidgetFiguresAreNew() {
        val min = 60_000L; val now = 1000 * min
        fun news(pct: Int, stored: Int?, shown: Pair<Int, Long>? = null, byWidget: Boolean = true, first: Boolean = false, used: Boolean = false, droveAt: Long = 0L, readAt: Long = 990 * min) =
            EvWidget.isNews(pct, stored, shown, byWidget, first, used, droveAt, readAt, now)
        assertTrue(news(63, null)); assertTrue(news(62, 63)); assertTrue(news(62, 63, first = true))
        // after a restart the widget only shows what it already did
        assertFalse(news(63, 63, first = true))
        // the same again: new while parked, old on the road
        assertTrue(news(63, 63)); assertFalse(news(63, 63, droveAt = 999 * min)); assertFalse(news(63, 63, used = true))
        // the car says 60 by now: the widget's 63 from before the drive doesn't come back, its next figure does
        assertFalse(news(63, 60, shown = 63 to 900 * min, byWidget = false, droveAt = 950 * min)); assertFalse(news(63, 60, shown = 63 to 900 * min, byWidget = false, first = true))
        assertTrue(news(59, 60, shown = 63 to 900 * min, byWidget = false, droveAt = 950 * min))
    }

    @Test fun tapsAreRarerWithoutNews() {
        assertEquals(60_000L, EvWidget.tapEvery(0)); assertEquals(60_000L, EvWidget.tapEvery(5)); assertEquals(300_000L, EvWidget.tapEvery(6))
    }
}
