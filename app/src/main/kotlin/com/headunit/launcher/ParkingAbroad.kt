package com.headunit.launcher

import org.json.JSONObject

/**
 * Live car park occupancy outside Germany, each from one small open file without a key: Luxembourg City (CC0), Ghent (Modellicentie Gratis
 * Hergebruik) and South Tyrol (Open Data Hub). The whole file is fetched, so nobody is told where you are.
 */
internal object ParkingAbroad {
    private class Source(val area: MapBox, val url: String, val what: String, val read: (String, Long) -> List<Garage>) {
        var at = 0L; var list: List<Garage>? = null
    }
    private val SOURCES = listOf(
        Source(MapBox(49.50, 5.95, 49.72, 6.30), "https://www.vdl.lu/fr/parking/data.json", "VDL") { b, _ -> luxembourg(b) },
        Source(MapBox(50.95, 3.60, 51.15, 3.85), "https://data.stad.gent/api/explore/v2.1/catalog/datasets/bezetting-parkeergarages-real-time/records?limit=100", "Gent", ::ghent),
        Source(MapBox(46.20, 10.35, 47.10, 12.50), "https://mobility.api.opendatahub.com/v2/flat,node/ParkingStation/occupied,free/latest?limit=-1&where=sactive.eq.true", "Open Data Hub", ::southTyrol),
    )
    private const val KEEP_MS = 3 * 60_000L
    /** A count older than this isn't shown as live. (South Tyrol's are only sent when a car comes or goes.) */
    private const val LIVE_MS = 3 * 3600_000L

    fun covers(p: LL) = SOURCES.any { p in it.area }

    /** The car parks near [p], or null when they couldn't be fetched. Blocking. */
    fun near(p: LL): List<Garage>? {
        val s = SOURCES.firstOrNull { p in it.area } ?: return emptyList()
        synchronized(s) {
            val now = System.currentTimeMillis()
            if (now - s.at !in 0..KEEP_MS) {
                s.at = now
                s.list = try { s.read(Http.text(s.url, connectMs = 6000, readMs = 10_000, what = s.what), now) } catch (e: Exception) { softFail(e); null }
            }
            return s.list
        }
    }

    private fun rows(body: String, name: String): List<JSONObject> = JSONObject(body).optJSONArray(name)?.let { a -> (0 until a.length()).mapNotNull { a.optJSONObject(it) } } ?: emptyList()

    fun luxembourg(body: String): List<Garage> = rows(body, "parking").mapNotNull { x ->
        val c = x.optJSONObject("coords") ?: return@mapNotNull null
        val total = x.optInt("total"); if (total < 20) return@mapNotNull null
        val open = x.optInt("ouvert", 1) == 1
        val free = if (x.optInt("panne") == 1 || x.isNull("actuel")) null else if (x.optInt("complet") == 1) 0 else x.optInt("actuel").coerceIn(0, total)
        Garage("lu" + x.optString("id"), x.optString("title"), LL(c.optDouble("latitude"), c.optDouble("longitude")), total, free, open)
    }

    fun ghent(body: String, now: Long): List<Garage> = rows(body, "results").mapNotNull { x ->
        val c = x.optJSONObject("location") ?: return@mapNotNull null
        val total = x.optInt("totalcapacity"); if (total < 20) return@mapNotNull null
        val live = now - time(x.optString("lastupdate")) < LIVE_MS && !x.isNull("availablecapacity")
        val shut = x.optInt("temporaryclosed") == 1 || x.optInt("isopennow", 1) == 0
        Garage("ge" + x.optString("id").substringAfterLast('/') + x.optString("name"), x.optString("name"), LL(c.optDouble("lat"), c.optDouble("lon")), total,
            if (live) x.optInt("availablecapacity").coerceIn(0, total) else null, !(live && shut))
    }

    fun southTyrol(body: String, now: Long): List<Garage> = rows(body, "data").filter { it.has("scode") }.groupBy { it.optString("scode") }.mapNotNull { (code, l) ->
        val x = l[0]; val c = x.optJSONObject("scoordinate") ?: return@mapNotNull null
        val m = x.optJSONObject("smetadata"); val total = m?.optInt("capacity") ?: 0
        val name = (m?.optString(if (L.lang == "de") "name_de" else "name_it").orEmpty().ifBlank { x.optString("sname") }).removePrefix("Parcheggio ").trim()
        // (subscribers' spaces are listed as car parks of their own, and one for bicycles)
        if (total < 20 || name.endsWith("Privato") || name.endsWith("Bici")) return@mapNotNull null
        val fresh = l.filter { now - time(it.optString("mvalidtime").replace(' ', 'T')) < LIVE_MS }
        fun value(k: String) = fresh.firstOrNull { it.optString("tname") == k && !it.isNull("mvalue") }?.optInt("mvalue")
        val free = value("free") ?: value("occupied")?.let { total - it }
        Garage("st$code", name, LL(c.optDouble("y"), c.optDouble("x")), total, free?.coerceIn(0, total))
    }

    /** "2026-12-26T01:35:04+01:00" or "2026-12-26T00:40:01.000+0000"; 0 when unknown. */
    private fun time(s: String): Long = try { java.time.OffsetDateTime.parse(s.replace(Regex("([+-]\\d\\d)(\\d\\d)$"), "$1:$2")).toInstant().toEpochMilli() } catch (e: java.time.format.DateTimeParseException) { 0L }
}
