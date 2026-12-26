package com.headunit.launcher

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/** The toll estimate against prices the operators publish (driveplaza.com, jb-honshi.co.jp, December 2026). */
class AsiaTollsTest {
    private val weight = Vehicle.weightT10
    @After fun back() { Vehicle.motorbike = false; Vehicle.lorry = false; Vehicle.trailer = false; Vehicle.weightT10 = weight }

    private val day = LocalDate.of(2026, 12, 26)
    private val list = TollPrices.Prices(java.io.File("src/main/assets/tolls.json").readText())
    private val jp = list.distance("JP", day)!!; private val tw = list.distance("TW", day)!!

    /** A straight road east from [a], [km] long, with [parts] as (from km, to km, name). */
    private fun road(a: LL, km: Double, vararg parts: Triple<Double, Double, String>): Route {
        val n = 400; val dLon = km * 1000.0 / Geo.dist(a, LL(a.lat, a.lon + 0.01)) * 0.01
        val pts = (0..n).map { LL(a.lat, a.lon + dLon * it / n) }; val cum = DoubleArray(n + 1) { km * 1000.0 * it / n }
        return Route(pts, cum, emptyList(), km * 1000.0, 3600.0, 0.0).also { it.tollParts = parts.map { (f, t, s) -> TollPart(f * 1000, t * 1000, s) } }
    }
    private fun yen(r: Route, on: LocalDate = day) = AsiaTolls.japan(r, r.tollParts, jp, on)?.amount
    private val hokkaido = LL(43.1, 141.5); private val tokyo = LL(35.68, 139.70)

    @Test fun motorwaysCostWhatTheOperatorSays() {
        // Sapporo to Asahikawa-Takasu
        assertEquals(3380.0, yen(road(hokkaido, 126.0, Triple(0.0, 125.3, "E5 / 道央自動車道")))!!, 0.0)
        // the way off it is an ordinary road, though marked; and no toll road costs nothing
        assertEquals(3380.0, yen(road(hokkaido, 130.0, Triple(0.0, 125.3, "道央自動車道"), Triple(125.3, 129.0, "12 / 国道12号 / National Highway Route 12")))!!, 0.0)
        assertNull(yen(road(hokkaido, 10.0)))
        Vehicle.motorbike = true
        assertEquals(2740.0, yen(road(hokkaido, 126.0, Triple(0.0, 125.3, "道央自動車道")))!!, 0.0)
    }

    @Test fun cityExpresswaysHaveTheirOwnRates() {
        assertEquals(300.0, yen(road(tokyo, 3.0, Triple(0.0, 3.0, "C1 / 首都高速都心環状線")))!!, 0.0)
        assertEquals(2130.0, yen(road(tokyo, 70.0, Triple(0.0, 70.0, "首都高速湾岸線")))!!, 0.0)
        assertEquals(1950.0, yen(road(LL(34.69, 135.2), 60.0, Triple(0.0, 60.0, "阪神高速3号神戸線")))!!, 0.0)
        assertEquals(630.0, yen(road(LL(33.59, 130.3), 12.0, Triple(0.0, 12.0, "C / 福岡都市高速環状線")))!!, 0.0)
        // a slip road with no name belongs to the road before it
        assertEquals(630.0, yen(road(LL(33.59, 130.3), 12.0, Triple(0.0, 11.5, "Fukuoka Expressway Circle Route"), Triple(11.5, 12.0, "")))!!, 0.0)
        // lorries over 8 t: the older rate until the end of June 2027
        Vehicle.lorry = true; Vehicle.weightT10 = 200
        val r = road(tokyo, 70.0, Triple(0.0, 70.0, "首都高速湾岸線"))
        assertEquals(3110.0, yen(r)!!, 0.0); assertEquals(3410.0, yen(r, LocalDate.of(2027, 7, 1))!!, 0.0)
    }

    @Test fun taiwanChargesOnlyItsMainFreeways() {
        fun nt(vararg p: Triple<Double, Double, String>) = AsiaTolls.taiwan(p.map { (f, t, s) -> TollPart(f * 1000, t * 1000, s) }, tw)?.amount
        assertEquals(96.0, nt(Triple(0.0, 100.0, "1 / 國道1號"))!!, 0.0)
        assertEquals(240 + 90 - 24.0, nt(Triple(0.0, 300.0, "3 / 國道3號 / 福爾摩沙高速公路"))!!, 0.0)
        assertEquals(0.0, nt(Triple(0.0, 15.0, "國道5號"))!!, 0.0)
        // freeway 6 is free, and a road to the freeway isn't one
        assertNull(nt(Triple(0.0, 34.0, "6 / 國道6號"), Triple(34.0, 40.0, "環東大道")))
        Vehicle.lorry = true; Vehicle.weightT10 = 200
        assertEquals(120.0, nt(Triple(0.0, 100.0, "國道1號"))!!, 0.0)
    }

    @Test fun onlyInJapanAndTaiwan() {
        assertEquals("JP", AsiaTolls.country(tokyo)); assertEquals("JP", AsiaTolls.country(LL(33.59, 130.4))); assertEquals("JP", AsiaTolls.country(LL(26.2, 127.7)))
        assertEquals("TW", AsiaTolls.country(LL(25.04, 121.5)))
        for (p in listOf(LL(35.18, 129.08), LL(37.5, 127.0), LL(48.1, 11.6), LL(24.48, 118.09))) assertNull(AsiaTolls.country(p))
    }

    @Test fun aTollSectionIsCutWhereTheRoadChanges() {
        fun s(off: Double, name: String) = Step(off, "STRAIGHT", name, "")
        val l = AsiaTolls.cut(1000.0, 9000.0, listOf(s(0.0, "国道1号"), s(1000.0, "首都高速3号渋谷線"), s(5000.0, "東名高速道路"), s(9500.0, "A")))
        assertEquals(listOf("首都高速3号渋谷線", "東名高速道路"), l.map { it.names }); assertEquals(5000.0, l[1].off, 0.0); assertEquals(9000.0, l[1].end, 0.0)
        assertTrue(AsiaTolls.text(AsiaTolls.Total("JP", 7320.0)).contains("7"))
    }
}
