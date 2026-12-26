package com.headunit.launcher

import java.io.StringWriter
import java.time.ZoneId
import java.time.ZonedDateTime
import org.junit.Assert.*
import org.junit.Test

/** The official sources of single countries: warnings, car parks, Norway, New South Wales, Western Australia and Mexico. */
class CountrySourcesTest {
    private fun xml(s: String) = org.kxml2.io.KXmlParser().apply { setInput(java.io.StringReader(s)) }

    @Test fun areasAreFoundByTheirOutline() {
        val file = java.io.File("src/main/assets/warnareas.txt")
        val it = file.useLines { WarnAreas.read(it, "IT") }
        assertTrue("${it.size}", it.size in 18..22)
        assertEquals(setOf("IT007"), WarnAreas.codes(it, listOf(LL(44.41, 8.93))))                       // Genoa: Liguria
        val fr = file.useLines { WarnAreas.read(it, "FR") }
        val paris = WarnAreas.codes(fr, listOf(LL(48.8566, 2.3522)))
        assertTrue("$paris", paris.any { it.startsWith("FR0") } && paris.any { it == "FR101" })           // (the feed says NUTS3)
        assertTrue(WarnAreas.codes(fr, listOf(LL(52.5, 13.4))).isEmpty())
        val lands = file.useLines { l -> l.map { it.take(2) }.toSet() }
        for (cc in lands) assertTrue(cc, WeatherSources.covers(if (cc == "EI") "IE" else cc))
    }

    private fun entry(id: String, event: String, sev: String, code: String) = "<entry><cap:geocode><valueName>EMMA_ID</valueName><value>$code</value></cap:geocode><cap:areaDesc>Liguria</cap:areaDesc>" +
        "<cap:event>$event</cap:event><cap:expires>2026-12-27T22:59:00+00:00</cap:expires><cap:onset>2026-12-27T12:00:00+00:00</cap:onset><cap:severity>$sev</cap:severity>" +
        "<cap:message_type>Alert</cap:message_type><cap:status>Actual</cap:status><cap:identifier>$id</cap:identifier><author><name>x</name></author><title>t</title></entry>"

    @Test fun europeanWarningsCountFromOrangeOn() {
        val l = WeatherSources.parseAtom(xml("<feed xmlns=\"a\" xmlns:cap=\"c\"><title>f</title>" + entry("1", "Yellow Wind Warning", "Moderate", "IT007") + entry("2", "Orange Rain Warning", "Severe", "IT007") +
            entry("3", "Red coastal event warning", "Extreme", "IT007") + "</feed>"))
        assertEquals(1, l.size); assertEquals("IT007", l[0].code); assertEquals(3, l[0].w.level); assertEquals("Liguria", l[0].w.area)
        assertEquals(Lang.t("Starkregen", "Heavy rain"), l[0].w.event); assertTrue(l[0].w.expires > l[0].w.onset && l[0].w.onset > 0)
        assertEquals(Lang.t("Schnee und Eis", "Snow and ice"), WeatherSources.eventName("Orange Snow-ice Warning")); assertEquals(Lang.t("Hitze", "Heat"), WeatherSources.eventName("severe heat wave"))
    }

    @Test fun americanAdvisoriesAreLeftOut() {
        fun f(e: String, s: String, t: String = "Update") = """{"properties":{"id":"$e","event":"$e","severity":"$s","status":"Actual","messageType":"$t","areaDesc":"Brantley, GA; Ware, GA","onset":"2026-12-25T19:39:00-05:00","expires":"2026-12-26T01:00:00-05:00","ends":"2026-12-26T19:45:00-05:00"}}"""
        val l = WeatherSources.parseNws("""{"features":[${f("Flood Warning", "Severe")},${f("Winter Weather Advisory", "Moderate")},${f("Tornado Warning", "Extreme", "Cancel")}]}""")
        assertEquals(listOf("Flood Warning"), l.map { it.event }); assertEquals("Brantley, GA", l[0].area)
        assertEquals(java.time.Instant.parse("2026-12-27T00:45:00Z").toEpochMilli(), l[0].expires)
    }

    @Test fun canadianWarningsThatAreOverAreLeftOut() {
        fun f(t: String, st: String) = """{"properties":{"alert_code":"X$t$st","alert_type":"$t","alert_name_en":"snowfall warning","alert_name_fr":"avertissement de neige","status_en":"$st","feature_name_en":"Brant","feature_name_fr":"Brant","validity_datetime":"2026-12-25T21:45:00.000Z","event_end_datetime":"2026-12-26T02:00:00.000Z"},"geometry":{"type":"Polygon","coordinates":[[[-81,43],[-80,43],[-80,44],[-81,44],[-81,43]]]}}"""
        val l = WeatherSources.parseCanada("""{"features":[${f("warning", "active")},${f("warning", "ended")},${f("statement", "active")}]}""", "fr")
        assertEquals(1, l.size); assertEquals("Avertissement de neige", l[0].first.event); assertTrue(WeatherSources.inside(LL(43.5, -80.5), l[0].second[0]))
    }

    @Test fun carParksAbroad() {
        val lu = ParkingAbroad.luxembourg("""{"parking":[{"coords":{"latitude":49.63,"longitude":6.157},"id":20,"title":"Adenauer","total":406,"actuel":120,"ouvert":1,"complet":0,"panne":0},{"coords":{"latitude":49.6,"longitude":6.1},"id":2,"title":"Voll","total":100,"actuel":3,"ouvert":1,"complet":1,"panne":0},{"coords":{"latitude":49.6,"longitude":6.1},"id":3,"title":"Defekt","total":100,"actuel":3,"ouvert":1,"complet":0,"panne":1}]}""")
        assertEquals(listOf(120, 0, null), lu.map { it.free }); assertTrue(lu[1].full)
        val now = java.time.Instant.parse("2026-12-26T00:45:00Z").toEpochMilli()
        val ge = ParkingAbroad.ghent("""{"results":[{"name":"Vrijdagmarkt","lastupdate":"2026-12-26T01:35:04+01:00","totalcapacity":600,"availablecapacity":447,"isopennow":1,"temporaryclosed":0,"id":"https://stad.gent/x/vrijdagmarkt","location":{"lon":3.726,"lat":51.057}},{"name":"Alt","lastupdate":"2026-12-20T01:35:04+01:00","totalcapacity":600,"availablecapacity":4,"isopennow":0,"temporaryclosed":0,"id":"b","location":{"lon":3.7,"lat":51.0}}]}""", now)
        assertEquals(447, ge[0].free); assertNull(ge[1].free); assertTrue(ge[1].open)
        fun st(code: String, k: String, v: Int, t: String, cap: Int, name: String) = """{"tname":"$k","mvalue":$v,"mvalidtime":"$t","scode":"$code","sname":"$name","scoordinate":{"x":11.35,"y":46.49},"smetadata":{"capacity":$cap,"name_de":"$name","name_it":"$name"}}"""
        val bz = ParkingAbroad.southTyrol("""{"data":[${st("1", "free", 7, "2021-12-26 07:05:03.000+0000", 90, "Laurin")},${st("1", "occupied", 48, "2026-12-26 00:40:00.000+0000", 90, "Laurin")},${st("2", "free", 9999, "2026-12-26 00:40:00.000+0000", -1, "X Privato")}]}""", now)
        assertEquals(1, bz.size); assertEquals(42, bz[0].free)
        assertTrue(ParkingAbroad.covers(LL(46.49, 11.35)) && !ParkingAbroad.covers(LL(48.1, 11.6)))
    }

    private fun route(vararg p: LL): Route {
        val pts = p.toList(); val cum = DoubleArray(pts.size); for (i in 1 until pts.size) cum[i] = cum[i - 1] + Geo.dist(pts[i - 1], pts[i])
        return Route(pts, cum, emptyList(), cum.last(), cum.last() / 20.0, 0.0)
    }

    @Test fun norwaysTolls() {
        val z = ZoneId.of("Europe/Oslo")
        val t = NorwayRoads.tolls(sequenceOf("60.00000\t10.00000\tA\t38.0\t70.0\t88.0\t154.0\t06:30-08:59 14:30-16:29\t1\t60", "60.00010\t10.00000\tA\t38.0\t70.0\t88.0\t154.0\t06:30-08:59\t1\t60",
            "60.05000\t10.00000\tB\t42.0\t42.0\t90.0\t90.0\t\t1\t60", "60.10000\t10.00000\tC\t20.0\t20.0\t50.0\t50.0\t\t\t0", "60.10000\t10.01000\tnebenan\t99.0\t99.0\t99.0\t99.0\t\t\t0", "kaputt"))
        assertEquals(5, t.size)
        val r = route(LL(59.95, 10.0), LL(60.0, 10.0), LL(60.05, 10.0), LL(60.1, 10.0), LL(60.15, 10.0))
        val quiet = NorwayRoads.along(r, t, false, ZonedDateTime.of(2026, 12, 28, 12, 0, 0, 0, z))!!
        assertEquals(3, quiet.stations); assertEquals(42.0 + 20.0, quiet.kroner, 0.01)                // (A and B are one group: the dearer one)
        assertEquals(70.0 + 20.0, NorwayRoads.along(r, t, false, ZonedDateTime.of(2026, 12, 28, 7, 0, 0, 0, z))!!.kroner, 0.01)
        assertEquals(42.0 + 20.0, NorwayRoads.along(r, t, false, ZonedDateTime.of(2026, 12, 27, 7, 0, 0, 0, z))!!.kroner, 0.01)   // Sunday
        assertEquals(90.0 + 50.0, NorwayRoads.along(r, t, true, ZonedDateTime.of(2026, 12, 28, 12, 0, 0, 0, z))!!.kroner, 0.01)
        assertNull(NorwayRoads.along(route(LL(59.0, 9.0), LL(59.1, 9.0)), t, false, ZonedDateTime.now(z)))
    }

    @Test fun norwaysLimitsAndCameras() {
        val l = NorwayRoads.parseLimits("""{"objekter":[{"egenskaper":[{"id":5127,"verdi":"2010-09-20"},{"id":2021,"verdi":70}],"geometri":{"wkt":"LINESTRING Z (59.90981241 10.71626672 1.779,59.91977292 10.71647276 1.821)"}},{"egenskaper":[{"id":2021,"verdi":50}],"geometri":{"wkt":"MULTILINESTRING Z ((60 10 1, 60.1 10 1),(61 10 1, 61.1 10 1))"}}]}""")
        assertEquals(3, l.size); assertEquals(70 / 3.6, RwsLimits.at(l, LL(59.915, 10.71637), 0.0, 0)!!, 1e-9)
        val known = SpeedCams.Cams(intArrayOf(100000, 5900000, 6500000), intArrayOf(0, 1000000, 1100000), shortArrayOf(10, 20, 30), byteArrayOf(0, 1, 0))
        val more = NorwayRoads.missing(listOf(LL(59.0005, 10.0), LL(60.0, 10.5)), listOf(LL(59.0, 10.0), LL(65.0, 11.0)))
        assertEquals(listOf(LL(60.0, 10.5)), more)
        val c = SpeedCams.with(known, more)
        assertArrayEquals(intArrayOf(100000, 5900000, 6000000, 6500000), c.lat); assertArrayEquals(intArrayOf(0, 1000000, 1050000, 1100000), c.lon)
        assertArrayEquals(shortArrayOf(10, 20, -1, 30), c.dir); assertArrayEquals(byteArrayOf(0, 1, 0, 0), c.what)
    }

    @Test fun newSouthWales() {
        fun f(cat: String, shut: Boolean, line: String, extra: String = "") = """{"id":7,"geometry":{"type":"Point","coordinates":[151.0,-33.8]},"properties":{"ended":false,"mainCategory":"$cat","periods":[],"roads":[{"mainStreet":"Oxley Highway","impactedLanes":[${if (shut) "{\"extent\":\"Closed\"}" else ""}]}],"encodedPolylines":[$line]$extra}}"""
        val poly = """{"coords":"_p~iF~ps|U_ulLnnqC_mqNvxq`@"}"""
        fun one(s: String) = NswRoads.parse("""{"features":[$s]}""", 1_000_000L)
        assertEquals("accident", one(f("CRASH", false, "")).single().cat); assertTrue(one(f("OPEN TO 4WD ONLY", false, "")).isEmpty())
        one(f("FLOODING", true, poly)).single().let { assertEquals("roadClosed", it.cat); assertEquals(3, it.pts.size); assertEquals(38.5, it.pts[0].lat, 1e-9); assertEquals(-126.453, it.pts[2].lon, 1e-9) }
        assertEquals("danger", one(f("FLOODING", true, "")).single().cat)
        assertTrue(one(f("CRASH", false, "", ",\"start\":2000000")).isEmpty()); assertTrue(RoadFeed.official(one(f("SCHEDULED ROADWORK", false, "")).single()))
    }

    @Test fun fuelInWesternAustraliaAndMexico() {
        val wa = MoreFuel.fuelWatch(xml("<rss><channel><title>x</title><item><title>156.8: Petro</title><price>156.8</price><trading-name>Petro Fuels Albany</trading-name><location>CENTENNIAL PARK</location><latitude>-35.009</latitude><longitude>117.87</longitude></item><item><price>0</price><latitude>1</latitude><longitude>1</longitude></item></channel></rss>"))
        assertEquals(1, wa.size); assertEquals("Centennial Park", wa[0].sub); assertEquals(156.8, wa[0].cents, 1e-9)
        val none = "".byteInputStream(); val a = StringWriter(); val b = StringWriter()
        MoreFuel.places(none, a, xml("<places><place place_id=\"1\"><name>ESTACION HIPODROMO SA DE CV</name><cre_id>x</cre_id><location><x>-116.9</x><y>32.47</y></location></place><place place_id=\"2\"><name>B</name><location><x>0</x><y>0</y></location></place></places>"))
        MoreFuel.prices(none, b, xml("<places><place place_id=\"1\"><gas_price type=\"regular\">22.95</gas_price></place><place place_id=\"1\"><gas_price type=\"diesel\">26.5</gas_price></place><place place_id=\"2\"><gas_price type=\"regular\">2</gas_price></place></places>"))
        val m = MoreFuel.joined(a.toString().lineSequence(), b.toString().lineSequence())
        assertEquals(1, m.size); assertEquals(listOf("Estacion Hipodromo", "22.95", "", "26.5"), m[0].second.toList())
        assertEquals("$22.95", fmtFuelPrice(2295.0, EuFuel.unit("MX"))); assertEquals("Rael", MoreFuel.title("RAEL S DE RL DE CV"))
    }

    @Test fun japansWarnings() {
        val now = java.time.Instant.parse("2026-12-26T12:00:00Z").toEpochMilli()
        fun x(at: String, vararg k: Pair<String, String>) = """{"reportDatetime":"$at","warning":{"class10Items":[{"areaCode":"340020","kinds":[${k.joinToString(",") { (c, s) -> "{\"code\":\"$c\",\"status\":\"$s\"}" }},{"status":"発表警報・注意報はなし"}]}]}}"""
        // heavy snow and a danger warning for landslides; not one that has ended, an advisory, or waves
        val l = WeatherSources.parseJma("[" + x("2026-12-26T14:32:00+09:00", "06" to "継続", "05" to "解除", "12" to "発表") + "," + x("2026-12-20T14:32:00+09:00", "49" to "発表", "07" to "継続") + "]", now)
        assertEquals(listOf(3, 4), l.map { it.w.level }); assertTrue(l.all { it.code == "340020" && it.w.current(now, 1L) })
        // a file nobody renews any more
        assertTrue(WeatherSources.parseJma("[" + x("2026-05-28T10:16:00+09:00", "06" to "継続") + "]", now).isEmpty())
        val jp = java.io.File("src/main/assets/warnareas.txt").useLines { WarnAreas.read(it, "JP") }
        val tokyo = jp.single { LL(35.68, 139.76) in it }
        assertEquals("JP130010", tokyo.code); assertEquals("東京都", tokyo.also[1])
    }
}
