package com.headunit.launcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneId
import java.util.Locale
import java.util.TimeZone

/** The card for a roadworks or closure sign tapped on the map. */
class SignCardTest {
    private val zone = "Europe/London"
    private fun at(t: String) = LocalDateTime.parse(t).atZone(ZoneId.of(zone)).toEpochSecond()
    private fun until(to: Long, now: String = "2026-12-30T14:00", hm: String = "HH:mm") =
        SignWords.until(to, at(now) * 1000, hm, Locale.UK, "d MMM", "d MMM yyyy", TimeZone.getTimeZone(zone))

    @Test fun `near ends have a time and later ones a date`() {
        assertEquals("Until 18:00 today", until(at("2026-12-30T18:00")))
        assertEquals("Until 06:00 tomorrow", until(at("2026-12-31T06:00")))
        assertEquals("Until Sunday, 18:00", until(at("2027-01-03T18:00")))
        // (a week from now has the same name as today, so it is a date)
        assertEquals("Until 6 Jan", until(at("2027-01-06T18:00")))
        assertEquals("Until 18 Jan", until(at("2027-01-18T18:00")))
        assertEquals("Until 18 Jan 2028", until(at("2028-01-18T18:00")))
    }
    @Test fun `one that ends at midnight has the day before as its last`() = assertEquals("Until 17 Jan", until(at("2027-01-18T00:00")))
    @Test fun `the clocks changing doesn't move the day`() {
        assertEquals("Until 01:30 tomorrow", until(at("2027-03-29T01:30"), "2027-03-28T00:10"))
        assertEquals("Until 23:30 today", until(at("2027-10-31T23:30"), "2027-10-31T00:10"))
    }
    @Test fun `no line when the end isn't known, is over or is a made-up date`() {
        assertEquals("", until(0)); assertEquals("", until(at("2026-12-30T13:00"))); assertEquals("", until(at("2099-12-31T00:00"))); assertEquals("", until(Long.MAX_VALUE / 1000))
    }
    @Test fun `the length is from end to end, in pieces and both ways too`() {
        val a = LL(51.0, -1.0); val b = LL(51.003, -1.0); val c = LL(51.006, -1.0)
        for (l in listOf(listOf(a, b, c), listOf(b, c, a, b), listOf(b, a, c, b, a, b, b, c))) assertEquals(Geo.dist(a, c), SignWords.span(l), 1.0)
        assertEquals(0.0, SignWords.span(emptyList()), 0.0); assertEquals(0.0, SignWords.span(listOf(a)), 0.0)
    }
    @Test fun `TomTom's end, length and places come with it`() {
        fun one(cat: String, mag: String, end: String) = """{"type":"Feature","geometry":{"type":"LineString","coordinates":[[4.0,52.0],[4.0,52.001]]},"properties":{"id":"a","iconCategory":"$cat","magnitudeOfDelay":"$mag","endTime":$end,
            "lengthInMeters":238.5,"from":"Paleisstraat","to":"Rosmarijnsteeg","roadNumbers":["S100"],"events":[{"description":"Closed"}]}}"""
        val (x, y) = TomTomRest.readIncidents("""{"incidents":[${one("roadClosed", "undefined", "\"2027-04-30T22:00:00Z\"")},${one("jam", "major", "null")}]}""")
        assertEquals("roadClosed", x.cat); assertEquals(LocalDateTime.parse("2027-04-30T22:00").toEpochSecond(java.time.ZoneOffset.UTC), x.until); assertEquals(238.5, x.long, 0.0); assertEquals(0, x.mag)
        assertEquals("S100 · Paleisstraat – Rosmarijnsteeg", SignWords.note(x, "Road closed"))
        assertEquals(0L, y.until); assertEquals(3, y.mag)
    }
    @Test fun `the road and the title aren't said twice`() {
        fun note(text: String, road: String) = SignWords.note(Incident("x", "roadWorks", text, 0, listOf(LL(50.0, 8.0)), road = road), "Roadworks")
        assertEquals("A3 | Nord - Süd", note("A3 | Nord - Süd", "A 3")); assertEquals("B 27", note("roadworks", "B 27")); assertEquals("", note("", "")); assertEquals("", note("Roadworks", " "))
    }
    @Test fun `the Autobahn's end is that of the time it is in`() {
        val b = ZoneId.of("Europe/Berlin")
        fun sec(s: String) = LocalDateTime.parse(s).atZone(b).toEpochSecond()
        fun end(at: String, vararg desc: String) = Autobahn.times(desc.toList()).until(sec(at) * 1000)
        assertEquals(sec("2027-01-05T05:00"), end("2027-01-04T23:00", "04.01.27 von 21:00 bis 05:00 Uhr", "05.01.27 von 21:00 bis 05:00 Uhr"))
        assertEquals("day after day without a gap", sec("2027-01-09T00:00"), end("2027-01-05T12:00", "Jeden Tag zwischen dem 04.01.27 und dem 08.01.27 von 00:00 bis 24:00 Uhr."))
        assertEquals(sec("2030-01-09T20:00"), end("2026-12-20T10:00", "Beginn: 01.12.26 um 00:00 Uhr", "Ende: 09.01.30 um 20:00 Uhr"))
        assertEquals("only its start", 0L, end("2026-12-20T10:00", "Beginn: 01.12.26 um 00:00 Uhr")); assertEquals("no times", 0L, end("2026-12-20T10:00", "Länge: 1.11 km"))
    }
    @Test fun `a record's end is that of the period it is in`() {
        val now = java.time.Instant.parse("2027-01-05T01:00:00Z").toEpochMilli()
        val r = Datex.Rec("ConstructionWorks", "1").apply { add("overallEndTime", "2027-03-01T00:00:00Z") }
        assertEquals(java.time.Instant.parse("2027-03-01T00:00:00Z").epochSecond, r.until(now))
        r.add("startOfPeriod", "2027-01-04T21:00:00Z"); r.add("endOfPeriod", "2027-01-05T04:00:00Z")
        assertEquals(java.time.Instant.parse("2027-01-05T04:00:00Z").epochSecond, r.until(now))
        assertEquals(0L, Datex.Rec("ConstructionWorks", "2").until(now))
    }
    @Test fun `both ways of a road keep the end`() {
        val e = RoadEvents.Event(Incident("hz-1", "roadClosed", "", 0, listOf(LL(50.0, 8.0), LL(50.01, 8.0)), until = 77, long = 900.0), both = true, small = false)
        assertEquals(listOf(77L, 77L), RoadEvents.pick(listOf(e), 7.0, 49.0, 9.0, 51.0, true).map { it.until })
    }
    @Test fun `its words are in every language`() {
        for (c in L.auditSnapshot().keys - "en") { val r = I18nSignCard.rows(c); assertEquals(c, 4, r.size); assertTrue(c, r.all { "{0}" in it.second && it.second != it.first }) }
    }
}
