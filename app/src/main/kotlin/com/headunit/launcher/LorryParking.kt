package com.headunit.launcher

import org.json.JSONObject
import java.util.Locale

/**
 * About how many lorry bays are free at Germany's motorway rest areas: Toll Collect's parking service, passed on by MobiData BW (no key). Its terms
 * ask that everyone who uses the figures knows them and where they come from, so it is off until it is switched on in Settings.
 */
internal object LorryParking {
    const val TERMS = "https://company.toll-collect.de/go/sid-agb-lb"
    private const val KEEP_MS = 4 * 60_000L
    private val AREA = MapBox(47.2, 5.8, 55.1, 15.1)
    private class Kept(val centre: LL, val radius: Int, val at: Long, val list: List<Garage>)
    private var kept: Kept? = null

    /** Within [radius] metres of [p]. Blocking, never throws. */
    @Synchronized fun around(p: LL, radius: Int): List<Garage> {
        if (p !in AREA) return emptyList()
        val now = System.currentTimeMillis()
        kept?.takeIf { now - it.at < KEEP_MS && Geo.dist(it.centre, p) + radius <= it.radius + 5000 }?.let { return it.list }
        return try {
            val url = String.format(Locale.US, "https://api.mobidata-bw.de/park-api/api/public/v3/parking-sites?source_uid=toll_collect&lat=%.2f&lon=%.2f&radius=%d&limit=400", p.lat, p.lon, radius)
            parse(Http.text(url, connectMs = 6000, readMs = 12_000, what = "MobiData BW"), now).also { kept = Kept(p, radius, now, it) }
        } catch (e: Exception) { softFail(e); emptyList() }
    }

    fun parse(body: String, now: Long): List<Garage> {
        val a = JSONObject(body).optJSONArray("items") ?: return emptyList()
        return (0 until a.length()).mapNotNull { a.optJSONObject(it) }.mapNotNull { x ->
            val pos = LL(x.optDouble("lat"), x.optDouble("lon")); if (pos.lat.isNaN() || pos.lon.isNaN()) return@mapNotNull null
            // (it is worked out from the lorries' toll units every few minutes)
            val fresh = !x.isNull("realtime_free_capacity") && now - ParkingLive.parseIso(x.optString("realtime_data_updated_at")) < 60 * 60_000L
            Garage("t" + x.optString("id"), x.optString("name").trim().ifBlank { Lang.t("Rastplatz", "Rest area") }, pos, x.optInt("capacity", 0), if (fresh) x.optInt("realtime_free_capacity") else null, kind = Garage.LORRY)
        }
    }

    /** [found] with the free bays of each, and the rest areas nobody else had where [place] says how far they are (null: not wanted). */
    fun enrich(found: List<Nearby>, bays: List<Garage>, place: (LL) -> Nearby?): List<Nearby> {
        val used = HashSet<String>()
        val out = found.map { n ->
            val g = bays.filter { it.id !in used && Geo.dist(it.pos, n.place.pos) < 400.0 }.minByOrNull { Geo.dist(it.pos, n.place.pos) } ?: return@map n
            used += g.id; n.copy(garage = g)
        }
        return out + bays.filter { it.id !in used && it.free != null }.mapNotNull { g -> place(g.pos)?.copy(garage = g)?.let { it.copy(place = Place(g.name, Lang.t("Rastplatz", "Rest area"), g.pos)) } }
    }
}
