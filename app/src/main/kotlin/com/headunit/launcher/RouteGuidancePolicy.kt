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
     * The step to show and speak [progress] metres along the route: the next real turn. One that only says "continue" (the road's name changes)
     * was shown as a turn with an arrow straight on, most often just after setting off or after a turn (the original's #863).
     */
    fun next(steps: List<Step>, progress: Double): Int {
        val ahead = after(steps, progress)
        return (ahead.coerceAtLeast(0) until steps.size).firstOrNull { !steps[it].maneuver.equals("FOLLOW", true) } ?: ahead
    }
    /** The first step still ahead, whatever it says (the last one once all are behind): the one before it names the road you're on. */
    fun after(steps: List<Step>, progress: Double): Int = steps.indexOfFirst { it.off > progress + 4 }.let { if (it < 0) steps.size - 1 else it }

    /**
     * Whether a roundabout you drove into at [entry] is still the one to show at [progress]: until its exit ([out], all metres along the route),
     * or until the next turn ([nextAt]) is so near that it has to be told (the original's #932: the card and the voice went on to the next
     * turn as soon as you were in the roundabout).
     */
    fun inRoundabout(progress: Double, entry: Double, out: Double, nextAt: Double): Boolean =
        // (from where [after] goes on to the next step: a gap between the two showed and said the next turn for a moment just before the roundabout)
        progress >= entry - 4.5 && progress < out + 5.0 && nextAt - progress > NEXT_TOLD_M
    private const val NEXT_TOLD_M = 40.0

    /**
     * Whether the card says what comes after the next turn (set to "When close"): the two follow within about 15 seconds of each other ([gap]
     * metres, 300 m always counts), and the next one is near itself, about half a minute away ([dist], 500 m always counts). It used to stand
     * there from 11 km before (the original's #809).
     */
    fun thenClose(dist: Double, gap: Double, speed: Double): Boolean =
        gap <= maxOf(300.0, speed * 15.0) && dist <= maxOf(500.0, speed * 30.0)
}
