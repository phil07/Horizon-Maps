package com.headunit.launcher

import android.content.Context

/**
 * How many charge points are free now, for the chargers on the map, from the public feeds that need no key: Germany ([GermanLive], by where
 * they are) and France (transport.data.gouv.fr, by the charge point's number). The Dutch counts are in their file already.
 */
internal object LiveCounts {
    // (10 MB each time and not compressed, so not more often)
    private val frFile = FileFetch("fr_live.csv", "https://transport.data.gouv.fr/resources/84098/download", 10 * 60_000L) { input, w -> input.bufferedReader().copyTo(w) }

    /** A station's free points and the points whose state is known. */
    class Count(val free: Int, val known: Int)

    /** Germany's register stations in [sites] with their free points, where their network says, those nearest [mid] first. Never throws. Blocking. */
    fun german(sites: List<ChargerSite>, mid: LL): List<ChargerSite> = try {
        val live = GermanLive.networks(sites.map { it.pos }.sortedBy { Geo.dist(it, mid) })
        german(sites, live)
    } catch (e: Exception) { softFail(e); sites }

    fun german(sites: List<ChargerSite>, live: List<LiveChargers.Network>): List<ChargerSite> {
        if (live.isEmpty()) return sites
        // (the register lists each unit of a place separately: the place is matched, not one of its units)
        val places = sites.indices.groupBy { sites[it].pos }.values.toList()
        val got = LiveChargers.match(places.map { l -> sites[l[0]].pos to l.mapNotNull { sites[it].op }.distinct().joinToString(" ") }, live)
        val out = sites.toMutableList()
        // (its strongest unit gets the figures: [ChargerSite.merge] counts the units that have some)
        for ((i, v) in got) { val best = places[i].maxBy { sites[it].kw ?: -1 }; out[best] = sites[best].copy(free = v.first, total = v.second) }
        return out
    }

    /** France's stations in [sites] with their free points. Never throws. Blocking. */
    fun french(ctx: Context, sites: List<ChargerSite>): List<ChargerSite> {
        val wanted = sites.flatMapTo(HashSet()) { it.ids }
        if (wanted.isEmpty()) return sites
        val f = frFile.get(ctx) ?: return sites
        if (System.currentTimeMillis() - f.lastModified() > ChargerFile.LIVE_FOR_MS) return sites
        val live = try { f.bufferedReader().use { parseFr(it, wanted) } } catch (e: Exception) { softFail(e); return sites }
        return sites.map { s -> s.with(s.ids.mapNotNull { id -> live[id]?.let { Count(if (it) 1 else 0, 1) } }) }
    }

    /** Nothing known: as it was. */
    private fun ChargerSite.with(c: List<Count>): ChargerSite {
        val known = c.sumOf { it.known }
        return if (known == 0) this else copy(free = c.sumOf { it.free }, total = known)
    }

    /** Charge point -> free now, for the [wanted] ones whose state is known. */
    fun parseFr(input: java.io.Reader, wanted: Set<String>): Map<String, Boolean> {
        val out = HashMap<String, Boolean>()
        Csv.read(input) { r ->
            val id = r("id_pdc_itinerance")
            if (id in wanted) {
                val works = r("etat_pdc"); val used = r("occupation_pdc")
                if (works == "hors_service" || used == "occupe" || used == "reserve") out[id] = false
                else if (works == "en_service" && used == "libre") out[id] = true
            }
        }
        return out
    }
}
