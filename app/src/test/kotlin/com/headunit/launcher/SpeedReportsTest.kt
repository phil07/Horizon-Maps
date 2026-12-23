package com.headunit.launcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SpeedReportsTest {
    private val p = LL(50.0, 8.0)
    private val now = 1_800_000_000_000L
    private fun north(m: Double) = LL(50.0 + m / 111_320.0, 8.0)

    @Test fun moreDevicesCountMore() {
        val one = SpeedReports.votes(listOf(SpeedReport(north(-50.0), 0.0, 50, now)), p, 0.0, now)
        assertEquals(1, one.size); assertEquals(1.0, one[0].weight, 0.01)
        val three = SpeedReports.votes(List(3) { SpeedReport(north(-20.0 * it), 0.0, 50, now) }, p, 0.0, now)
        assertEquals(SpeedVote.W_SIGN, three[0].weight, 0.01)
        val many = SpeedReports.votes(List(9) { SpeedReport(north(-10.0 * it), 0.0, 50, now) }, p, 0.0, now)
        assertEquals(4.0, many[0].weight, 0.01)
    }

    @Test fun otherDirectionAndFarAwayDontCount() {
        val v = SpeedReports.votes(listOf(SpeedReport(north(-50.0), 180.0, 70, now), SpeedReport(north(-500.0), 0.0, 70, now)), p, 0.0, now)
        assertTrue(v.isEmpty())
    }

    @Test fun olderAndSupersededCountLess() {
        val year = 365L * 24 * 3600 * 1000
        val v = SpeedReports.votes(listOf(SpeedReport(north(-30.0), 0.0, 70, now - year / 2), SpeedReport(north(-40.0), 0.0, 50, now)), p, 0.0, now)
        val w70 = v.first { SpeedVote.key(it.ms) == 70 }.weight
        val w50 = v.first { SpeedVote.key(it.ms) == 50 }.weight
        assertTrue(w70 < 0.5 && w50 > 0.99)
    }

    @Test fun roadworksOnlyRecent() {
        val day = 24L * 3600 * 1000
        val r = listOf(SpeedReport(north(-30.0), 0.0, 120, now - 60 * day), SpeedReport(north(-30.0), 0.0, 80, now - day))
        assertEquals(listOf(80), SpeedReports.votes(r, p, 0.0, now, roadworks = true).map { SpeedVote.key(it.ms) })
    }

    @Test fun threeDriversCorrectAWrongMap() {
        val osm = Overpass.Limit(70 / 3.6, false, "", 1L, emptyList(), true)
        fun win(n: Int) = SpeedVote.decide(LimitLookup.votes(LimitLookup.Heard(osm, drivers = SpeedReports.votes(List(n) { SpeedReport(p, 0.0, 50, now) }, p, 0.0, now)), now))!!
        assertEquals(70, SpeedVote.key(win(1).ms)); assertTrue(win(1).disputed)
        assertEquals(50, SpeedVote.key(win(3).ms))
    }

    @Test fun answerAndSquares() {
        val r = SpeedReports.parse("""{"now":2000,"limits":[{"lat":50.0,"lon":8.0,"h":-1,"kmh":0,"t":1500,"mine":false},{"kmh":50}]}""", 1000).single()
        assertEquals(0, r.kmh); assertEquals(500L, r.t); assertEquals(-1.0, r.heading, 0.0)
        assertEquals(500 to 80, SpeedReports.cellOf(LL(50.05, 8.05)))
        assertEquals(-1 to -1, SpeedReports.cellOf(LL(-0.01, -0.01)))
    }
}
