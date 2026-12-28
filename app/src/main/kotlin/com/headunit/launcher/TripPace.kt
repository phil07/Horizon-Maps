package com.headunit.launcher

import android.os.SystemClock
import java.util.Locale

/**
 * Your own pace in the arrival time. Two things are learned, on the device only:
 *  - the trip: how long the same trip at the same time of day took you before, against what the route said ([JourneyTimes]), and
 *  - for every other trip your general pace, measured on stretches without a hold-up. Once [YourPace] knows it by kind of road it is in
 *    the route's own time already; what was kept here from before only counts until then, never on top.
 * The live traffic always stays in: only what the route service gets wrong about you is put right.
 */
internal class TripPace(private val n: NavEngine) {
    private var learned: Double? = null
    private var base = 0.0
    private var live = false
    private var usable = false
    private var stops = false
    /** Your pace is in the route's time ([YourPace]), or isn't wanted (Settings > Learn my usual pace off). */
    private var inRoute = false

    private var on: Route? = null
    private var lastProg = 0.0
    private var lastAt = 0L
    private var real = 0.0
    private var pred = 0.0

    /** A trip along [r] sets off. */
    fun start(r: Route?, from: LL?, to: LL?) {
        clear()
        usable = r != null && n.simMode == 0
        if (r == null) return
        live = r.from.isNotBlank()
        val said = said(r)
        inRoute = Math.abs(said - r.time) > 1.0 || !learning()
        base = if (live) said else r.baseTime
        stops = n.via.isNotEmpty()
        val known = if (from != null && to != null && !stops) try { JourneyTimes.learnedFactor(n.ctx, from, to, System.currentTimeMillis(), live) } catch (e: Exception) { softFail(e); null } else null
        // (an offline route already has the trip's learned time in it, see [JourneyTimes.adjust])
        learned = known?.let { if (live) it.coerceIn(TRIP_MIN, TRIP_MAX) * (if (r.time > 0) said / r.time else 1.0) else 1.0 }
    }

    /**
     * Every 500 m or so on the route: the seconds it really took against the seconds the route said ([remain] gives the time left from a
     * point on it), counted only where there's no hold-up ([slowed]) and you didn't stop for long.
     */
    fun track(r: Route, progress: Double, slowed: (Double, Double) -> Boolean, remain: (Double) -> Double) {
        if (n.via.isNotEmpty()) stops = true
        val now = SystemClock.elapsedRealtime()
        val d = progress - lastProg
        if (on === r && usable && d in 0.0..500.0) return
        if (on === r && usable && d in 500.0..5000.0 && !slowed(lastProg, progress)) add((now - lastAt) / 1000.0, remain(lastProg) - remain(progress))
        on = r; lastProg = progress; lastAt = now
    }

    internal fun add(took: Double, said: Double) { if (said > 5.0 && took in said * 0.5..said * 2.0) { real += took; pred += said } }

    /** [secs] left by the route's own reckoning, [delay] of them hold-ups, as they'll take you. */
    fun secs(secs: Double, delay: Double): Double {
        if (!usable) return secs
        learned?.let { return secs * it }
        return secs + (secs - delay).coerceAtLeast(0.0) * (pace() - 1.0)
    }

    /** Your time against the route's (1.0 = the same): what was learned before, giving way to this trip's as it goes on. */
    fun pace(): Double = blend(kept(), real, pred)

    /** You've arrived after [took] seconds: kept for the next time you make the trip. */
    fun arrived(from: LL?, to: LL?, startMs: Long, took: Double) {
        // (a stop on the way isn't driving time; offline trips have always counted, they only stand for the usual time to set off then)
        if (!usable || base <= 0 || from == null || to == null || (live && stops)) return
        try { JourneyTimes.record(n.ctx, from, to, startMs, base, took, live) } catch (e: Exception) { softFail(e) }
    }

    /** The trip is over: its pace goes into what's kept ([learn]: not on a phone that only follows the car). */
    fun done(learn: Boolean) {
        if (learn && usable && !inRoute && pred >= 300.0) n.prefs.put(PreferenceKeys.ETA_PACE, String.format(Locale.US, "%.3f", (kept() * 0.6 + real / pred * 0.4).coerceIn(MIN, MAX)))
        clear()
    }

    private fun learning() = n.prefs.b(PreferenceKeys.LEARN_PACE, true)

    fun forget() { real = 0.0; pred = 0.0; learned = null; n.prefs.put(PreferenceKeys.ETA_PACE, ""); JourneyTimes.clear(n.ctx); try { YourPace.forget(n.ctx) } catch (e: Exception) { softFail(e) } }

    private fun kept(): Double = if (inRoute) 1.0 else (n.prefs.s(PreferenceKeys.ETA_PACE, "").toDoubleOrNull() ?: 1.0).coerceIn(MIN, MAX)

    private fun clear() { on = null; real = 0.0; pred = 0.0; learned = null; base = 0.0; usable = false; stops = false; inRoute = !learning() }

    companion object {
        /** The whole time the route service gave [r], before your own pace was put in. */
        internal fun said(r: Route): Double = r.clock?.let { it.at(r.len) } ?: r.time

        private const val MIN = 0.85
        private const val MAX = 1.15
        private const val TRIP_MIN = 0.8
        private const val TRIP_MAX = 1.4

        /** [kept] and this trip's [real] / [pred] seconds together: after ten minutes driven both count the same, so the time never jumps. */
        fun blend(kept: Double, real: Double, pred: Double): Double =
            if (pred <= 0.0) kept else ((kept * 600.0 + real) / (600.0 + pred)).coerceIn(MIN, MAX)
    }
}
