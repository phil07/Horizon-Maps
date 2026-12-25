package com.headunit.launcher

import org.json.JSONObject
import java.io.IOException

/**
 * The heights along a route, for the battery estimate (climbing costs, going down gives some back). From free elevation tiles, which are
 * kept on the device ([ElevationTiles]), else from Open-Meteo's elevation service (free, no key, about 90 m grid).
 */
object Elevation {
    class Profile(val off: DoubleArray, val h: DoubleArray)

    /** Where along [len] metres to look: about every [gap] m, at most [max] points (spread further apart on a long route). */
    fun sampleOffsets(len: Double, max: Int, gap: Double = 500.0): DoubleArray {
        if (len <= 0.0) return DoubleArray(0)
        val step = maxOf(gap, len / (max - 1))
        val n = (len / step).toInt() + 1
        return DoubleArray(n + 1) { i -> if (i == n) len else i * step }.distinct().toDoubleArray()
    }

    /**
     * The height profile of a route of [len] metres ([at]: a point and its direction at a distance along it), or null when no service answered. The
     * heights are smoothed over about 1.5 km, so the grid's bumps (a bridge, a cutting) are not taken for hills. With [online] false only
     * what is kept on the device is used.
     */
    fun along(len: Double, online: Boolean = true, at: (Double) -> LL): Profile? {
        val fine = sampleOffsets(len, 1500, 200.0)
        if (fine.size < 2) return null
        try { ElevationTiles.heights(fine.map(at), online)?.let { return Profile(fine, smooth(it, fine)) } } catch (e: Exception) { softFail(e) }
        if (!online) return null
        val offs = sampleOffsets(len, 400)
        if (offs.size < 2) return null
        val pts = offs.map(at)
        val h = try { openMeteo(pts) } catch (e: Exception) { null }
            ?: return null
        // steep stretches (more than 40 m up or down between two points far apart, as on a long route): asked again every ~250 m
        // there, in one extra request of at most 100 points, so a pass or a long climb is measured and not just its two ends
        val extra = refineOffsets(offs, h, 100)
        if (extra.isNotEmpty()) try {
            val eh = openMeteo(extra.map(at))
            val (o3, h3) = merge(offs, h, extra, eh)
            return Profile(o3, smooth(h3, o3))
        } catch (e: Exception) { /* keep the coarser profile */ }
        return Profile(offs, smooth(h, offs))
    }

    /** Extra offsets about every 250 m in the gaps whose height changes by more than [minRise] m, steepest gaps first, at most [max]. */
    internal fun refineOffsets(offs: DoubleArray, h: DoubleArray, max: Int, minRise: Double = 40.0, step: Double = 250.0): DoubleArray {
        val gaps = (0 until offs.size - 1).filter { offs[it + 1] - offs[it] > step * 1.5 && kotlin.math.abs(h[it + 1] - h[it]) > minRise }
            .sortedByDescending { kotlin.math.abs(h[it + 1] - h[it]) }
        val out = ArrayList<Double>()
        for (i in gaps) {
            val n = ((offs[i + 1] - offs[i]) / step).toInt()
            val add = (1 until n).map { offs[i] + (offs[i + 1] - offs[i]) * it / n }
            if (out.size + add.size > max) break
            out.addAll(add)
        }
        return out.sorted().toDoubleArray()
    }

    /** The two sets of offsets and heights as one, sorted along the route. */
    internal fun merge(o1: DoubleArray, h1: DoubleArray, o2: DoubleArray, h2: DoubleArray): Pair<DoubleArray, DoubleArray> {
        val all = (o1.indices.map { o1[it] to h1[it] } + o2.indices.map { o2[it] to h2[it] }).sortedBy { it.first }
        return all.map { it.first }.toDoubleArray() to all.map { it.second }.toDoubleArray()
    }

    /** Heights for [pts], 100 per request (the service's limit). */
    private fun openMeteo(pts: List<LL>): DoubleArray {
        val out = DoubleArray(pts.size)
        var i = 0
        while (i < pts.size) {
            val chunk = pts.subList(i, minOf(pts.size, i + 100))
            val lat = chunk.joinToString(",") { String.format(java.util.Locale.US, "%.5f", it.lat) }
            val lon = chunk.joinToString(",") { String.format(java.util.Locale.US, "%.5f", it.lon) }
            val arr = JSONObject(Http.text("https://api.open-meteo.com/v1/elevation?latitude=$lat&longitude=$lon", connectMs = 8000, readMs = 12000, what = "open-meteo elevation")).getJSONArray("elevation")
            if (arr.length() != chunk.size) throw IOException("short answer")
            for (k in chunk.indices) {
                val v = arr.optDouble(k, Double.NaN)
                if (v.isNaN() || v < -500 || v > 9000) throw IOException("bad height")
                out[i + k] = v
            }
            i += chunk.size
        }
        return out
    }

    /** Each height as the average of the heights within 750 m either side. */
    fun smooth(h: DoubleArray, off: DoubleArray): DoubleArray = DoubleArray(h.size) { i ->
        var s = 0.0; var n = 0
        for (j in h.indices) if (kotlin.math.abs(off[j] - off[i]) <= 750.0) { s += h[j]; n++ }
        if (n == 0) h[i] else s / n
    }
}
