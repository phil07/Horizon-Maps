package com.headunit.launcher

import java.util.Calendar
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** The usual traffic over a whole trip ([JourneyTimes.usualOver]). */
class UsualTrafficTest {
    /** Wednesday 10 June 2026. */
    private fun at(h: Int, m: Int) = Calendar.getInstance().apply { set(2026, Calendar.JUNE, 10, h, m, 0) }.timeInMillis

    @Test fun `a short trip is as it was`() =
        assertEquals(JourneyTimes.usualFactor(25.0, at(17, 30)), JourneyTimes.usualOver(25.0, at(17, 30), 1200.0), 0.001)

    @Test fun `a long trip isn't all in the rush hour it leaves in`() =
        assertTrue(JourneyTimes.usualOver(25.0, at(17, 30), 5 * 3600.0) < JourneyTimes.usualFactor(25.0, at(17, 30)) - 0.08)

    @Test fun `a trip that leaves before the rush hour runs into it`() =
        assertTrue(JourneyTimes.usualOver(25.0, at(6, 0), 3 * 3600.0) > JourneyTimes.usualFactor(25.0, at(6, 0)) + 0.04)
}
