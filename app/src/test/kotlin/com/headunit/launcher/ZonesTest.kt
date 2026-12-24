package com.headunit.launcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ZonesTest {
    private val z = Zones.read("""[{"n":"Berlin","r":[[52.4,13.2,52.6,13.2,52.6,13.5,52.4,13.5,52.4,13.2]]},{"n":"","r":[[51.4,-0.2,51.6,-0.2,51.6,0.1,51.4,-0.2]]},
        {"n":"Paris","r":[[48.8,2.3,48.9,2.3,48.9,2.4,48.8,2.3]]},{"n":"bad","r":[[1,2,3,4]]}]""")

    @Test fun theWorldsListAndItsCountries() {
        assertEquals(listOf("DE", "GB", "FR"), z.map { it.cc }); assertTrue(z[0].umwelt); assertFalse(z[2].umwelt); assertTrue(z[1].name.isNotBlank())
        assertTrue(Zones.inside(z[0], LL(52.5, 13.4))); assertFalse(Zones.inside(z[0], LL(52.5, 13.6)))
    }

    @Test fun noLaneAdviceForLanesApart() {
        fun sec(vararg on: Boolean) = LaneSec(0.0, 100.0, on.map { Lane(listOf("LEFT"), if (it) "LEFT" else null) })
        assertNull(Geo.laneAdvice(sec(true, true, false, false, true), "TURN_LEFT"))
        assertNotNull(Geo.laneAdvice(sec(true, true, false, false, false), "TURN_LEFT"))
        assertNotNull(Geo.laneAdvice(sec(false, true, true, false), "TURN_LEFT"))
    }
}
