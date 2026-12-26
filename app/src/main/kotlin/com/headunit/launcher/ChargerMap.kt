package com.headunit.launcher

import android.os.SystemClock
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * The charge points on an electric car's map, with their power and how many are free. They're looked up for a bit more than the part of
 * the map shown, and again when the map leaves it or the counts have become old ([look] is cheap otherwise). Main thread.
 */
internal class ChargerMap(private val n: NavEngine) {
    private var units: List<ChargerSite> = emptyList()
    private var shown: List<ChargerSite> = emptyList()
    private var box: MapBox? = null
    private var boxFast = false
    private var boxAbroad = false
    private var askAgainAt = 0L
    private var filter = ""
    private var job: Job? = null

    /** The German register's (and Open Charge Map's) answer for [box]: only the live counts are asked again there. */
    private var register: List<ChargerSite>? = null

    private val on get() = n.ev.isEv && n.prefs.b(PreferenceKeys.CHARGERS_ON_MAP, true)
    private val abroad get() = n.prefs.b(PreferenceKeys.CHARGERS_ABROAD, false)

    /** The map stopped somewhere, or the car has moved on. */
    fun look() {
        val cam = if (on) n.map.cameraNow() else null
        val zoom = cam?.get(4) ?: 0.0
        if (cam == null || zoom < MIN_ZOOM) { job?.cancel(); job = null; box = null; units = emptyList(); show(); return }
        val now = filterNow()
        if (now != filter) { filter = now; show() }
        if (abroad != boxAbroad) { boxAbroad = abroad; askAgainAt = 0L }
        if (job?.isActive == true) return
        val view = viewed(cam, zoom)
        val fast = zoom < ALL_ZOOM
        val same = box?.contains(view) == true && boxFast == fast
        if (same && SystemClock.elapsedRealtime() < askAgainAt) return
        val area = if (same) box!! else view.grown(0.5)
        if (!same) register = null
        job = n.scope.launch {
            val known = register
            val got = withContext(Dispatchers.IO) { find(area, fast, known) }
            // (which of them are free takes a little longer: a new part of the map shows its chargers first)
            if (known == null && !got.register.isNullOrEmpty()) { units = got.register + got.more; show() }
            val german = withContext(Dispatchers.IO) { LiveCounts.german(got.register.orEmpty(), LL((view.south + view.north) / 2, (view.west + view.east) / 2)) }
            register = got.register
            box = area; boxFast = fast; units = german + got.more
            askAgainAt = SystemClock.elapsedRealtime() + if (got.register == null) RETRY_MS else REFRESH_MS
            job = null
            show()
            // (the map may have moved on meanwhile)
            look()
        }
    }

    /** The site drawn at [p] or right beside it, for the card of a place that was tapped. */
    fun at(p: LL): ChargerSite? = shown.filter { Geo.dist(it.pos, p) < 60.0 }.minByOrNull { Geo.dist(it.pos, p) }

    /**
     * What's shown, around the middle: a tilted map reaches to the horizon, where no charger could be read anyway, so it counts
     * two map tiles to each side at most.
     */
    private fun viewed(cam: DoubleArray, zoom: Double): MapBox {
        val reach = 360.0 / Math.pow(2.0, zoom) * 2
        val la = reach * Math.cos(Math.toRadians(cam[0])).coerceAtLeast(0.1)
        val around = MapBox(cam[0] - la, cam[1] - reach, cam[0] + la, cam[1] + reach)
        val v = n.map.visibleBox() ?: return around
        val seen = MapBox(maxOf(v[1], around.south), maxOf(v[0], around.west), minOf(v[3], around.north), minOf(v[2], around.east))
        return if (seen.south < seen.north && seen.west < seen.east) seen else around
    }

    /** [register] is null when it couldn't be asked. */
    private class Found(val register: List<ChargerSite>?, val more: List<ChargerSite>)

    private fun find(area: MapBox, fast: Boolean, known: List<ChargerSite>?): Found {
        val reg = known ?: try { if (n.online()) ChargerInfo.inBox(n.prefs, area, fast) else null } catch (e: Exception) { softFail(e); null }
        val out = ArrayList<ChargerSite>()
        if (abroad) {
            val more = NdwChargers.inBox(n.ctx, area) + BruChargers.inBox(n.ctx, area) + ChChargers.inBox(n.ctx, area) + LiveCounts.french(n.ctx, FrChargers.inBox(n.ctx, area))
            out += if (fast) more.filter { it.kw == null || it.kw >= FAST_KW } else more
        }
        return Found(reg, out)
    }

    private fun filterNow() = listOf(PreferenceKeys.EV_MIN_KW, PreferenceKeys.EV_PROVIDERS, PreferenceKeys.EV_PREF_OPS, PreferenceKeys.EV_PROVIDERS_ONLY).joinToString("|") { n.prefs.s(it, "") }

    /** Draws the ones "Charger speed" and "Only show my networks" leave, the nearest to the middle first when there are very many. */
    private fun show() {
        val minKw = n.prefs.i(PreferenceKeys.EV_MIN_KW, 0)
        val mine = ChargeOperators.onlyMine(n.prefs)
        val fit = ChargerSite.merge(units.filter { (it.kw == null || it.kw >= minKw) && (mine == null || mine(it.op.orEmpty())) })
        val mid = box?.let { LL((it.south + it.north) / 2, (it.west + it.east) / 2) }
        val now = if (fit.size <= MAX_SHOWN || mid == null) fit else fit.sortedBy { Geo.dist(it.pos, mid) }.take(MAX_SHOWN)
        if (now == shown) return
        shown = now
        n.map.setChargers(now)
    }

    companion object {
        /** From this zoom on fast chargers show, and from [ALL_ZOOM] on all of them: a city has over a thousand. */
        const val MIN_ZOOM = 10.0
        const val ALL_ZOOM = 12.5
        const val FAST_KW = 50
        private const val MAX_SHOWN = 300
        private const val REFRESH_MS = 3 * 60_000L
        private const val RETRY_MS = 60_000L
    }
}
