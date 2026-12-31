package com.headunit.launcher

import org.junit.Assert.assertEquals
import org.junit.Test

class NextTurnTest {
    private val steps = listOf(Step(0.0, "DEPART", "A", ""), Step(310.0, "FOLLOW", "B", ""), Step(900.0, "TURN_LEFT", "C", ""), Step(1500.0, "FOLLOW", "D", ""), Step(2000.0, "ARRIVE", "D", ""))

    @Test fun aNewRoadNameIsNotATurn() {
        assertEquals(2, RouteGuidancePolicy.next(steps, 10.0))
        assertEquals(4, RouteGuidancePolicy.next(steps, 950.0))
        assertEquals(4, RouteGuidancePolicy.next(steps, 2100.0))
        assertEquals(-1, RouteGuidancePolicy.next(emptyList(), 0.0))
    }

    @Test fun theRoadYouAreOnStillFollowsTheNewName() {
        assertEquals("A", steps[RouteGuidancePolicy.after(steps, 10.0) - 1].street)
        assertEquals("B", steps[RouteGuidancePolicy.after(steps, 400.0) - 1].street)
    }

    @Test fun straightOnAtAJunctionStaysATurn() {
        assertEquals(1, RouteGuidancePolicy.next(listOf(Step(0.0, "DEPART", "A", ""), Step(200.0, "STRAIGHT", "B", ""), Step(500.0, "ARRIVE", "B", "")), 10.0))
    }
}
