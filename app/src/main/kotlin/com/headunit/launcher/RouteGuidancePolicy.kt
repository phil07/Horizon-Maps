package com.headunit.launcher

/** Removes routing-service markers for intermediate shaping points on a recorded My Route. */
object RouteGuidancePolicy {
    fun guidanceSteps(steps: List<Step>, isMyRoute: Boolean): List<Step> {
        if (!isMyRoute) return steps
        return steps.filterNot { step ->
            when (step.maneuver.uppercase()) {
                "WAYPOINT_REACHED", "WAYPOINT_LEFT" -> true
                else -> false
            }
        }
    }

    /** The turn after the next one, from step [from] on: a step that only says "continue" is not a turn. */
    fun turnAfter(steps: List<Step>, from: Int): Step? = (from until steps.size).firstOrNull { !steps[it].maneuver.equals("FOLLOW", true) }?.let { steps[it] }

    /**
     * Whether the card says what comes after the next turn (set to "When close"): the two follow within about 15 seconds of each other ([gap]
     * metres, 300 m always counts), and the next one is near itself, about half a minute away ([dist], 500 m always counts). It used to stand
     * there from 11 km before (the original's #809).
     */
    fun thenClose(dist: Double, gap: Double, speed: Double): Boolean =
        gap <= maxOf(300.0, speed * 15.0) && dist <= maxOf(500.0, speed * 30.0)
}
