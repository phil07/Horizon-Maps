package com.headunit.launcher

/** Whether a faster route is taken by itself (Settings > Routes > Reroute automatically) or only offered. */
object AutoReroute {
    const val MIN_SAVED = 5
    /** After "Old route" it only offers for this long. */
    const val PAUSE_MS = 15 * 60_000L

    /**
     * [saved] minutes, from [min] on. Never when the driver chose this way themselves ([chosen]: a slower route, or one of their own),
     * nor for a while after they went back to the old route ([pausedUntil]).
     */
    fun takes(on: Boolean, saved: Int, min: Int, chosen: Boolean, now: Long, pausedUntil: Long): Boolean =
        on && saved >= min && !chosen && now >= pausedUntil
}
