package com.headunit.launcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** At a charging stop: charged enough, and the fee for staying on. */
class ChargeWatchTest {
    @Test fun aStopIsKeptAsText() {
        val s = ChargeWatch.parse(ChargeWatch.text(ChargeWatch.Stop(LL(48.12345, 11.5), 63, 1_700_000_000_000L, 14, 240, 0.12, true)))!!
        assertEquals(48.12345, s.pos.lat, 1e-9); assertEquals(63, s.toPct); assertEquals(1_700_000_000_000L, s.at); assertEquals(240, s.feeFrom); assertEquals(0.12, s.fee, 1e-9); assertTrue(s.told)
        assertNull(ChargeWatch.parse("")); assertNull(ChargeWatch.parse("a,b,c,d,e,f,g,h"))
    }

    @Test fun onlyAFeeThatStartsLaterIsWarnedAbout() {
        assertEquals(240, ChargeWatch.feeStart(ChargePrices.Price(0.5, minutes = listOf(0 to 0.0, 240 to 0.1)))!!.first)
        assertNull(ChargeWatch.feeStart(ChargePrices.Price(0.5, minutes = listOf(0 to 0.1)))); assertNull(ChargeWatch.feeStart(ChargePrices.Price(0.5))); assertNull(ChargeWatch.feeStart(null))
    }

    @Test fun enoughByTheLevelOrByThePlan() {
        assertTrue(ChargeWatch.enough(63, 2, 63)); assertFalse(ChargeWatch.enough(55, 2, 63))
        // no level since you got there, or an old one: the planned time counts
        assertTrue(ChargeWatch.enough(null, 2, 63)); assertTrue(ChargeWatch.enough(55, 30, 63))
    }
}
