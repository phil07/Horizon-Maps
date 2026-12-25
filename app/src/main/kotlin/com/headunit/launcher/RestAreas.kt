package com.headunit.launcher

import org.json.JSONObject

/** Germany's motorway rest areas from the Autobahn GmbH (no key): how many cars and lorries they have room for, and what there is. */
internal object RestAreas {
    class Area(val name: String, val pos: LL, val cars: Int?, val lorries: Int?, val has: Set<String>) {
        /** "75 Pkw · 42 Lkw · WC · Restaurant" */
        fun text(): String = listOfNotNull(cars?.let { "$it " + Lang.t("Pkw", "cars") }, lorries?.let { "$it " + Lang.t("Lkw", "lorries") },
            if ("wc" in has) "WC" else null, if ("food" in has) "Restaurant" else null, if ("fuel" in has) Lang.t("Tankstelle", "Fuel") else null,
            if ("shower" in has) Lang.t("Dusche", "Shower") else null, if ("play" in has) Lang.t("Spielplatz", "Playground") else null,
            if ("dump" in has) Lang.t("Entsorgung", "Waste disposal") else null).joinToString(" · ")
    }

    private const val KEEP_MS = 24 * 3600_000L
    private class Kept(val at: Long, val areas: List<Area>)
    private val kept = java.util.concurrent.ConcurrentHashMap<String, Kept>()

    /** The rest areas of motorway [road] ("A3"), kept for a day. Blocking, never throws. */
    fun of(road: String): List<Area> {
        val now = System.currentTimeMillis(); val had = kept[road]
        if (had != null && now - had.at in 0..KEEP_MS) return had.areas
        return try { parse(Http.text("https://verkehr.autobahn.de/o/autobahn/$road/services/parking_lorry", connectMs = 6_000, readMs = 12_000, what = "Autobahn")).also { kept[road] = Kept(now, it) } }
        catch (e: Exception) { had?.areas ?: emptyList() }
    }

    fun parse(body: String): List<Area> {
        val a = JSONObject(body).optJSONArray("parking_lorry") ?: return emptyList()
        return (0 until a.length()).mapNotNull { a.optJSONObject(it) }.mapNotNull { o ->
            if (o.optString("isBlocked") == "true") return@mapNotNull null
            val c = o.optJSONObject("coordinate") ?: return@mapNotNull null
            val pos = LL(c.optDouble("lat"), c.optDouble("long")); if (pos.lat.isNaN() || pos.lon.isNaN()) return@mapNotNull null
            val d = o.optJSONArray("description")?.let { x -> (0 until x.length()).map { x.optString(it) } }.orEmpty()
            fun room(w: String) = d.firstNotNullOfOrNull { Regex("$w\\D*(\\d+)", RegexOption.IGNORE_CASE).find(it)?.groupValues?.get(1)?.toIntOrNull() }?.takeIf { it > 0 }
            val icons = o.optJSONArray("lorryParkingFeatureIcons")?.let { x -> (0 until x.length()).map { x.optJSONObject(it)?.optString("description").orEmpty() } }.orEmpty()
            val has = HashSet<String>()
            for (i in icons) {
                if (i.startsWith("Toilette", true) || i.contains("Toilettenkabine", true)) has += "wc"
                if (i.contains("Raststätte", true) || i.contains("Restaurant", true)) has += "food"
                if (i.startsWith("Tankstelle", true)) has += "fuel"
                if (i.startsWith("Dusche", true)) has += "shower"
                if (i.startsWith("Spielplatz", true)) has += "play"
                if (i.startsWith("Abwasser", true)) has += "dump"
            }
            Area(o.optString("subtitle").trim().ifBlank { Lang.t("Rastplatz", "Rest area") }, pos, room("PKW"), room("LKW"), has)
        }
    }

    /** Whether [p] is on the right-hand side of the route at [at] metres (the other side of the motorway can't be reached), [off] metres from it. */
    fun onOurSide(r: Route, p: LL, at: Double, off: Double): Boolean {
        if (off < 20.0) return true
        val a = r.at(maxOf(0.0, at - 60.0)); val b = r.at(minOf(r.len, at + 60.0))
        val k = Math.cos(Math.toRadians(a.lat))
        return (b.lon - a.lon) * k * (p.lat - a.lat) - (b.lat - a.lat) * (p.lon - a.lon) * k < 0
    }

    /**
     * [found] along the route [r] with what is known about each, and with the ones nobody else had. [full]: only those with something to eat or
     * a fuel station are added; [lorry]: only those with room for lorries.
     */
    fun merge(found: List<Nearby>, areas: List<Area>, r: Route, progress: Double, reach: Double, full: Boolean, lorry: Boolean): List<Nearby> {
        val here = areas.mapNotNull { a ->
            val (at, off) = RouteExtras.project(r, a.pos, 450.0, progress) ?: return@mapNotNull null
            if (at < progress - 100.0 || at > progress + reach || !onOurSide(r, a.pos, at, off)) null else a to at
        }
        val used = HashSet<Area>()
        val out = found.map { n ->
            val a = here.filter { it.first !in used && Geo.dist(it.first.pos, n.place.pos) < 500.0 }.minByOrNull { Geo.dist(it.first.pos, n.place.pos) }?.first ?: return@map n
            used += a
            n.copy(extra = listOf(n.extra, a.text()).filter { it.isNotBlank() }.joinToString(" · "))
        }
        return out + here.filter { (a, _) -> a !in used && (!full || "food" in a.has || "fuel" in a.has) && (!lorry || a.lorries != null) }
            .map { (a, at) -> Nearby(Place(a.name, "", a.pos), maxOf(0.0, at - progress), a.text(), detourMin = 0, ahead = true) }
    }
}
