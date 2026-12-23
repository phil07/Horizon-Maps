package com.headunit.launcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TripPaceTest {
    @Test fun nothingDrivenYetKeepsWhatWasLearned() = assertEquals(1.08, TripPace.blend(1.08, 0.0, 0.0), 1e-9)

    @Test fun afterTenMinutesBothCountTheSame() = assertEquals(1.05, TripPace.blend(1.0, 660.0, 600.0), 1e-9)

    @Test fun theFirstStretchHardlyMovesIt() = assertTrue(Math.abs(TripPace.blend(1.0, 50.0, 25.0) - 1.0) < 0.05)

    @Test fun neverMoreThanFifteenPercent() {
        assertEquals(1.15, TripPace.blend(1.0, 7200.0, 3600.0), 1e-9)
        assertEquals(0.85, TripPace.blend(1.0, 1800.0, 3600.0), 1e-9)
    }
}
