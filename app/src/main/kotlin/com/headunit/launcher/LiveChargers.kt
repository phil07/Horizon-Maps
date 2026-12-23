package com.headunit.launcher

import android.content.Context
import org.json.JSONObject

/**
 * How many charge points are free now, from the public feeds that need no key: Baden-Württemberg (MobiData BW, by the station's number in
 * Germany's register) and France (transport.data.gouv.fr, by the charge point's number). The Dutch counts are in their file already.
 */
internal object LiveChargers {
    private const val BW_URL = "https://api.mobidata-bw.de/ocpdb/api/public/datex/v3.5/json/realtime"
    private const val BW_TTL_MS = 3 * 60_000L
    private val BW = MapBox(47.5, 7.4, 49.8, 10.5)

    // (10 MB each time and not compressed, so not more often)
    private val frFile = FileFetch("fr_live.csv", "https://transport.data.gouv.fr/resources/84098/download", 10 * 60_000L) { input, w -> input.bufferedReader().copyTo(w) }

    /** A station's free points and the points whose state is known. */
    class Count(val free: Int, val known: Int)

    @Volatile private var bw: Map<String, Count> = emptyMap()
    private var bwAt = 0L
    private var bwTried = 0L

    /** Germany's register stations in [sites] with their free points, where the feed has them. Never throws. Blocking. */
    fun german(sites: List<ChargerSite>): List<ChargerSite> {
        if (sites.none { it.pos in BW }) return sites
        val live = bwCounts()
        return if (live.isEmpty()) sites else sites.map { s -> s.with(s.ids.mapNotNull { live[it] }) }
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

    @Synchronized
    private fun bwCounts(): Map<String, Count> {
        val now = System.currentTimeMillis()
        if (now - bwTried !in 0..BW_TTL_MS) {
            bwTried = now
            try { bw = parseBw(Http.text(BW_URL, what = "MobiData BW")); bwAt = now } catch (e: Exception) { softFail(e) }
        }
        return if (now - bwAt < ChargerFile.LIVE_FOR_MS) bw else emptyMap()
    }

    fun parseBw(text: String): Map<String, Count> {
        val out = HashMap<String, Count>()
        val sites = JSONObject(text).getJSONObject("payload").getJSONObject("aegiEnergyInfrastructureStatusPublication").optJSONArray("energyInfrastructureSiteStatus") ?: return out
        for (i in 0 until sites.length()) {
            val stations = sites.optJSONObject(i)?.optJSONArray("energyInfrastructureStationStatus") ?: continue
            for (k in 0 until stations.length()) {
                val st = stations.optJSONObject(k) ?: continue
                val id = st.optJSONObject("reference")?.optString("idG").orEmpty()
                val points = st.optJSONArray("refillPointStatus") ?: continue
                val states = (0 until points.length()).map { points.optJSONObject(it)?.optJSONObject("aegiRefillPointStatus")?.optJSONObject("status")?.optString("value").orEmpty() }
                    .filter { it.isNotEmpty() && it != "unknown" }
                if (id.isNotEmpty()) out[id] = Count(states.count { it == "available" }, states.size)
            }
        }
        return out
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
