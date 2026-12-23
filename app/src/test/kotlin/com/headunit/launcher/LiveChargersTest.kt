package com.headunit.launcher

import org.junit.Assert.*
import org.junit.Test

class LiveChargersTest {
    private val here = LL(48.0, 9.0)

    @Test fun unitsAtOneSpotBecomeOneSite() {
        val s = ChargerSite.merge(listOf(ChargerSite(here, 22, 2, op = "A", ids = listOf("1")), ChargerSite(here, 150, 4, ids = listOf("2")))).single()
        assertEquals(150, s.kw); assertEquals("6", s.count); assertEquals("A", s.op); assertEquals(listOf("1", "2"), s.ids)
    }

    @Test fun onlyUnitsThatTellAreCounted() {
        val s = ChargerSite.merge(listOf(ChargerSite(here, 22, 6), ChargerSite(here, 150, 2, 1))).single()
        assertEquals("1/2", s.count)
    }

    @Test fun badenWuerttemberg() {
        fun point(v: String) = """{"aegiRefillPointStatus":{"status":{"value":"$v"}}}"""
        val c = LiveChargers.parseBw("""{"payload":{"aegiEnergyInfrastructureStatusPublication":{"energyInfrastructureSiteStatus":[{"energyInfrastructureStationStatus":[
            {"reference":{"idG":"1077306"},"refillPointStatus":[${listOf("available", "charging", "outOfOrder", "unknown").joinToString(",") { point(it) }}]}]}]}}}""")
        assertEquals(1, c["1077306"]!!.free); assertEquals(3, c["1077306"]!!.known)
    }

    @Test fun franceKnowsFreeTakenAndNothing() {
        val csv = "id_pdc_itinerance,etat_pdc,occupation_pdc\nA,en_service,libre\nB,en_service,occupe\nC,hors_service,libre\nD,inconnu,inconnu\nE,en_service,libre\nF,en_service,reserve\n"
        assertEquals(mapOf("A" to true, "B" to false, "C" to false, "F" to false), LiveChargers.parseFr(csv.reader(), setOf("A", "B", "C", "D", "F")))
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
