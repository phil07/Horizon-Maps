package com.headunit.launcher

import org.junit.Assert.assertEquals
import org.junit.Test

class RouteGuidancePolicyTest {
    private fun step(maneuver: String) = Step(100.0, maneuver, "", "")

    @Test fun ordinaryRoutesKeepProviderWaypointInstructions() {
        val steps = listOf(step("TURN_LEFT"), step("WAYPOINT_REACHED"), step("WAYPOINT_LEFT"))
        assertEquals(steps, RouteGuidancePolicy.guidanceSteps(steps, isMyRoute = false))
    }

    @Test fun savedMyRoutesHideOnlyIntermediateWaypointMarkers() {
        val steps = listOf(
            step("DEPART"),
            step("WAYPOINT_REACHED"),
            step("TURN_LEFT"),
            step("WAYPOINT_LEFT"),
            step("ARRIVE")
        )
        assertEquals(
            listOf("DEPART", "TURN_LEFT", "ARRIVE"),
            RouteGuidancePolicy.guidanceSteps(steps, isMyRoute = true).map { it.maneuver }
        )
    }

    @Test fun waypointMarkerMatchingIsCaseInsensitive() {
        val steps = listOf(step("waypoint_reached"), step("Waypoint_Left"), step("TURN_RIGHT"))
        assertEquals(
            listOf("TURN_RIGHT"),
            RouteGuidancePolicy.guidanceSteps(steps, isMyRoute = true).map { it.maneuver }
        )
    }

    /** The original's #809: "then continue" stood on the card 11 km before the turn. */
    @Test fun theTurnAfterShowsOnlyOnceTheNextTurnIsNear() {
        org.junit.Assert.assertFalse(RouteGuidancePolicy.thenClose(11_000.0, 80.0, 22.0))
        org.junit.Assert.assertTrue(RouteGuidancePolicy.thenClose(600.0, 80.0, 22.0))
        org.junit.Assert.assertTrue(RouteGuidancePolicy.thenClose(450.0, 80.0, 0.0))
        org.junit.Assert.assertFalse("too far apart", RouteGuidancePolicy.thenClose(200.0, 900.0, 22.0))
    }
    @Test fun continuingIsNotTheTurnAfter() {
        val a = Step(100.0, "TURN_RIGHT", "A", ""); val b = Step(150.0, "FOLLOW", "A", ""); val c = Step(300.0, "TURN_LEFT", "B", "")
        org.junit.Assert.assertEquals(c, RouteGuidancePolicy.turnAfter(listOf(a, b, c), 1))
        org.junit.Assert.assertNull(RouteGuidancePolicy.turnAfter(listOf(a, b), 1))
    }
}
