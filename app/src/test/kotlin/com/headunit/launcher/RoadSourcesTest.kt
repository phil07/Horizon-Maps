package com.headunit.launcher

import java.time.LocalDateTime
import java.time.ZoneId
import org.junit.Assert.*
import org.junit.Test

class RoadSourcesTest {
    private fun t(s: String) = LocalDateTime.parse(s).atZone(ZoneId.of("Europe/Berlin")).toInstant().toEpochMilli()
    private fun on(at: String, vararg desc: String) = Autobahn.times(desc.toList()).now(t(at))

    @Test fun roadNames() {
        assertEquals("A3", Autobahn.roadOf("A 3")); assertEquals("A3", Autobahn.roadOf("A3; E 35")); assertEquals("A3", Autobahn.roadOf("Kölner Ring (A 3)"))
        assertNull(Autobahn.roadOf("B 3")); assertNull(Autobahn.roadOf("BA3")); assertNull(Autobahn.roadOf("Allee 3"))
    }

    @Test fun whenRoadworksApply() {
        val night = "23.12.26 von 22:00 bis 05:00 Uhr"
        assertTrue(on("2026-12-24T03:00", night)); assertFalse(on("2026-12-23T12:00", night))
        val span = "04.01.27 21:00 Uhr bis zum 05.01.27 24:00 Uhr."
        assertTrue(on("2027-01-05T23:30", span)); assertFalse(on("2027-01-04T20:00", span))
        val every = arrayOf("Jeden Freitag und Samstag zwischen dem 11.12.26 und dem 02.01.27 von 08:00 bis 16:00 Uhr.", "Die Baustelle gilt nicht an folgenden Tagen:", "24.12.26, 25.12.26", "")
        assertTrue(on("2026-12-19T10:00", *every)); assertFalse("a Sunday", on("2026-12-20T10:00", *every)); assertFalse("left out", on("2026-12-25T10:00", *every))
        assertTrue(on("2026-12-20T10:00", "Beginn: 01.12.26 um 00:00 Uhr", "Ende: 09.01.30 um 20:00 Uhr", "(Ende der Gesamtmaßnahme: 09.01.30)"))
        assertTrue("no times", on("2026-12-20T10:00", "Länge: 1.11 km"))
        assertFalse("times nobody understands", on("2026-12-20T10:00", "23.12.26 ab etwa 9:00"))
    }

    private fun entry(type: String, more: String = "", desc: String = "") =
        """{"identifier":"x","display_type":"$type","future":false,"title":"A3 | Nord - Süd","coordinate":{"lat":50.0,"long":8.0},"description":["$desc"],"geometry":{"type":"LineString","coordinates":[[8.0,50.0],[8.0,50.01],[8.0,50.02]]}$more}"""
    private fun parse(service: String, e: String) = Autobahn.parse("""{"$service":[$e]}""", service)

    @Test fun onlyRealClosuresCloseTheMotorway() {
        assertEquals("roadClosed", parse("closure", entry("CLOSURE")).single().cat)
        assertEquals("roadClosed", parse("warning", entry("CLOSURE", desc = "- Vollsperrung")).single().cat)
        assertTrue("a closed exit", parse("closure", entry("CLOSURE_ENTRY_EXIT")).isEmpty())
        assertTrue("planned", parse("closure", entry("CLOSURE").replace("\"future\":false", "\"future\":true")).isEmpty())
    }

    @Test fun warnings() {
        val jam = parse("warning", entry("WARNING", ""","abnormalTrafficType":"QUEUING_TRAFFIC","delayTimeValue":"22"""")).single()
        assertEquals("jam", jam.cat); assertEquals(1320, jam.delaySec)
        assertEquals("wrongway", parse("warning", entry("WARNING", desc = "- Falschfahrer")).single().cat)
        assertEquals("danger", parse("warning", entry("WARNING", desc = "- Fahrbahnschäden")).single().cat)
    }

    @Test fun limitAtRoadworks() {
        val named = parse("roadworks", entry("ROADWORKS", desc = "Max. 60 km/h")); val plain = parse("roadworks", entry("ROADWORKS"))
        val inside = LL(50.005, 8.0001); val before = LL(49.992, 8.0)
        assertEquals(60 / 3.6 to true, Autobahn.limitAt(named, inside, 0.0, 0))
        assertEquals(80 / 3.6 to false, Autobahn.limitAt(plain, inside, 0.0, 0))
        assertEquals(100 / 3.6 to false, Autobahn.limitAt(plain, before, 0.0, 0))
        assertNull("the other way", Autobahn.limitAt(plain, inside, 180.0, 0))
        assertNull("past them", Autobahn.limitAt(plain, LL(50.03, 8.0), 0.0, 0))
    }

    @Test fun officialReportsAreNotSaidTwice() {
        fun i(id: String, cat: String, lat: Double) = Incident(id, cat, "", 0, listOf(LL(lat, 8.0)))
        val tomtom = listOf(i("1", "roadWorks", 50.0))
        assertTrue(RoadFeed.withoutDuplicates(listOf(i("ab-1", "roadWorks", 50.01)), tomtom).isEmpty())
        assertEquals(2, RoadFeed.withoutDuplicates(listOf(i("ab-2", "roadWorks", 50.02), i("ab-3", "accident", 50.01)), tomtom).size)
        assertTrue(RoadFeed.quiet(i("ab-1", "roadWorks", 50.0))); assertFalse(RoadFeed.quiet(i("ab-1", "roadClosed", 50.0))); assertFalse(RoadFeed.quiet(tomtom[0]))
    }

    @Test fun dutchKinds() {
        assertEquals("roadClosed", NdwIncidents.kind("RoadOrCarriagewayOrLaneManagement", "carriagewayClosures", "", ""))
        assertNull(NdwIncidents.kind("RoadOrCarriagewayOrLaneManagement", "hardShoulderRunningInOperation", "", ""))
        assertNull(NdwIncidents.kind("SpeedManagement", "", "", "")); assertEquals("jam", NdwIncidents.kind("AbnormalTraffic", "", "", ""))
    }

    // ---- weather ----

    @Test fun dwd() {
        val w = WeatherSources.parseDwd("""{"features":[{"properties":{"IDENTIFIER":"1","EVENT":"STARKES GLATTEIS","SEVERITY":"Severe","ONSET":"2026-12-22T21:00:00Z","EXPIRES":"2026-12-23T09:00:00Z","AREADESC":"Kreis Kassel"},"bbox":[51,9,52,10]},{"properties":{"SEVERITY":"Minor"}}]}""").single()
        assertEquals("Starkes Glatteis", w.event); assertEquals(3, w.level); assertEquals(9.0, w.box!![1], 0.0)
        val h = 3_600_000L
        assertTrue(w.current(w.onset - h / 2, h)); assertFalse(w.current(w.onset - 2 * h, h)); assertFalse(w.current(w.expires + 1, h))
        assertTrue(w.text(w.onset + h).toString().contains("Kreis Kassel"))
    }

    @Test fun austriaFromOrange() {
        fun b(level: Int) = """{"properties":{"location":{"properties":{"name":"Innsbruck"}},"warnings":[{"properties":{"warnid":4905,"rawinfo":{"wtype":2,"wlevel":$level,"start":"1798110000","end":"1798196400"}}}]}}"""
        assertTrue(WeatherSources.parseGeoSphere(b(1)).isEmpty())
        val w = WeatherSources.parseGeoSphere(b(2)).single(); assertEquals("Innsbruck", w.area); assertEquals(1798110000_000L, w.onset)
    }

    @Test fun meteoAlarmOncePerWarningAndOnlyWithAnOutline() {
        fun info(l: String, area: String) = """{"language":"$l","event":"e-$l","severity":"Severe","area":[$area]}"""
        val square = """{"areaDesc":"Bern","polygon":["46,7 46,8 47,8 47,7 46,7"]}"""
        val body = """{"warnings":[{"alert":{"identifier":"a","info":[${info("en", square)},${info("de", square)}]}},{"alert":{"identifier":"b","info":[${info("en", """{"areaDesc":"x"}""")}]}},{"alert":{"identifier":"c"}}]}"""
        val (w, o) = WeatherSources.parseMeteoAlarm(body, "de").single()
        assertEquals("e-de", w.event); assertTrue(WeatherSources.inside(LL(46.5, 7.5), o[0])); assertFalse(WeatherSources.inside(LL(46.5, 8.5), o[0]))
    }

    // ---- speed limits ----

    private fun osm(kmh: Int, estimated: Boolean = false, none: Boolean = false, idle: List<Double> = emptyList()) =
        Overpass.Limit(if (none) -1.0 else kmh / 3.6, estimated, noLimit = none, major = true, idle = idle)
    private fun win(h: LimitLookup.Heard) = SpeedVote.decide(LimitLookup.votes(h, 0))?.ms?.let { if (it < 0) 0 else Math.round(it * 3.6).toInt() }

    @Test fun theVote() {
        assertEquals("the route's own limit stands against OpenStreetMap alone", 100, win(LimitLookup.Heard(osm(120), route = 100 / 3.6)))
        assertEquals("but not against two", 120, win(LimitLookup.Heard(osm(120), route = 100 / 3.6, here = 120 / 3.6)))
        assertEquals("Mapbox saying what OpenStreetMap says isn't a second source", 100, win(LimitLookup.Heard(osm(120), mapbox = 120 / 3.6, tomtom = 100 / 3.6)))
        assertEquals("no limit, whatever TomTom has left over", 0, win(LimitLookup.Heard(osm(0, none = true), tomtom = 120 / 3.6)))
        assertEquals("a limit for the night isn't today's", 50, win(LimitLookup.Heard(osm(50, idle = listOf(30 / 3.6)), here = 30 / 3.6)))
        assertEquals("roadworks", 80, win(LimitLookup.Heard(osm(0, none = true), route = 130 / 3.6, here = -1.0, roadworks = 80 / 3.6 to false)))
        assertEquals("a lower one stays", 60, win(LimitLookup.Heard(osm(60), here = 60 / 3.6, roadworks = 80 / 3.6 to false)))
        assertNull(win(LimitLookup.Heard(null)))
    }

    @Test fun here() {
        fun b(link: Int, from: String, to: String) = """{"RouteLinks":[{"linkId":$link,"attributes":{"SPEED_LIMITS_FC1":[{"FROM_REF_SPEED_LIMIT":"$from","TO_REF_SPEED_LIMIT":"$to"}]}}],"TracePoints":[{"linkIdMatched":$link}]}"""
        assertEquals(80 / 3.6, HereLimits.parse(b(5, "80", "0"))!!, 1e-9); assertEquals(50 / 3.6, HereLimits.parse(b(-5, "80", "50"))!!, 1e-9)
        assertEquals(-1.0, HereLimits.parse(b(5, "999", "0"))!!, 0.0); assertNull(HereLimits.parse(b(5, "998", "0")))
    }

    @Test fun photoSigns() {
        assertEquals(50 / 3.6, MapillarySigns.limitOf("regulatory--maximum-speed-limit-50--g1", false)!!, 1e-9); assertNull(MapillarySigns.limitOf("regulatory--minimum-speed-limit-50--g1", false))
        val s = MapillarySigns.parse("""{"data":[{"object_value":"regulatory--maximum-speed-limit-70--g1","geometry":{"coordinates":[8.0001,50.0]},"aligned_direction":180.0,"last_seen_at":"2026-01-01T00:00:00+0000"}]}""", false)
        assertEquals(t("2026-01-01T01:00"), s[0].seenAt)
        assertNotNull(MapillarySigns.passed(s, LL(50.001, 8.0), 0.0)); assertNull("still ahead", MapillarySigns.passed(s, LL(49.999, 8.0), 0.0)); assertNull("for the others", MapillarySigns.passed(s, LL(49.999, 8.0), 180.0))
    }

    @Test fun dutchLimits() {
        fun f(kmh: Int, lon: Double, hours: String = "null,\"eindtijd\":null") = """{"properties":{"omschr":$kmh,"begintijd":$hours},"geometry":{"type":"MultiLineString","coordinates":[[[$lon,52.0],[$lon,52.01]]]}}"""
        val parts = RwsLimits.parse("""{"features":[${f(100, 5.0)},${f(80, 5.0005)},${f(130, 5.0, "\"19:00\",\"eindtijd\":\"06:00\"")}]}""")
        val p = LL(52.005, 5.00005)
        assertEquals(100 / 3.6, RwsLimits.at(parts, p, 180.0, 12)!!, 1e-9); assertEquals(130 / 3.6, RwsLimits.at(parts, p, 0.0, 23)!!, 1e-9)
        assertNull("a road crossing", RwsLimits.at(parts, p, 90.0, 12)); assertNull("too far off", RwsLimits.at(parts, LL(52.005, 5.002), 0.0, 12))
    }

    @Test fun limitsInOpenStreetMap() {
        fun at(tags: String, country: String = "DE") = Overpass.matchLimit(listOf(Overpass.Way(1, org.json.JSONObject(tags), listOf(LL(50.0, 8.0), LL(50.01, 8.0)))), LL(50.005, 8.0), 0.0, country)!!
        assertTrue(at("""{"highway":"motorway","maxspeed":"none"}""").noLimit)
        assertFalse(at("""{"highway":"motorway","maxspeed":"signals"}""").noLimit)
        val day = at("""{"highway":"primary","maxspeed":"50","maxspeed:conditional":"30 @ (00:00-24:00)"}""")
        assertTrue(day.timed); assertEquals(30 / 3.6, day.ms, 1e-9)
        val lorry = at("""{"highway":"primary","maxspeed":"100","maxspeed:conditional":"60 @ (weight>7.5)"}"""); assertFalse(lorry.timed); assertEquals(100 / 3.6, lorry.ms, 1e-9)
    }
}
