package com.headunit.launcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RoughAddressTest {
    private val a = LL(50.9, -1.4); private val b = LL(50.901, -1.401)
    @Test fun onlyAnApproximateAddress() {
        assertEquals("12 High Street, Romsey", RoughAddress.of(Place("12 High Street", "Approximate, Romsey", a)))
        assertEquals("12 High Street, Romsey", RoughAddress.of(Place("Mum", "Approximate, 12 High Street, Romsey", a)))
        assertNull(RoughAddress.of(Place("12 High Street", "Romsey", a))); assertNull(RoughAddress.of(Place("Romsey", "Approximate, Hampshire", a)))
    }
    @Test fun keptExactItIsNoLongerApproximate() {
        val p = RoughAddress.exact(Place("12 High Street", "Approximate, Romsey", a), b)
        assertEquals("Romsey", p.sub); assertEquals(b, p.pos); assertNull(RoughAddress.of(p))
    }
}
