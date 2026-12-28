package com.headunit.launcher

import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CameraTurnTest {
    /** Seconds until [from] degrees have come down to 10. */
    private fun time(from: Double, soft: Boolean, quick: Boolean, most: Double): Double {
        var d = from; var t = 0.0
        while (abs(d) > 10.0 && t < 20.0) { d -= CameraTurn.step(d, 1 / 60.0, soft, quick, most); t += 1 / 60.0 }
        return t
    }

    @Test fun northIsAsQuickAsTheWayYouFace() {
        val north = time(140.0, soft = false, quick = true, most = CameraTurn.QUICK); val face = time(140.0, soft = true, quick = true, most = CameraTurn.QUICK)
        assertEquals(face, north, 0.1); assertTrue("$north", north < 1.7)
        assertTrue(time(140.0, soft = false, quick = false, most = 32.0) > 4.0)
    }

    @Test fun itNeverTurnsPastTheTarget() {
        for (d in listOf(-170.0, -3.0, 0.0, 0.5, 90.0)) for (dt in listOf(0.002, 0.016, 0.1)) {
            val s = CameraTurn.step(d, dt, soft = false, quick = true, most = CameraTurn.QUICK)
            assertTrue(abs(s) <= abs(d) && s * d >= 0.0)
        }
    }
}
