package com.headunit.launcher

import org.json.JSONObject

/** New South Wales: accidents, hazards, floods, fires, closures and roadworks from Transport for NSW's Live Traffic (CC BY 4.0, no key). */
internal object NswRoads : RoadFeed {
    val AREA = MapBox(-37.6, 140.9, -28.1, 153.7)
    private const val BASE = "https://www.livetraffic.com/traffic/hazards/"
    private val FILES = listOf("incident", "roadwork", "flood", "fire")
    private var kept: List<Incident> = emptyList(); private var at = 0L

    override fun near(ctx: android.content.Context, minLon: Double, minLat: Double, maxLon: Double, maxLat: Double) =
        all().filter { i -> i.pts.any { it.lat in minLat..maxLat && it.lon in minLon..maxLon } }

    @Synchronized
    private fun all(): List<Incident> {
        val now = System.currentTimeMillis()
        if (now - at !in 0..5 * 60_000L) {
            at = now
            kept = FILES.flatMap { f -> try { parse(Http.text("$BASE$f-open.json", connectMs = 8_000, what = "Live Traffic NSW"), now) } catch (e: Exception) { softFail(e); emptyList() } }
        }
        return kept
    }

    fun parse(body: String, now: Long): List<Incident> {
        val a = JSONObject(body).optJSONArray("features") ?: return emptyList()
        return (0 until a.length()).mapNotNull { a.optJSONObject(it) }.flatMap { f ->
            val p = f.optJSONObject("properties") ?: return@flatMap emptyList()
            if (p.optBoolean("ended") || p.optLong("start", 0L) > now || p.optLong("end", Long.MAX_VALUE) < now) return@flatMap emptyList()
            val lines = p.optJSONArray("encodedPolylines").items().map { decode(it.optString("coords")) }.filter { it.size >= 2 }
            val shut = p.optJSONArray("roads").items().any { r -> r.optJSONArray("impactedLanes").items().any { it.optString("extent") == "Closed" } } ||
                p.optJSONArray("periods").items().any { it.optString("roadextent") == "Closed" && it.optString("startTime") == "all day" && it.optString("fromDay") == "Every Day" }
            val c = f.optJSONObject("geometry")?.optJSONArray("coordinates") ?: return@flatMap emptyList()
            val spot = listOf(LL(c.optDouble(1), c.optDouble(0)))
            val road = p.optJSONArray("roads").items().firstOrNull()?.optString("mainStreet").orEmpty()
            // (without its line a closure can't be told from one on a side street, so it is shown but doesn't change the route)
            val cat = if (shut && lines.isNotEmpty()) "roadClosed" else kind(p.optString("mainCategory")) ?: if (shut) "danger" else return@flatMap emptyList()
            val text = listOf(p.optString("mainCategory").lowercase().replaceFirstChar { it.uppercase() }, if (shut) "road closed" else "", road).filter { it.isNotBlank() }.joinToString(", ")
            (if (cat == "roadClosed") lines else listOf(spot)).mapIndexed { i, l -> Incident("nsw-${f.optString("id")}-$i", cat, text, 0, l, until = p.optLong("end", 0L) / 1000) }
        }
    }

    /** The app's kind, or null for what it leaves out (ferries, tracks for off-road cars, load limits). */
    fun kind(category: String): String? = category.uppercase().let { c -> when {
        "FERRY" in c || "4WD" in c -> null
        "CRASH" in c -> "accident"
        "BREAKDOWN" in c -> "breakdown"
        "ROADWORK" in c -> "roadWorks"
        "HEAVY TRAFFIC" in c || "CONGESTION" in c -> "jam"
        "HAZARD" in c || "FLOOD" in c || "FIRE" in c || "LANDSLIDE" in c || "ADVERSE WEATHER" in c || "TRAFFIC LIGHTS" in c -> "danger"
        else -> null
    } }

    private fun org.json.JSONArray?.items(): List<JSONObject> = if (this == null) emptyList() else (0 until length()).mapNotNull { optJSONObject(it) }

    /** Google's packed lines (five decimals). */
    fun decode(s: String): List<LL> {
        val out = ArrayList<LL>(); var i = 0; var la = 0; var lo = 0
        fun next(): Int? {
            var v = 0; var shift = 0
            while (i < s.length) { val b = s[i++].code - 63; v = v or ((b and 31) shl shift); shift += 5; if (b < 32) return if (v and 1 == 1) (v shr 1).inv() else v shr 1 }
            return null
        }
        while (i < s.length) { la += next() ?: break; lo += next() ?: break; out += LL(la / 1e5, lo / 1e5) }
        return out
    }
}
