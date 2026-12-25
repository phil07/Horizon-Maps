package com.headunit.launcher

import org.junit.Assert.*
import org.junit.Test

class LiveCountsTest {
    private val here = LL(48.0, 9.0)

    @Test fun unitsAtOneSpotBecomeOneSite() {
        val s = ChargerSite.merge(listOf(ChargerSite(here, 22, 2, op = "A", ids = listOf("1")), ChargerSite(here, 150, 4, ids = listOf("2")))).single()
        assertEquals(150, s.kw); assertEquals("6", s.count); assertEquals("A", s.op); assertEquals(listOf("1", "2"), s.ids)
    }

    @Test fun onlyUnitsThatTellAreCounted() {
        val s = ChargerSite.merge(listOf(ChargerSite(here, 22, 6), ChargerSite(here, 150, 2, 1))).single()
        assertEquals("1/2", s.count)
    }

    private fun station(lat: Double, op: String, vararg states: String) = """{"coordinates":{"latitude":$lat,"longitude":9.0},"operator":{"name":"$op"},"evses":[${
        states.withIndex().joinToString(",") { (i, v) -> """{"evse_id":"$op$lat$i","status":"${v.trimStart('-')}","status_last_updated":"${if (v.startsWith("-")) "2026-02-01" else "2026-12-20"}T10:00:00Z"}""" }}]}"""

    @Test fun germanyByWhereTheyAre() {
        val now = java.time.Instant.parse("2026-12-25T10:00:00Z").toEpochMilli()
        // (states not known, taken away or untouched for months don't count, nor does the same point twice)
        val enbw = station(48.0, "ENBW", "AVAILABLE", "CHARGING", "OUTOFORDER", "UNKNOWN", "REMOVED", "-AVAILABLE")
        val l = GermanLive.parse("""{"items":[$enbw,$enbw,${station(48.0003, "Tesla, Inc.", "AVAILABLE", "AVAILABLE")},${station(48.01, "X", "UNKNOWN")}]}""", now)
        assertEquals(listOf(1 to 3, 2 to 2), l.map { it.free to it.known })
        val sites = listOf(ChargerSite(here, 300, 8, op = "EnBW mobility+ AG und Co.KG", ids = listOf("1")), ChargerSite(here, 150, 4, op = "EnBW mobility+ AG und Co.KG"),
            ChargerSite(LL(48.0003, 9.0), 250, 12, op = "Tesla Germany GmbH"), ChargerSite(LL(48.0001, 9.0), 22, 2, op = "Shell Deutschland"), ChargerSite(LL(48.02, 9.0), 22, 2, op = "ENBW"))
        assertEquals(listOf("1/3", "2/2", "2", "2"), ChargerSite.merge(LiveCounts.german(sites, GermanLive.networksOf(l))).map { it.count })
        assertSame(sites, LiveCounts.german(sites, emptyList<LiveChargers.Network>()))
    }

    @Test fun networksByTheirNames() {
        assertEquals(listOf("tesla", "stadtwerke stuttgart", "swm", "ewe", "mer germany", "e.on drive", "aral", ""),
            listOf("Tesla, Inc.", "Stadtwerke Stuttgart GmbH", "SWM Versorgungs GmbH", "DE*EWE", "Mer Germany", "E.ON Drive", "Aral pulse", "").map { GermanLive.brand(it) })
    }

    @Test fun franceKnowsFreeTakenAndNothing() {
        val csv = "id_pdc_itinerance,etat_pdc,occupation_pdc\nA,en_service,libre\nB,en_service,occupe\nC,hors_service,libre\nD,inconnu,inconnu\nE,en_service,libre\nF,en_service,reserve\n"
        assertEquals(mapOf("A" to true, "B" to false, "C" to false, "F" to false), LiveCounts.parseFr(csv.reader(), setOf("A", "B", "C", "D", "F")))
    }

    @Test fun csvWithQuotesAndLineBreaks() {
        val got = ArrayList<String>()
        Csv.read("\uFEFFa,b\r\n\"x, \"\"y\"\"\nz\",1\r\n,2".reader()) { r -> got += r("a") + "|" + r("b") + "|" + r("c") }
        assertEquals(listOf("x, \"y\"\nz|1|", "|2|"), got)
    }

    @Test fun frenchPointsOfAStationBelongTogether() {
        val csv = "nom_amenageur,nom_operateur,id_station_itinerance,id_pdc_itinerance,puissance_nominale,consolidated_longitude,consolidated_latitude\n" +
            "X,Op,S1,P1,150,2.1,48.1\nX,Op,S1,P2,300.0,2.1,48.1\nX,,S2,P3,22,2.2,48.2\n"
        val rows = ArrayList<ChargerFile.Row>()
        FrChargers.convert(csv.byteInputStream()) { rows += ChargerFile.Row.of(it.line())!! }
        val s = ChargerFile.sites(rows, 0)
        assertEquals(listOf("P1", "P2"), s[0].ids); assertEquals(300, s[0].kw); assertEquals(2, s[0].total); assertNull(s[0].free); assertEquals("X", s[1].op)
    }

    @Test fun oldCountsAreNotShown() {
        val r = listOf(ChargerFile.Row(52.0, 5.0, 11, "V", 2, 1))
        assertEquals("1/2", ChargerFile.sites(r, 60_000L).single().count)
        assertEquals("2", ChargerFile.sites(r, ChargerFile.LIVE_FOR_MS + 1).single().count)
    }

    @Test fun boxes() {
        val b = MapBox(48.0, 9.0, 49.0, 10.0)
        assertTrue(MapBox(48.2, 9.2, 48.4, 9.4) in b); assertFalse(b.grown(0.5) in b); assertTrue(b in b.grown(0.5))
        assertFalse(b.touches(MapBox(50.0, 9.0, 51.0, 10.0)))
    }
}
