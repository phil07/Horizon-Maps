package com.headunit.launcher

import android.os.SystemClock
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Car parks on the map with their free spaces, from city zoom in: looked up round its middle, again when it moved on or the counts are old. Main thread. */
internal class GarageMap(private val n: NavEngine) {
    private var shown: List<Garage> = emptyList()
    private var askedAt = 0L
    private var askedFor: LL? = null
    private var job: Job? = null

    /** The map stopped somewhere, or the car has moved on. */
    fun look() {
        val cam = if (n.prefs.b(PreferenceKeys.GARAGES_MAP, true)) n.map.cameraNow() else null
        if (cam == null || cam[4] < MIN_ZOOM) { askedFor = null; show(emptyList()); return }
        val mid = LL(cam[0], cam[1])
        val now = SystemClock.elapsedRealtime()
        if (job?.isActive == true || !n.online()) return
        if (now - askedAt < REFRESH_MS && askedFor?.let { Geo.dist(it, mid) < 1200.0 } == true) return
        askedAt = now; askedFor = mid
        job = n.scope.launch {
            val got = withContext(Dispatchers.IO) { try { ParkingLive.around(mid, 4000) } catch (e: Exception) { softFail(e); null } }
            job = null
            // (nothing could be fetched: what's there stays; zoomed out or switched off meanwhile: nothing is drawn)
            if (got != null && askedFor != null) show(got)
            look()
        }
    }

    /** The car park at [p], for the card of a place that was tapped. */
    fun at(p: LL): Garage? = shown.filter { Geo.dist(it.pos, p) < 60.0 }.minByOrNull { Geo.dist(it.pos, p) }

    private fun show(now: List<Garage>) { if (now != shown) { shown = now; n.map.setGarages(now) } }

    companion object {
        const val MIN_ZOOM = 12.5
        private const val REFRESH_MS = 90_000L
    }
}
