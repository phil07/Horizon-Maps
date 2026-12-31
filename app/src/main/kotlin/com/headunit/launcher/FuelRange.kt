package com.headunit.launcher

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.min

/**
 * A petrol or diesel car: how far the tank goes, from the fill level the car gives over Android Auto, the tank size and the use set in
 * Settings, counted along the route at the speeds you'll drive ([EvModel.litres]). Under 80 km: one warning (until you've filled up)
 * with the nearest fuel station ahead.
 */
internal class FuelRange(private val n: NavEngine) {
    private var warned = false
    private var checkedAt = 0L

    /** The car's fill level ([pct]) and its own range ([km]), whichever it gives. */
    fun reading(pct: Int?, km: Int?) {
        if (pct == null && km == null) return
        val p = n.prefs
        p.put(PreferenceKeys.FUEL_NOW_PCT, pct?.toString() ?: ""); p.put(PreferenceKeys.FUEL_NOW_KM, km?.toString() ?: "")
        p.put(PreferenceKeys.FUEL_NOW_AT, System.currentTimeMillis().toString())
    }

    fun check(p: Fix) {
        if (n.isEv || n.simMode != 0) return
        val now = System.currentTimeMillis()
        if (now - checkedAt < 20_000L) return
        checkedAt = now
        val prefs = n.prefs
        if (now - (prefs.s(PreferenceKeys.FUEL_NOW_AT, "").toLongOrNull() ?: 0L) > 15 * 60_000L) return
        // (the use is kept in miles per UK gallon)
        val l100 = prefs.s(PreferenceKeys.FUELMPG, "").toDoubleOrNull()?.takeIf { it > 0 }?.let { 282.481 / it }?.takeIf { it in 2.0..30.0 } ?: 7.0
        val litres = left(prefs.s(PreferenceKeys.FUEL_NOW_PCT, "").toIntOrNull(), prefs.s(PreferenceKeys.FUEL_NOW_KM, "").toIntOrNull(),
            prefs.s(PreferenceKeys.FUEL_TANK_L, "").toDoubleOrNull()?.takeIf { it in 10.0..200.0 }, l100) ?: return
        val r = n.route?.takeUnless { n.previewing }
        val km = if (r == null) litres / (l100 * EvModel.FUEL_BUFFER * 1.1) * 100.0 else {
            val avg = (n.eta?.takeIf { it.secs > 30 }?.let { it.dist / it.secs * 3.6 } ?: 70.0).coerceIn(20.0, 140.0)
            along(n.curProgress, r.len, litres, l100) { to -> EvModel.litres(n.curProgress, to, r.limits, avg, n.ev.evStyle(), n.ev.evFreeKmh(), l100) }
        }
        if (km >= 95.0) { warned = false; return }
        if (km >= WARN_KM || warned) return
        warned = true
        val metres = km * 1000.0
        val text = Lang.t("Tank reicht noch etwa ", "Fuel for about ") + Geo.fmtDist(metres, n.imperial)
        n.raiseAlert("fuel", text, 12_000, force = true)
        n.speak(L.spoken { Lang.t("Der Tank reicht noch für etwa ", "Fuel for about ") + Geo.spoken(metres, n.imperial) }, true)
        n.scope.launch {
            val st = withContext(Dispatchers.IO) { try { nearest(r, p.pos, metres) } catch (e: Exception) { softFail(e); null } } ?: return@launch
            n.raiseAlert("fuel", text, 15_000, force = true, sub = Lang.t("Nächste Tankstelle: ", "Nearest station: ") + st.place.name + " · " + Geo.fmtDist(st.dist, n.imperial))
        }
    }

    /** The nearest station: along the route as far as the tank goes, or round where you are without one. Its distance is from here. */
    private fun nearest(r: Route?, at: LL, metres: Double): Nearby? {
        // (running low: with none of your brands in reach, any station will do)
        fun mine(l: List<Nearby>) = FuelBrands.shown(n.prefs, l) { FuelBrands.text(it) }.ifEmpty { l }
        if (r == null) return mine(n.osmNearby("fuel", at, 15_000)).minByOrNull { it.dist }
        val here = n.curProgress
        val line = RouteExtras.line(r, here, min(r.len, here + metres * 0.9), 1500.0, 45)
        fun onRoute(c: Nearby, off: Double) = RouteExtras.project(r, c.place.pos, off, here)?.let { (d, side) -> c.copy(dist = d - here, detourMin = n.detour(side)) }
        val found = (if (n.hasKey && n.online()) try { TomTomRest.poiAlong(n.apiKey, "fuel", line, 600).mapNotNull { onRoute(it.first, 3000.0) } } catch (e: Exception) { emptyList() } else emptyList())
            .ifEmpty { n.osmAlong("fuel", line, 1500).mapNotNull { onRoute(it, 2000.0) } }
        return mine(found.filter { it.dist > 0 }).minByOrNull { it.dist + it.detourMin * 1000.0 }
    }

    companion object {
        const val WARN_KM = 80.0

        /** The litres left: the fill level of the [tank], else the car's own range at the usual use, else a 50 litre tank. */
        fun left(pct: Int?, km: Int?, tank: Double?, l100: Double): Double? = when {
            pct != null && tank != null -> pct / 100.0 * tank
            km != null -> km * l100 / 100.0
            pct != null -> pct / 100.0 * 50.0
            else -> null
        }

        /** How many km [litres] go from [from] metres along a route [len] long, where [use] gives the litres to a point on it; past its end at [l100]. */
        fun along(from: Double, len: Double, litres: Double, l100: Double, use: (Double) -> Double): Double {
            val all = use(len)
            if (all <= litres) return (len - from) / 1000.0 + (litres - all) / (l100 * EvModel.FUEL_BUFFER) * 100.0
            var lo = from; var hi = len
            repeat(18) { val m = (lo + hi) / 2; if (use(m) <= litres) lo = m else hi = m }
            return (lo - from) / 1000.0
        }
    }
}
