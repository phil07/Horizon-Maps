package com.headunit.launcher

import java.time.LocalDate
import java.util.Calendar
import java.util.TimeZone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Whether the destination is open on arrival, and when the one call of Fewer words comes. */
class ClosingTest {
    private val berlin = TimeZone.getTimeZone("Europe/Berlin")
    // (9 November 2026 is a Monday)
    private fun at(day: Int, h: Int, m: Int = 0) = Calendar.getInstance(berlin).apply { clear(); set(2026, Calendar.NOVEMBER, day, h, m, 0) }.timeInMillis
    private fun osm(s: String, off: Set<LocalDate> = emptySet()) = OpenTimes.ofOsm(s, at(9, 12), berlin, off)!!
    private val shop = "Mo-Fr 08:00-20:00; Sa 08:00-18:00; Su,PH off"

    @Test fun levels() {
        fun l(ms: Long) = ClosingWatch.level(osm(shop).arriving(ms)!!)
        assertEquals(0, l(at(9, 19, 30))); assertEquals(1, l(at(9, 19, 31))); assertEquals(1, l(at(9, 19, 59))); assertEquals(2, l(at(9, 20))); assertEquals(2, l(at(9, 7, 50)))
        assertEquals(15, osm(shop).arriving(at(9, 19, 45))!!.left)
    }

    @Test fun saysWhenItOpens() {
        assertEquals("08:00", osm(shop).arriving(at(9, 7))!!.opens)
        assertEquals(OpeningHours.dayName(0) + " 08:00", osm(shop).arriving(at(14, 19))!!.opens)
    }

    @Test fun pastMidnightAndRoundTheClock() {
        val bar = osm("Fr,Sa 18:00-03:00")
        assertTrue(bar.arriving(at(14, 1))!!.open); assertEquals(20, bar.arriving(at(14, 2, 40))!!.left); assertFalse(bar.arriving(at(14, 3))!!.open)
        val two = osm("Mo-Su 00:00-24:00")
        assertEquals(0, ClosingWatch.level(two.arriving(at(9, 23, 55))!!)); assertEquals(0, ClosingWatch.level(osm("24/7").arriving(at(10, 23, 55))!!))
    }

    @Test fun holidays() {
        val day = setOf(LocalDate.of(2026, 11, 10))
        assertFalse(osm(shop, day).arriving(at(10, 12))!!.open); assertTrue(osm(shop).arriving(at(10, 12))!!.open)
        // (nothing said about them: as on any day)
        assertTrue(osm("Mo-Sa 08:00-20:00", day).arriving(at(10, 12))!!.open)
        assertTrue(osm("Mo-Sa 08:00-20:00; PH 10:00-12:00", day).arriving(at(10, 11))!!.open); assertFalse(osm("Mo-Sa 08:00-20:00; PH 10:00-12:00", day).arriving(at(10, 13))!!.open)
        assertEquals(emptyList<IntRange>(), OpeningHours.holiday("Mo-Sa 08:00-20:00; PH,Su off")); assertNull(OpeningHours.holiday("Mo-Sa 08:00-20:00"))
        assertEquals(listOf(480..1200), OpeningHours.parse("Mo-Su,PH 08:00-20:00")!![6])
    }

    @Test fun nothingIsSaidBeyondWhatIsKnown() {
        assertNull(osm(shop).arriving(at(25, 12))); assertNull(OpenTimes.ofOsm("sunrise-sunset", at(9, 12), berlin)); assertNull(OpenTimes.ofOsm("Mo-Su off", at(9, 12), berlin))
    }

    @Test fun aPlaceIsOnlyItselfByName() {
        assertTrue(PlaceInfo.sameName("rewe", "rewe")); assertTrue(PlaceInfo.sameName("rewe markt", "rewe"))
        assertFalse(PlaceInfo.sameName("hamburg", "sparkasse hamburg")); assertFalse(PlaceInfo.sameName("aldi", "")); assertFalse(PlaceInfo.sameName("rewe", "rewerk"))
    }

    @Test fun theClockAtTheDestination() {
        val lisbon = TimeZone.getTimeZone("Europe/Lisbon"); val t = at(9, 12)
        assertEquals(berlin, ClosingWatch.zoneOf("AT", false, berlin, t, listOf(TimeZone.getTimeZone("Europe/Vienna"))))
        assertEquals(lisbon, ClosingWatch.zoneOf("PT", true, berlin, t, listOf(lisbon)))
        val us = listOf("America/New_York", "America/Chicago").map { TimeZone.getTimeZone(it) }
        assertEquals(us[0], ClosingWatch.zoneOf("US", false, us[0], t, us)); assertNull(ClosingWatch.zoneOf("US", true, us[0], t, us)); assertNull(ClosingWatch.zoneOf(null, true, berlin, t, emptyList()))
    }

    @Test fun theOneCallComesInTime() {
        assertEquals(120.0, LessTalk.callAt(0.0), 0.1); assertEquals(168.0, LessTalk.callAt(14.0), 0.1); assertEquals(400.0, LessTalk.callAt(40.0), 0.1)
        assertTrue(LessTalk.joined(90.0)); assertFalse(LessTalk.joined(0.0)); assertFalse(LessTalk.joined(300.0))
    }
}
