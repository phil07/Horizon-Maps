package com.headunit.launcher

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TripExportTest {
    private val before = L.lang
    @After fun back() { L.set(before) }

    private val office = Trip(1_700_000_000_000L, 1_700_000_000_000L + 45 * 60_000L, 52_340.0, 2400, 33.4, "Büro; Halle 2")
    private val baker = Trip(1_600_000_000_000L, 1_600_000_000_000L + 10 * 60_000L, 4_000.0, 500, 14.0, "Bäcker")

    @Test fun csvHasHeaderGermanNumbersAndKind() {
        L.set("de")
        val lines = TripExport.csv(listOf(office, baker), setOf(office.start), false).trim().split("\r\n")
        assertEquals(3, lines.size)
        assertTrue(lines[0].startsWith("Datum;"))
        // oldest first
        assertTrue(lines[1].contains("Bäcker") && lines[1].endsWith(";Privat"))
        assertTrue(lines[2].contains("\"Büro; Halle 2\";52,3;0:45;0:40;120;Dienstlich"))
    }

    @Test fun inEnglishWithCommasAndMiles() {
        L.set("en")
        val lines = TripExport.csv(listOf(office), emptySet(), true).trim().split("\r\n")
        assertTrue(lines[0].startsWith("Date,") && "Miles" in lines[0])
        assertTrue(lines[1].endsWith(",Büro; Halle 2,32.5,0:45,0:40,75,Private"))
    }

    @Test fun aNameIsNeverAFormula() {
        L.set("en")
        val line = TripExport.csv(listOf(Trip(0, 60_000, 1000.0, 60, 10.0, "=1+1,\"x\"")), emptySet(), false).split("\r\n")[1]
        assertTrue(line, "\"'=1+1,\"\"x\"\"\"" in line)
    }
}
