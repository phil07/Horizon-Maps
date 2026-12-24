package com.headunit.launcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

/** Umweltzonen, the battery review and the reminder to warm the battery. */
class IdeasTest {
    private fun zone(name: String, lat: Double, lon: Double, cc: String = "DE") =
        Zones.Zone(name, listOf(listOf(LL(lat - 0.05, lon - 0.05), LL(lat - 0.05, lon + 0.05), LL(lat + 0.05, lon + 0.05), LL(lat + 0.05, lon - 0.05), LL(lat - 0.05, lon - 0.05))), cc)

    @Test fun onlyZonesNearTheWayAreKeptAwayFrom() {
        val l = listOf(zone("Berlin", 52.5, 13.4), zone("Köln", 50.94, 6.96), zone("Frankfurt", 50.11, 8.68), zone("Heidelberg", 49.41, 8.69), zone("Hannover", 52.37, 9.74))
        assertEquals(listOf("Frankfurt", "Heidelberg"), Zones.between(l, LL(49.0, 8.4), LL(50.5, 8.7)).map { it.name }.sorted())
        assertEquals(1, Zones.between(l, LL(49.0, 8.4), LL(50.5, 8.7), max = 1).size)
        // (start and end in one place)
        assertEquals(listOf("Berlin"), Zones.between(l, LL(52.4, 13.3), LL(52.4, 13.3)).map { it.name })
        assertTrue(l[0].umwelt); assertFalse(zone("ULEZ", 51.5, 0.0, "GB").umwelt)
    }

    private fun day(y: Int, m: Int, d: Int) = Calendar.getInstance().apply { clear(); set(y, m - 1, d, 12, 0) }.timeInMillis
    private fun drive(at: Long, km: Double, from: Int, end: Int?, plan: Int? = null, charged: Boolean = false) = EvDrive(at, "Ziel", km, from, plan, end, charged, 80.0)

    @Test fun drivesSurviveBeingStored() {
        val l = listOf(drive(day(2026, 12, 23), 42.5, 80, 71, 69), drive(day(2026, 12, 22), 210.0, 90, null, null, true))
        assertEquals(l, EvReview.read(EvReview.write(l)))
        assertTrue(EvReview.read("").isEmpty()); assertTrue(EvReview.read("broken").isEmpty())
        assertEquals(EvReview.KEEP, EvReview.read(EvReview.write(List(300) { l[0] })).size)
    }

    @Test fun useIsOnlyToldWhereItCanBe() {
        assertEquals(20.0, drive(0, 40.0, 80, 70).per100!!, 1e-9)
        assertNull(drive(0, 40.0, 80, 70, charged = true).per100); assertNull(drive(0, 40.0, 80, null).per100)
        assertNull("a few percent say too little", drive(0, 10.0, 80, 79).per100); assertNull(drive(0, 2.0, 80, 70).per100)
        assertEquals(3, drive(0, 40.0, 80, 70, 67).off); assertNull(drive(0, 40.0, 80, 70, 67, true).off)
    }

    @Test fun weeksBeginOnMondayAndLongDrivesCountForMore() {
        // Monday 21 and Sunday 27 December 2026 are one week, Sunday the 20th is the week before
        val w = EvReview.weeks(listOf(drive(day(2026, 12, 27), 100.0, 80, 55), drive(day(2026, 12, 21), 20.0, 60, 50), drive(day(2026, 12, 20), 40.0, 80, 70)))
        assertEquals(2, w.size)
        assertEquals((20.0 + 8.0) / 120.0 * 100, w[0].per100, 1e-9); assertEquals(120.0, w[0].km, 1e-9); assertEquals(20.0, w[1].per100, 1e-9)
        assertTrue(w[0].monday > w[1].monday)
    }

    @Test fun accuracyNeedsAFewDrives() {
        val a = listOf(drive(3, 40.0, 80, 70, 67), drive(2, 40.0, 80, 70, 71), drive(1, 40.0, 80, 70, 66))
        assertNull(EvReview.accuracy(a.take(2)))
        val (off, lean) = EvReview.accuracy(a)!!
        assertEquals(8.0 / 3, off, 1e-9); assertEquals(2.0, lean, 1e-9)
    }

    @Test fun batteryIsWarmedForFastChargersOnly() {
        assertTrue(EvTrip.preheatNow(1500.0, 30, 150)); assertTrue(EvTrip.preheatNow(1500.0, 30, null))
        assertFalse("too early", EvTrip.preheatNow(2400.0, 30, 150)); assertFalse("too late to help", EvTrip.preheatNow(200.0, 30, 150))
        assertFalse("a slow one", EvTrip.preheatNow(1500.0, 30, 22))
    }

    // ---- round trips ----
    private val home = LL(49.41, 8.69)

    @Test fun aRoundTripGoesTheWayAskedFor() {
        val c = RoundTrip.corners(home, 90.0, 10_000.0, right = true)
        // (a circle to the east: every point lies east of the start, and all are on it)
        assertTrue(c.all { it.lon > home.lon })
        val mid = RoundTrip.move(home, 90.0, 10_000.0)
        for (p in c) assertEquals(10_000.0, Geo.dist(mid, p), 60.0)
        // turning right to the east it is passed north side first
        assertTrue(c[0].lat > home.lat && c[2].lat < home.lat)
        val l = RoundTrip.corners(home, 90.0, 10_000.0, right = false)
        assertTrue(l[0].lat < home.lat && l[2].lat > home.lat)
    }

    private fun loop(len: Double, secs: Double) = Route(List(20) { home }, DoubleArray(20) { it * len / 19 }, emptyList(), len, secs, 0.0)

    @Test fun theCircleGrowsUntilTheRouteFits() {
        // (roads here are twice as long as the circle: too long at first)
        val asked = ArrayList<Double>()
        val t = RoundTrip.plan(home, TourWish(null, 100_000.0, null, false), 0.0 to true, "x") { _, r -> asked += r; loop(r * 2 * Math.PI * 2.0, 3600.0) }!!
        assertEquals(100_000.0, t.len, 12_000.0); assertEquals(2, asked.size); assertTrue(asked[1] < asked[0])
        val byTime = RoundTrip.plan(home, TourWish(7200.0, null, null, true), 0.0 to true, "x") { _, r -> loop(r * 8, r * 8 / 10.0) }!!
        assertEquals(7200.0, byTime.secs, 900.0)
        assertNull(RoundTrip.plan(home, TourWish(null, 100_000.0, null, false), 0.0 to true, "x") { _, _ -> null })
        assertNull("nothing like what was asked for", RoundTrip.plan(home, TourWish(null, 100_000.0, null, false), 0.0 to true, "x") { _, _ -> loop(20_000.0, 900.0) })
    }

    @Test fun aRoundTripTakesAtMostThreeTries() {
        var n = 0
        RoundTrip.plan(home, TourWish(null, 100_000.0, 45, false), 0.0 to true, "x") { _, _ -> n++; loop(140_000.0, 900.0) }
        assertEquals(3, n); assertEquals(3, RoundTrip.ways(null).size); assertEquals(45.0, RoundTrip.ways(45)[0].first, 0.0)
    }

    // ---- appointments, widget ----
    @Test fun onlyRealPlacesAreOffered() {
        for (w in listOf("Hauptstr. 5, 69115 Heidelberg", "Zahnarzt Dr. Muster, Berliner Str. 3", "Rathaus Mannheim")) assertTrue(w, CalendarTrips.isPlace(w))
        for (w in listOf("", "https://meet.example.com/x", "Teams-Besprechung", "Microsoft Teams Meeting", "Zoom Meeting", "online", "+49 6221 123456", "12")) assertFalse(w, CalendarTrips.isPlace(w))
    }

    @Test fun theNextLookAtTheCalendarComesInTime() {
        val now = 1_000_000_000_000L; val min = 60_000L; val h = 60 * min
        // leaving in two hours: half way to the notice first, then the notice itself
        assertEquals(now + 55 * min, CalendarTrips.nextCheck(now, null, now + 2 * h))
        assertEquals(now + 20 * min, CalendarTrips.nextCheck(now, null, now + 30 * min))
        assertEquals(now + min, CalendarTrips.nextCheck(now, null, now + 5 * min))
        assertEquals(now + 2 * h, CalendarTrips.nextCheck(now, now + 5 * h, null))
        assertEquals("entries made meanwhile are found", now + 3 * h, CalendarTrips.nextCheck(now, now + 20 * h, null))
        assertEquals(now + 3 * h, CalendarTrips.nextCheck(now, null, null))
        assertEquals(now - 5 * min - 30 * min, CalendarTrips.leaveAt(now, 1800.0))
    }

    @Test fun widgetRowsFitItsHeight() { assertEquals(1, PlacesWidget.fits(60)); assertEquals(2, PlacesWidget.fits(130)); assertEquals(4, PlacesWidget.fits(400)) }
    @Test fun guessedDrivesGrowWithTheDistance() { val g = listOf(1e3, 9e3, 11e3, 39e3, 100e3).map { TravelTime.guess(it) }; assertTrue(g.all { it > 0 }); assertTrue(g.last() in 5000.0..7000.0) }
}
