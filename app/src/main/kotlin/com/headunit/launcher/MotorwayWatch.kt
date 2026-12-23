package com.headunit.launcher

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** On motorways: which German ones the route takes, warnings of wrong-way drivers on them, and the reminder of the rescue lane. */
internal class MotorwayWatch(private val n: NavEngine) {
    // ---- the route's motorways ----

    private class Part(val road: String, val from: Double, val to: Double)
    private var of: Route? = null
    private var parts: List<Part> = emptyList()

    /** The German motorways of [r] from [progress] up to [reach] metres on. */
    @Synchronized
    fun roads(r: Route, progress: Double, reach: Double): List<String> {
        if (of !== r) {
            of = r
            var k = 0
            parts = r.steps.mapIndexedNotNull { i, s ->
                val road = Autobahn.roadOf(s.ref) ?: Autobahn.roadOf(s.street) ?: return@mapIndexedNotNull null
                while (k < r.cum.size - 1 && r.cum[k] < s.off) k++
                // (other countries' motorways have the same names)
                if (r.pts.getOrNull(k)?.let(::nearGermany) != true) return@mapIndexedNotNull null
                Part(road, s.off, r.steps.getOrNull(i + 1)?.off ?: r.len)
            }
        }
        return parts.filter { it.to > progress && it.from < progress + reach }.map { it.road }.distinct()
    }

    /** What the Autobahn GmbH reports on the motorways of the next 40 km. */
    suspend fun incidents(r: Route, progress: Double): List<Incident> = coroutineScope {
        roads(r, progress, 40_000.0).map { async(Dispatchers.IO) { Autobahn.incidents(it) } }.awaitAll().flatten()
    }

    // ---- wrong-way drivers ----

    private var askedAt = 0L
    private var busy = false
    private var reported: List<Incident> = emptyList()
    private val said = HashSet<String>()

    /** A wrong-way driver reported up to 30 km ahead, on either carriageway (which one is often not known): said when found, and again within 5 km. */
    fun checkWrongWay(r: Route, progress: Double, found: List<Incident>) {
        if (!n.prefs.b(PreferenceKeys.WRONG_WAY_REPORTS, true) || n.previewing) return
        val now = System.currentTimeMillis()
        val roads = roads(r, progress, REACH)
        if (roads.isEmpty()) reported = emptyList()
        else if (!busy && now - askedAt > 60_000L && n.online()) {
            askedAt = now; busy = true
            n.scope.launch {
                try {
                    reported = withContext(Dispatchers.IO) { roads.flatMap { Autobahn.items(it, "warning", 55_000L) } }
                        .filter { it.cat == "wrongway" && it.times.now(System.currentTimeMillis()) }.map { Incident("ab-" + it.id, it.cat, it.text, 0, it.line) }
                } finally { busy = false }
            }
        }
        for (i in reported + found.filter { Autobahn.isWrongWay(it.text) }) {
            val ahead = distanceAhead(r, progress, i.pts) ?: continue
            val near = ahead < 5000.0
            if (!said.add(i.id + if (near) "near" else "far")) continue
            if (near) said.add(i.id + "far")
            n.raiseAlert("wrongdriver", Lang.t("Falschfahrer in ${Geo.fmtDist(ahead, n.imperial)}", "Wrong-way driver in ${Geo.fmtDist(ahead, n.imperial)}"), 15_000, force = true,
                sub = Lang.t("Rechts fahren, nicht überholen", "Keep right, don't overtake"))
            n.speak(L.spoken { Lang.t("Achtung, Falschfahrer gemeldet, in ${Geo.spoken(ahead, n.imperial)}. Bitte rechts fahren und nicht überholen.",
                "Warning, wrong-way driver reported ${Geo.spoken(ahead, n.imperial)} ahead. Keep right and don't overtake.") }, true)
            return
        }
    }

    // ---- the rescue lane ----

    private var slowSince = 0L
    private var freeSince = 0L
    private var remindedAt = 0L

    /** In a motorway jam (known from the route, the incidents or other drivers) and under 30 km/h for 15 seconds, where the law asks for it: once per jam. */
    fun checkRescueLane(p: Fix, onMotorway: Boolean, inJam: () -> Boolean) {
        if (!n.prefs.b(PreferenceKeys.RESCUE_LANE, true) || n.detectedCountry.uppercase() !in RESCUE_LANE_LAW) return
        val now = System.currentTimeMillis()
        // moving freely for 2 minutes: the next jam gets its own reminder
        if (p.speed > 16.7) { if (freeSince == 0L) freeSince = now } else freeSince = 0L
        if (freeSince > 0 && now - freeSince > 120_000L) remindedAt = 0L
        if (p.speed >= 8.3 || !onMotorway) { slowSince = 0L; return }
        if (slowSince == 0L) slowSince = now
        if (now - slowSince < 15_000L || now - remindedAt < 20 * 60_000L || !inJam()) return
        remindedAt = now
        n.raiseAlert("rescuelane", Lang.t("Rettungsgasse bilden", "Form a rescue lane"), 15_000, force = true,
            sub = Lang.t("Linke Spur nach links, alle anderen nach rechts", "Left lane to the left, all others to the right"))
        n.speak(L.spoken { Lang.t("Stau. Rettungsgasse bilden: linke Spur nach links, alle anderen nach rechts.", "Traffic jam. Form a rescue lane: left lane to the left, all others to the right.") }, true)
    }

    companion object {
        private const val REACH = 30_000.0
        private val RESCUE_LANE_LAW = setOf("DE", "AT", "CH", "CZ", "SK", "SI")
        fun nearGermany(p: LL) = p.lat in 47.2..55.1 && p.lon in 5.8..15.1

        /** How far ahead on [r] (30 km at most) the report at [pts] is, or null when it isn't on the way (400 m either side). */
        fun distanceAhead(r: Route, progress: Double, pts: List<LL>): Double? {
            val some = if (pts.size <= 30) pts else (0 until 30).map { pts[it * (pts.size - 1) / 29] }
            var best = 400.0; var at: Double? = null
            for (i in r.pts.indices) {
                val c = r.cum[i]
                if (c < progress - 100 || c > progress + REACH) continue
                for (q in some) { val d = Geo.dist(r.pts[i], q); if (d < best) { best = d; at = c } }
            }
            return at?.let { maxOf(0.0, it - progress) }
        }
    }
}
