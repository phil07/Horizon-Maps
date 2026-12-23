package com.headunit.launcher

import com.headunit.launcher.ui.roundaboutArms
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RoundaboutArmsTest {
    // desko1973 #613: in 110, out 87, other roads 168 187 8: a road to the right (two directions) and one to the left; the exit (23 degrees left of ahead) is not an arm
    @Test fun twoDirectionsOfOneRoadAreOneArmAndTheExitIsLeftOut() {
        assertEquals(listOf(-90.0, 45.0), roundaboutArms(110.0, 87.0, listOf(168.0, 187.0, 8.0))?.sorted())
    }

    @Test fun aRoadThatOnlyLeadsInIsNoWayOut() {
        fun road(name: String) = org.json.JSONObject().put("oneway", "yes").put("name", name)
        fun arm(a: Double, name: String, ends: Boolean) = Roundabouts.Arm(a, road(name), Roundabouts.leadsIn(road(name), ends))
        // a slip road onto the ring at 200, and a divided road (in at 80, out at 100)
        assertEquals(listOf(90.0 to false, 200.0 to true), Roundabouts.groupArms(listOf(arm(200.0, "Slip", true), arm(80.0, "Main", true), arm(100.0, "Main", false))))
        assertEquals(true, Roundabouts.leadsIn(org.json.JSONObject().put("oneway", "-1"), false))
        assertEquals(false, Roundabouts.leadsIn(org.json.JSONObject(), true))
    }

    @Test fun unknownRoundaboutKeepsThePlainPicture() {
        assertNull(roundaboutArms(-1.0, -1.0, emptyList()))
    }
}
