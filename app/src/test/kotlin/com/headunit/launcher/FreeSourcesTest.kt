package com.headunit.launcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Official warnings, rest areas, sights and water levels. */
class FreeSourcesTest {
    private fun warn(id: String, sev: String, type: String, title: String) = """{"id":"$id","version":2,"startDate":"2026-12-25T08:00:00+01:00","expiresDate":"2026-12-26T08:00:00+01:00","severity":"$sev","type":"$type","i18nTitle":{"de":"$title","en":"Flood"}}"""

    @Test fun onlyWarningsThatMatter() {
        val l = CivilWarnings.parseList("[" + listOf(warn("a", "Moderate", "Update", "Hochwasserwarnung"), warn("b", "Minor", "Alert", "Trinkwasser"), warn("c", "Unknown", "Alert", "Vorwarnung"),
            warn("d", "Severe", "Cancel", "Entwarnung"), warn("e", "Severe", "Update", "Entwarnung: Brand"), warn("f", "Extreme", "Alert", "Gefahrstoff")).joinToString(",") + "]", "de")
        assertEquals(listOf("a", "f"), l.map { it.id }); assertEquals(listOf(2, 4), l.map { it.level }); assertTrue(l[0].until > l[0].from)
    }

    @Test fun theWayThroughAnArea() {
        val o = CivilWarnings.parseOutlines("""{"features":[{"geometry":{"type":"Polygon","coordinates":[[[11.0,48.0],[11.02,48.0],[11.02,48.1],[11.0,48.1],[11.0,48.0]]]}},{"geometry":{"type":"MultiPolygon","coordinates":[[[[12,48],[13,48],[13,49],[12,48]]]]}}]}""")
        assertEquals(2, o.size)
        // (a narrow strip between two points of the way)
        assertTrue(CivilWarnings.hits(listOf(LL(48.05, 10.98), LL(48.05, 11.04)), o[0])); assertFalse(CivilWarnings.hits(listOf(LL(48.2, 10.98), LL(48.2, 11.04)), o[0]))
        val (what, _) = WeatherWarning("civil-x", "Großbrand", 3, "", 0L, 0L, civil = true).text(0L); assertEquals("Großbrand", what)
    }

    /** 40 km straight to the north. */
    private val route = (0..400).map { LL(50.0 + it * 0.0009, 9.0) }.let { p -> val cum = DoubleArray(p.size); for (i in 1 until p.size) cum[i] = cum[i - 1] + Geo.dist(p[i - 1], p[i]); Route(p, cum, emptyList(), cum.last(), 1200.0, 0.0) }
    private fun area(name: String, lat: Double, lon: Double, icon: String, lorries: Int) = """{"subtitle":"$name","isBlocked":"false","coordinate":{"lat":$lat,"long":$lon},"description":["PKW Stellplätze: 75","LKW Stellplätze: $lorries"],"lorryParkingFeatureIcons":[{"description":"$icon"},{"description":"Toilette vorhanden"}]}"""

    @Test fun restAreasOnOurSide() {
        val l = RestAreas.parse("""{"parking_lorry":[${area("Ost", 50.1, 9.0014, "Raststätte/Restaurant", 42)},${area("West", 50.1, 8.9986, "Raststätte/Restaurant", 40)},${area("Parkplatz", 50.2, 9.001, "Mülleimer", 0)}]}""")
        assertEquals(listOf("Ost", "West", "Parkplatz"), l.map { it.name }); assertEquals("75 ${Lang.t("Pkw", "cars")} · 42 ${Lang.t("Lkw", "lorries")} · WC · Restaurant", l[0].text())
        fun names(full: Boolean, lorry: Boolean) = RestAreas.merge(emptyList(), l, route, 0.0, 120_000.0, full, lorry).map { it.place.name }
        assertEquals(listOf("Ost", "Parkplatz"), names(false, false)); assertEquals(listOf("Ost"), names(true, false)); assertEquals(listOf("Ost"), names(false, true))
        // (one that was found already is told more about, not listed twice)
        val m = RestAreas.merge(listOf(Nearby(Place("Raststätte Ost", "", LL(50.1005, 9.0014)), 11_000.0, "open 24 h")), l, route, 0.0, 120_000.0, true, false)
        assertEquals(1, m.size); assertTrue(m[0].extra.startsWith("open 24 h · 75"))
        assertTrue(RestAreas.merge(emptyList(), l, route, 30_000.0, 120_000.0, false, false).isEmpty())
    }

    @Test fun sightsByHowMuchIsWritten() {
        fun page(t: String, type: String, len: Int) = """{"title":"$t","length":$len,"description":"Schloss in Bayern","coordinates":[{"lat":47.5576,"lon":10.7498,"type":"$type"}]}"""
        val l = Sights.parse("""{"query":{"pages":[${page("Hütte", "landmark", 900)},${page("Schwangau", "city", 90000)},${page("Schloss Neuschwanstein (Schwangau)", "landmark", 80000)}]}}""", LL(47.55, 10.75), 1)
        assertEquals("Schloss Neuschwanstein", l.single().place.name); assertEquals("Schloss in Bayern", l.single().extra)
        fun plain(t: String, d: String) = """{"title":"$t","length":5000,"description":"$d","coordinates":[{"lat":47.5,"lon":10.7}]}"""
        val names = Sights.parse("""{"query":{"pages":[${plain("Reutte", "Town in Tyrol, western Austria")},${plain("Halblech", "Gemeinde in Deutschland")},${plain("Plansee SE", "Austrian metals manufacturer")},${plain("Reutte Friary", "Building in Tirol")},${plain("Stadtschloss", "Stadtschloss in Fulda")}]}}""", LL(47.5, 10.7), 9).map { it.place.name }
        assertEquals(listOf("Reutte Friary", "Stadtschloss"), names)
        assertTrue(Sights.parse("{}", LL(0.0, 0.0), 5).isEmpty()); assertTrue(runCatching { Sights.parse("""{"error":{"code":"busy"}}""", LL(0.0, 0.0), 5) }.isFailure)
        assertEquals(listOf("de", "es", "zh", "no"), listOf("de", "esmx", "zhhk", "nb").map { Sights.wiki(it) })
    }

    @Test fun waterLevels() {
        val g = WaterLevels.parseGauges("""[{"uuid":"u","shortname":"FRANKFURT OSTHAFEN","longitude":8.7,"latitude":50.1,"water":{"longname":"MAIN"}},{"uuid":"x","shortname":"OHNE"}]""").single()
        assertEquals("Frankfurt Osthafen", g.name); assertEquals("Main", g.river)
        val body = """[{"timestamp":"2026-12-25T10:00:00+01:00","value":230.0},{"timestamp":"2026-12-25T12:00:00+01:00","value":237.0}]"""
        val now = java.time.OffsetDateTime.parse("2026-12-25T12:30:00+01:00").toInstant().toEpochMilli()
        assertEquals(237.0 to 7.0, WaterLevels.level(body, now)); assertNull(WaterLevels.level(body, now + 86_400_000L)); assertNull(WaterLevels.level("[]", now))
        assertTrue(WaterLevels.text(g, 237.0, 7.0).contains(Lang.t("steigt", "rising")))
    }
}
