package com.headunit.launcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TripShareTest {
    @Test fun whatIsSent() {
        val o = TripServer.json(TripServer.Now(LL(50.1, 8.6), -1.0, 1_790_000_000_000L, 1234.6))
        assertEquals(setOf("lat", "lon", "heading", "eta", "rem"), o.keys().asSequence().toSet())
        assertEquals(1235L, o.getLong("rem")); assertEquals(-1.0, o.getDouble("heading"), 0.0)
        // (no heading yet)
        assertEquals(-1.0, TripServer.json(TripServer.Now(LL(50.1, 8.6), Double.NaN, 0L, 0.0)).getDouble("heading"), 0.0)
    }

    @Test fun message() {
        val m = TripShare.message("14:32", "https://example.org/t/abc")
        assertTrue(m.contains("14:32") && m.endsWith(" https://example.org/t/abc"))
    }
}
