package com.headunit.launcher

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PortugalTollsTest {
    private val prices = PortugalTolls.read("""{"format": 1, "updated": "2026-12-31", "points": [[1.10, 41.05, -8.5], [2.45, 41.20, -8.5, 41.20, -8.499]], "oneway": [[3.40, 41.35, -8.5, 0]]}""")!!

    /** A route along 8.5° W from [from] to [to], a point every 0.01 degrees (1.11 km). */
    private fun way(from: Double, to: Double): List<LL> { val n = Math.round(Math.abs(to - from) * 100).toInt(); return List(n + 1) { LL(from + (to - from) * it / n, -8.5) } }
    private fun metres(pts: List<LL>) = DoubleArray(pts.size).also { for (i in 1 until pts.size) it[i] = it[i - 1] + Math.abs(pts[i].lat - pts[i - 1].lat) * 111195.0 }
    private fun span(from: Int, to: Int, name: String = "") = ItalyTolls.Span(from, to, name)
    private fun cost(pts: List<LL>, tolls: List<ItalyTolls.Span> = listOf(span(0, pts.lastIndex)), countries: List<ItalyTolls.Span> = listOf(span(0, pts.lastIndex, "PRT"))) =
        PortugalTolls.cost(prices, pts, metres(pts), tolls, countries)

    @Test fun theFileInTheAppIsComplete() {
        val file = listOf("src/main/assets/tolls-pt.json", "app/src/main/assets/tolls-pt.json").map(::File).first { it.exists() }
        val real = PortugalTolls.read(file.readText())
        assertNotNull(real)
        assertTrue("${real!!.spots.size}", real.spots.size > 190)
        for (s in real.spots) assertTrue("${s.at}", s.eur > 0.0 && s.at.isNotEmpty() && s.at.all { PortugalTolls.inPortugal(it) })
        assertEquals(2, real.spots.count { it.heading != null })
    }

    @Test fun addsUpTheStretchesDrivenThrough() {
        val c = cost(way(41.0, 41.3))!!
        assertEquals(3.55, c.eur, 0.001); assertFalse(c.part)
        assertEquals(1.10, cost(way(41.0, 41.1))!!.eur, 0.001)
    }

    @Test fun theBridgesArePaidOneWayOnly() {
        assertEquals(3.40, cost(way(41.3, 41.4))!!.eur, 0.001)
        assertEquals(0.0, cost(way(41.4, 41.3))!!.eur, 0.001)
    }

    @Test fun thereAndBackIsTwice() {
        val out = way(41.0, 41.1)
        assertEquals(2.20, cost(out + out.reversed().drop(1))!!.eur, 0.001)
    }

    @Test fun aRoadCrossingTheMotorwayPaysNothing() {
        val pts = way(41.0, 41.3)
        assertEquals(1.10, cost(pts, tolls = listOf(span(0, 10)))!!.eur, 0.001)
    }

    @Test fun tollsInSpainMakeItAPart() {
        val pts = way(41.0, 41.3)
        val c = cost(pts, countries = listOf(span(0, 25, "PRT"), span(25, pts.lastIndex, "ESP")))!!
        assertTrue(c.part); assertEquals(3.55, c.eur, 0.001)
        assertNull(cost(pts, countries = listOf(span(0, pts.lastIndex, "ESP"))))
        assertNull(cost(pts, tolls = emptyList()))
    }

    @Test fun aFileFromTheFutureIsLeftAlone() {
        assertNull(PortugalTolls.read("""{"format": 2, "updated": "2030-01-01"}"""))
        assertNull(PortugalTolls.read("not a file"))
    }
}
