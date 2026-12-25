package com.headunit.launcher

import java.time.OffsetDateTime
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import org.json.JSONArray
import org.json.JSONObject

/**
 * Germany's official warnings besides the weather's: fires, hazardous substances, floods and the like, from the federal warning portal (the
 * source of the NINA app, no key). The lists and outlines are the same files for everyone, so where you are is never sent.
 */
internal object CivilWarnings {
    private const val BASE = "https://warnung.bund.de/api31/"
    /** (the weather service's own list is left out: [WeatherSources] has it) */
    private val LISTS = listOf("mowas", "biwapp", "katwarn", "lhp")
    private const val MOST = 120

    class Entry(val id: String, val version: Int, val level: Int, val title: String, val from: Long, val until: Long)

    private val outlines = java.util.concurrent.ConcurrentHashMap<String, List<List<LL>>>()

    private fun time(s: String): Long = try { OffsetDateTime.parse(s).toInstant().toEpochMilli() } catch (e: Exception) { 0L }

    /** The warnings of a list that are at least moderate and still on: hints about drinking water, early notices and all-clears are left out. */
    fun parseList(body: String, lang: String): List<Entry> {
        val a = JSONArray(body)
        return (0 until a.length()).mapNotNull { a.optJSONObject(it) }.mapNotNull { o ->
            val level = when (o.optString("severity")) { "Moderate" -> 2; "Severe" -> 3; "Extreme" -> 4; else -> 0 }
            if (level == 0 || o.optString("type") == "Cancel") return@mapNotNull null
            val t = o.optJSONObject("i18nTitle") ?: return@mapNotNull null
            val title = t.optString(lang).ifBlank { t.optString("de") }.trim().ifBlank { return@mapNotNull null }
            if (title.startsWith("Entwarnung", true)) return@mapNotNull null
            Entry(o.optString("id"), o.optInt("version"), level, title.take(120), time(o.optString("startDate")), time(o.optString("expiresDate")))
        }
    }

    /** The outer lines of the areas in a warning's GeoJSON. */
    fun parseOutlines(body: String): List<List<LL>> {
        val out = ArrayList<List<LL>>()
        fun ring(a: JSONArray?) { if (a != null) (0 until a.length()).mapNotNull { i -> a.optJSONArray(i)?.let { LL(it.optDouble(1), it.optDouble(0)) } }.takeIf { it.size >= 3 }?.let { out += it } }
        val fs = JSONObject(body).optJSONArray("features") ?: return out
        for (i in 0 until fs.length()) {
            val g = fs.optJSONObject(i)?.optJSONObject("geometry") ?: continue
            val c = g.optJSONArray("coordinates") ?: continue
            when (g.optString("type")) { "Polygon" -> ring(c.optJSONArray(0)); "MultiPolygon" -> for (k in 0 until c.length()) ring(c.optJSONArray(k)?.optJSONArray(0)) }
        }
        return out
    }

    /** The warnings whose area [line] goes through. Blocking; throws when none of the lists can be read. */
    fun along(line: List<LL>): List<WeatherWarning> {
        val now = System.currentTimeMillis()
        val lists = LISTS.map { l -> runCatching { parseList(Http.text("$BASE$l/mapData.json", connectMs = 6_000, readMs = 10_000, what = "NINA"), Lang.t("de", "en")) } }
        if (lists.all { it.isFailure }) lists.first().getOrThrow()
        val all = lists.flatMap { it.getOrDefault(emptyList()) }.filter { it.until == 0L || it.until > now }.sortedByDescending { it.level }.take(MOST)
        val pool = Executors.newFixedThreadPool(4)
        try {
            for (e in all) if (!outlines.containsKey(key(e))) pool.execute { try { outlines[key(e)] = parseOutlines(Http.text("${BASE}warnings/${e.id}.geojson", connectMs = 6_000, readMs = 10_000, what = "NINA")) } catch (x: Exception) { } }
            pool.shutdown(); pool.awaitTermination(25, TimeUnit.SECONDS)
        } finally { pool.shutdownNow() }
        outlines.keys.retainAll(all.map { key(it) }.toSet())
        return all.filter { e -> outlines[key(e)].orEmpty().any { o -> hits(line, o) } }
            // (a flood warning comes once for each stretch of river with the same words: said once)
            .distinctBy { it.title }.map { WeatherWarning("civil-" + it.id, it.title, it.level, "", it.from, it.until, civil = true) }
    }
    private fun key(e: Entry) = "${e.id}/${e.version}"

    /** Whether the way touches the area: one of its points, or a point every 500 m between them, is inside. */
    fun hits(line: List<LL>, o: List<LL>): Boolean {
        val s = o.minOf { it.lat }; val n = o.maxOf { it.lat }; val w = o.minOf { it.lon }; val e = o.maxOf { it.lon }
        fun inside(p: LL) = p.lat in s..n && p.lon in w..e && WeatherSources.inside(p, o)
        if (line.any(::inside)) return true
        for (i in 1 until line.size) {
            val a = line[i - 1]; val b = line[i]
            val k = (Geo.dist(a, b) / 500.0).toInt().coerceIn(0, 40)
            for (j in 1 until k) { val f = j.toDouble() / k; if (inside(LL(a.lat + (b.lat - a.lat) * f, a.lon + (b.lon - a.lon) * f))) return true }
        }
        return false
    }
}
