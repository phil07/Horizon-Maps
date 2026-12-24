package com.headunit.launcher

import android.content.Context
import org.json.JSONArray
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.util.zip.GZIPInputStream

/**
 * Clean Air Zones, ULEZ, low emission zones and charging zones all over the world, Germany's Umweltzonen among them, from OpenStreetMap,
 * put in one small file by the original project. Downloaded once and refreshed monthly; only as good as the map data.
 */
object Zones {
    class Zone(val name: String, val rings: List<List<LL>>, /** The country, where known: "GB" (a charge may apply), "DE" (only with the green sticker) or another. */ val cc: String = "GB") {
        val umwelt: Boolean get() = cc == "DE"
        val minLat = rings.minOf { r -> r.minOf { it.lat } }
        val maxLat = rings.maxOf { r -> r.maxOf { it.lat } }
        val minLon = rings.minOf { r -> r.minOf { it.lon } }
        val maxLon = rings.maxOf { r -> r.maxOf { it.lon } }
    }

    @Volatile private var cache: List<Zone>? = null
    private val lock = Any()
    /** Counts finished downloads, so a tap on Update during the automatic one waits for it rather than starting a second. */
    @Volatile private var done = 0
    @Volatile var status = ""

    private fun file(ctx: Context) = File(ctx.filesDir, "zones-world.json")
    /** Britain's and Germany's only, from an older version of the app: used until the new list has come. */
    private fun older(ctx: Context) = File(ctx.filesDir, "zones2.json")

    /** The zones known on this device (empty until the first download has worked). */
    fun all(ctx: Context): List<Zone> {
        cache?.let { return it }
        val f = file(ctx).takeIf { it.exists() } ?: older(ctx)
        if (!f.exists()) return emptyList()
        val out = try { read(f.readText()) } catch (e: Exception) { softFail(e); emptyList() }
        cache = out
        status = summary(out)
        return out
    }

    internal fun read(text: String): List<Zone> {
        val out = ArrayList<Zone>()
        val a = JSONArray(text)
        for (i in 0 until a.length()) {
            val o = a.getJSONObject(i)
            val rs = o.getJSONArray("r")
            val rings = (0 until rs.length()).map { k ->
                val pa = rs.getJSONArray(k)
                (0 until pa.length() / 2).map { j -> LL(pa.getDouble(j * 2), pa.getDouble(j * 2 + 1)) }
            }.filter { it.size >= 4 }
            if (rings.isNotEmpty()) out += Zone(o.optString("n").ifBlank { L.t("Low emission zone") }, rings, country(rings[0]))
        }
        return out
    }

    private fun country(r: List<LL>): String {
        val mid = LL(r.sumOf { it.lat } / r.size, r.sumOf { it.lon } / r.size)
        return Countries.at(mid) ?: if (mid.lat in 49.8..60.9 && mid.lon in -8.7..1.9) "GB" else ""
    }

    /**
     * "3 zones: London, Birmingham, Bristol": each zone's name once. One zone is often mapped as several areas with the same name
     * (an inner and an outer ring, or pieces of one city), which used to list the same name again and again (desko1973, #634).
     */
    fun summary(zones: List<Zone>): String {
        val names = zones.map { it.name.trim() }.filter { it.isNotEmpty() }.distinct()
        if (zones.isEmpty()) return L.t("No zones found in the map data")
        val n = if (names.isEmpty()) zones.size else names.size
        return L.t("{0} zones: {1}", n, names.joinToString(", ").take(200))
    }

    fun needsRefresh(ctx: Context): Boolean {
        val f = file(ctx)
        return !f.exists() || System.currentTimeMillis() - f.lastModified() > 30L * 86_400_000L
    }

    /**
     * The zones that matter for this car. German ones let in every vehicle with the green sticker, so they only count without one
     * (Settings), and not for motorcycles, which need none.
     */
    fun mine(ctx: Context, prefs: Prefs): List<Zone> =
        if (prefs.b(PreferenceKeys.GREEN_STICKER, false) || Vehicle.isMotorbike(prefs)) all(ctx).filter { !it.umwelt } else all(ctx)

    /** Those of [zones] a route from [a] to [b] could go through: the ones near the line between them, the nearest first. */
    fun between(zones: List<Zone>, a: LL, b: LL, max: Int = 12): List<Zone> {
        val pad = 0.25
        val s = minOf(a.lat, b.lat) - pad; val n = maxOf(a.lat, b.lat) + pad; val w = minOf(a.lon, b.lon) - pad; val e = maxOf(a.lon, b.lon) + pad
        val kx = Math.cos(Math.toRadians((a.lat + b.lat) / 2)); val dx = (b.lon - a.lon) * kx; val dy = b.lat - a.lat; val len = dx * dx + dy * dy
        fun off(z: Zone): Double {
            val x = ((z.minLon + z.maxLon) / 2 - a.lon) * kx; val y = (z.minLat + z.maxLat) / 2 - a.lat
            val t = if (len <= 0.0) 0.0 else ((x * dx + y * dy) / len).coerceIn(0.0, 1.0)
            return Math.hypot(x - t * dx, y - t * dy)
        }
        return zones.filter { it.maxLat > s && it.minLat < n && it.maxLon > w && it.minLon < e }.sortedBy { off(it) }.take(max)
    }

    /** Downloads the list (blocking: call it off the main thread). */
    fun fetch(ctx: Context) {
        val seen = done
        synchronized(lock) {
            if (done != seen) return   // one finished while we waited: its result stands
            try {
                // the first try can fail while the map servers are busy and the second works (desko1973, #568), so try once more by itself
                try { download(ctx) } catch (e: Exception) { Thread.sleep(5000); download(ctx) }
            } catch (e: Exception) {
                status = L.t("Zone download failed: {0}", (e.message ?: e.javaClass.simpleName).take(120))
            } finally { done++ }
        }
    }

    private fun download(ctx: Context) {
        Net.check()
        val c = URL(BuildConfig.SEARCH_FILES.trim().trimEnd('/') + "/zones/world.json.gz").openConnection() as HttpURLConnection
        val text = try {
            c.connectTimeout = 15_000; c.readTimeout = 30_000; c.setRequestProperty("User-Agent", "HorizonNav/1.0"); c.setRequestProperty("Accept-Encoding", "identity")
            if (c.responseCode != 200) throw IOException("HTTP ${c.responseCode}")
            GZIPInputStream(c.inputStream).use { String(it.readBytes(), Charsets.UTF_8) }
        } finally { c.disconnect() }
        val l = read(text); if (l.isEmpty()) throw IOException("empty")
        val part = File(ctx.filesDir, "zones-world.part"); part.writeText(text)
        if (!part.renameTo(file(ctx))) throw IOException("not saved")
        older(ctx).delete()
        cache = l
        status = summary(l)
    }

    fun inside(z: Zone, p: LL): Boolean {
        if (p.lat < z.minLat || p.lat > z.maxLat || p.lon < z.minLon || p.lon > z.maxLon) return false
        var inside = false
        for (r in z.rings) {
            var j = r.size - 1
            for (i in r.indices) {
                val a = r[i]; val b = r[j]
                if ((a.lat > p.lat) != (b.lat > p.lat) && p.lon < (b.lon - a.lon) * (p.lat - a.lat) / (b.lat - a.lat) + a.lon) inside = !inside
                j = i
            }
        }
        return inside
    }

    /** Where a route goes into each zone: (zone, metres from the route start). A route that starts inside a zone counts as entering it at 0. */
    fun entries(r: Route, zones: List<Zone>): List<Pair<Zone, Double>> {
        if (zones.isEmpty() || r.pts.size < 2) return emptyList()
        var minLat = 90.0; var maxLat = -90.0; var minLon = 180.0; var maxLon = -180.0
        for (p in r.pts) { if (p.lat < minLat) minLat = p.lat; if (p.lat > maxLat) maxLat = p.lat; if (p.lon < minLon) minLon = p.lon; if (p.lon > maxLon) maxLon = p.lon }
        val out = ArrayList<Pair<Zone, Double>>()
        for (z in zones) {
            if (z.maxLat < minLat || z.minLat > maxLat || z.maxLon < minLon || z.minLon > maxLon) continue
            var last = -1e9
            var wasIn = false
            for (i in r.pts.indices) {
                if (r.cum[i] - last < 150.0 && i != r.pts.size - 1) continue
                last = r.cum[i]
                val inZ = inside(z, r.pts[i])
                if (inZ && !wasIn) { out += z to r.cum[i]; break }
                wasIn = inZ
            }
        }
        return out.sortedBy { it.second }
    }
}
