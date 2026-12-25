package com.headunit.launcher

import java.util.Calendar
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.kxml2.io.KXmlParser
import org.xmlpull.v1.XmlPullParser

/** The sources added in December 2026, each read from a piece of its real file (25 December 2026). */
class NewSourcesTest {
    private fun file(name: String) = javaClass.getResourceAsStream("/datex/$name")!!
    private fun xml(name: String) = KXmlParser().apply { setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, true); setInput(file(name), null) }
    private val now = Datex.time("2026-12-25T14:15:00Z")
    private fun route(vararg p: LL): Route {
        val pts = p.toList(); val cum = DoubleArray(pts.size); for (i in 1 until pts.size) cum[i] = cum[i - 1] + Geo.dist(pts[i - 1], pts[i])
        return Route(pts, cum, emptyList(), cum.last(), 600.0, 0.0)
    }

    @Test fun roadworksOfBadenWuerttemberg() {
        val rows = BwRoads.table(xml("bw_roadworks.xml"), now).mapNotNull { BwRoads.row(it) }
        val works = rows.first { it.first.cat == "roadWorks" }
        assertEquals("B31a", works.first.road); assertEquals(3, works.first.pts.size); assertEquals(48.002535, works.first.pts[0].lat, 1e-5)
        assertTrue(works.second <= now && works.third > now)
        // (closed: said once, not as roadworks too)
        val shut = rows.filter { it.first.id.contains("125439718-gegen") }
        assertTrue(shut.isNotEmpty() && shut.all { it.first.cat == "roadClosed" && it.first.pts.size > 3 })
        assertTrue(RoadFeed.official(works.first)); assertTrue(RoadFeed.quiet(works.first)); assertFalse(RoadFeed.quiet(shut[0].first))
    }

    @Test fun whatIsHappeningInBadenWuerttemberg() {
        val l = BwRoads.incidents(xml("bw_incidents.xml"), now)
        assertEquals("accident", l.single { "Schwetzingen" in it.text }.cat); assertEquals("A6", l.single { "Schwetzingen" in it.text }.road)
        assertEquals("jam", l.single { "stockender" in it.text }.cat)
        assertTrue(l.filter { "L1192" in it.text }.let { x -> x.isNotEmpty() && x.all { it.cat == "breakdown" } })
        // a closed slip road is no closed road, and what is over isn't shown
        assertTrue(l.filter { "Einfahrt gesperrt" in it.text }.let { x -> x.isNotEmpty() && x.all { it.cat == "laneClosed" } })
        assertTrue(l.none { "normalisiert" in it.text })
    }

    @Test fun flandersInTheWorldsCoordinates() {
        val p = FlandersRoads.lambert72(104337.69, 199324.84)
        assertEquals(51.1022192, p.lat, 2e-5); assertEquals(3.7168295, p.lon, 2e-5)
        val l = FlandersRoads.incidents(xml("flanders.xml"), now)
        assertTrue(l.any { it.cat == "roadClosed" }); assertTrue(l.any { it.cat == "laneClosed" })
        // (three records of one place: the one that matters most)
        assertTrue(l.none { it.cat == "roadWorks" })
        assertEquals(50.69, l.single { it.cat == "danger" }.pts[0].lat, 0.01)
        assertTrue(l.all { i -> i.pts.all { it.lat in 50.6..51.6 && it.lon in 2.5..6.0 } })
    }

    @Test fun bridgeOpenAsYouGetThere() {
        val all = BridgeWatch.parse(xml("bridges.xml"), Datex.time("2026-12-26T08:00:00Z"))
        val from = Datex.time("2026-12-26T10:36:00Z")
        assertTrue(all.any { it.from == from })
        val on = BridgeWatch.place(route(LL(52.80, 4.7387), LL(52.83, 4.7387)), all, from - 600_000L).first { it.from == from }
        assertEquals(1435.0, on.off, 40.0)
        assertTrue(BridgeWatch.hit(on, from + 60_000L)); assertFalse(BridgeWatch.hit(on, from - 5 * 60_000L)); assertFalse(BridgeWatch.hit(on, on.to + 1000L))
        assertTrue(BridgeWatch.place(route(LL(52.80, 4.75), LL(52.83, 4.75)), all, from).isEmpty())
    }

    @Test fun schoolHolidays() {
        val days = """[{"nationwide":false,"subdivisions":[{"code":"DE-MV"}],"groups":[{"code":"DE-MV-BBS"}]},{"nationwide":false,"subdivisions":[{"code":"DE-BY"}]}]"""
        assertTrue(SchoolHolidays.on(days, "DE-BY")); assertFalse(SchoolHolidays.on(days, "DE-MV")); assertFalse(SchoolHolidays.on(days, null))
        assertTrue(SchoolHolidays.on("""[{"nationwide":true}]""", null)); assertFalse(SchoolHolidays.on("[]", "DE-BY"))
        assertEquals("DE-BY", SchoolHolidays.code("""[{"code":"DE-BE","name":[{"language":"DE","text":"Berlin"}]},{"code":"DE-BY","name":[{"language":"DE","text":"Bayern"}]}]""", "Bayern"))
        val monday8 = Calendar.getInstance().apply { set(2026, Calendar.NOVEMBER, 2, 8, 30, 0) }
        assertTrue(RouteExtras.schoolTime(monday8.timeInMillis, holidays = false)); assertFalse(RouteExtras.schoolTime(monday8.timeInMillis, holidays = true))
        for (c in listOf("30 @ (Mo-Fr 07:00-17:00; SH off)", "30 @ (Mo-Fr 07:00-17:00; PH,SH off)")) {
            assertNotNull(ConditionalLimit.at(c, "DE", monday8, holidays = false)); assertNull(ConditionalLimit.at(c, "DE", monday8, holidays = true))
        }
        assertNotNull(ConditionalLimit.at("30 @ (Mo-Fr 07:00-17:00)", "DE", monday8, holidays = true)); assertNotNull(ConditionalLimit.at("30 @ (Mo-Fr 07:00-17:00; PH off)", "DE", monday8, holidays = true))
    }

    @Test fun blackSpotsStraightAhead() {
        val rows = listOf("50.00200\t8.00000\t4\t9\t0", "50.00200\t8.00200\t6\t9\t0", "49.99800\t8.00000\t6\t9\t0", "50.00250\t8.00000\t2\t5\t2", "broken").mapNotNull { AccidentSpots.row(it) }
        val g = AccidentSpots.grid(rows.asSequence()); val here = LL(50.0, 8.0)
        assertEquals(listOf(4), AccidentSpots.ahead(AccidentSpots.near(g, here), here, 0.0, bike = false).map { it.serious })
        assertEquals(listOf(4, 2), AccidentSpots.ahead(AccidentSpots.near(g, here), here, 0.0, bike = true).map { it.serious })
        assertTrue(AccidentSpots.ahead(AccidentSpots.near(g, here), here, 90.0, bike = false).isEmpty())
    }

    @Test fun webcamsOfTheBrenner() {
        val cams = RouteWebcams.parse(file("a22.json").reader().readText())
        assertEquals(3, cams.size); assertEquals("Brennero", cams[0].towards)
        val c = cams[0].pos
        assertEquals(1, RouteWebcams.along(route(LL(c.lat - 0.01, c.lon), LL(c.lat + 0.01, c.lon)), cams).size)
    }
}
