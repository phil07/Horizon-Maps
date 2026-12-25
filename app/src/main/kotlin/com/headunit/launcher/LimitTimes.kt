package com.headunit.launcher

import org.json.JSONObject

/**
 * Limits for certain hours ("30 @ (22:00-06:00)"), which the speed limit files ([OfflineLimits], [LimitFiles]) leave out: OpenStreetMap is
 * asked for just those, a few kilometres round you at a time, and they are added to the files' roads. Never waited for: until they are
 * here, or with no signal, the roads stay as they are.
 */
internal object LimitTimes {
    private const val REACH = 4000
    private const val AGAIN = 2500.0
    private val KEYS = listOf("maxspeed:conditional", "maxspeed:forward:conditional", "maxspeed:backward:conditional")

    @Volatile private var known: Map<Long, JSONObject> = emptyMap()
    @Volatile private var at: LL? = null
    @Volatile private var retryAt = 0L
    private var fails = 0
    private val busy = java.util.concurrent.atomic.AtomicBoolean(false)
    private val net by lazy { java.util.concurrent.Executors.newSingleThreadExecutor { r -> Thread(r, "limit-times").apply { isDaemon = true; priority = Thread.MIN_PRIORITY } } }

    /** Asks for those round [p] when they aren't here yet. */
    fun around(p: LL) {
        if (at?.let { Geo.dist(it, p) < AGAIN } == true || android.os.SystemClock.elapsedRealtime() < retryAt || !busy.compareAndSet(false, true)) return
        try {
            net.execute {
                try {
                    known = read(Overpass.query(String.format(java.util.Locale.US, "[out:json][timeout:20];way(around:%d,%.3f,%.3f)[\"highway\"][~\"^maxspeed(:forward|:backward)?:conditional$\"~\".\"];out tags;", REACH, p.lat, p.lon), 8000, 22000, 2))
                    at = p; fails = 0
                } catch (e: Exception) {
                    // (30 s, 1, 2 … up to 8 minutes)
                    retryAt = android.os.SystemClock.elapsedRealtime() + (30_000L shl minOf(fails++, 4))
                } finally { busy.set(false) }
            }
        } catch (e: Exception) { busy.set(false) }
    }

    internal fun read(els: org.json.JSONArray): Map<Long, JSONObject> = (0 until els.length()).mapNotNull { els.optJSONObject(it) }
        .filter { it.optString("type") == "way" && it.has("tags") }.associate { it.getLong("id") to it.getJSONObject("tags") }

    /** [ways] with their limits for certain hours, where [times] has them. */
    fun dress(ways: List<Overpass.Way>, times: Map<Long, JSONObject> = known): List<Overpass.Way> {
        if (times.isEmpty() || ways.none { it.id in times }) return ways
        return ways.map { w ->
            val more = times[w.id] ?: return@map w
            val t = JSONObject(w.tags.toString())
            for (k in KEYS) more.optString(k).let { if (it.isNotBlank()) t.put(k, it) }
            Overpass.Way(w.id, t, w.g)
        }
    }
}
