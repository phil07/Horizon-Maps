package com.headunit.launcher

/**
 * Which country a place lies in, without asking anyone: Europe's outlines, simplified (Natural Earth, public domain, about half a
 * kilometre accurate at the borders, coarser at the coasts).
 */
internal object Countries {
    private class Outline(val cc: String, val a: DoubleArray, val box: MapBox)

    /** The outlines as lat, lon pairs, the smallest first: a small country inside a bigger one is found before it. */
    private val outlines: List<Outline> by lazy {
        // (the full path: the class is renamed in the finished app, the file isn't)
        val text = try { Countries::class.java.getResourceAsStream("/com/headunit/launcher/country_borders.txt")?.bufferedReader()?.use { it.readText() } } catch (e: Exception) { softFail(e); null } ?: ""
        text.lineSequence().filter { it.length > 3 && !it.startsWith("#") }.map { line ->
            val parts = line.trim().split(' ')
            val a = DoubleArray((parts.size - 1) * 2)
            for (k in 1 until parts.size) { val (la, lo) = parts[k].split(','); a[2 * k - 2] = la.toDouble(); a[2 * k - 1] = lo.toDouble() }
            var s = 90.0; var n = -90.0; var w = 180.0; var e = -180.0
            for (i in a.indices step 2) { s = minOf(s, a[i]); n = maxOf(n, a[i]); w = minOf(w, a[i + 1]); e = maxOf(e, a[i + 1]) }
            Outline(parts[0], a, MapBox(s, w, n, e))
        }.toList()
    }

    /** The country [p] lies in, or null (at sea, or outside Europe). [margin]: only when at least that many metres inside. */
    fun at(p: LL, margin: Double = 0.0): String? {
        val o = outlines.firstOrNull { p in it.box && inside(it.a, p.lat, p.lon) }
        if (margin > 0.0) return o?.cc?.takeIf { edgeDist(o.a, p) >= margin }
        // (harbour towns and islands like Copenhagen and Venice can fall just outside a simplified coast)
        return (o ?: outlines.filter { p in it.box.grown(0.1) }.minByOrNull { edgeDist(it.a, p) }?.takeIf { edgeDist(it.a, p) < COAST_M })?.cc
    }

    private const val COAST_M = 8000.0

    /** A country the route is in from [off] metres on. */
    data class Part(val cc: String, val off: Double)

    /** The outlines aren't exact: a route only counts as in another country this far inside, so a road along the border doesn't. */
    const val INSIDE_M = 1500.0

    /** The countries [r] goes through, in order, the one it starts in first. */
    fun along(r: Route): List<Part> {
        val out = ArrayList<Part>()
        var off = 0.0
        while (off <= r.len && r.pts.isNotEmpty()) {
            at(r.at(off), INSIDE_M)?.let { if (it != out.lastOrNull()?.cc) out += Part(it, off) }
            off += 500.0
        }
        // (a start or an end right by the border isn't far enough inside to count above)
        if (r.pts.isNotEmpty()) {
            at(r.pts.first())?.let { if (it != out.firstOrNull()?.cc) out.add(0, Part(it, 0.0)) }
            at(r.pts.last())?.let { if (it != out.lastOrNull()?.cc) out += Part(it, r.len) }
        }
        return out
    }

    fun name(cc: String): String = java.util.Locale("", cc).getDisplayCountry(L.locale).ifBlank { cc }

    /** Metres from [p] to the nearest point of the outline [a]. */
    private fun edgeDist(a: DoubleArray, p: LL): Double {
        val kx = 111_320.0 * Math.cos(Math.toRadians(p.lat)); val ky = 110_574.0
        var best = Double.MAX_VALUE
        val n = a.size / 2
        for (i in 0 until n) {
            val j = (i + 1) % n
            val ax = (a[2 * i + 1] - p.lon) * kx; val ay = (a[2 * i] - p.lat) * ky
            val bx = (a[2 * j + 1] - p.lon) * kx; val by = (a[2 * j] - p.lat) * ky
            val dx = bx - ax; val dy = by - ay
            val l2 = dx * dx + dy * dy
            val t = if (l2 > 0) (-(ax * dx + ay * dy) / l2).coerceIn(0.0, 1.0) else 0.0
            best = minOf(best, Math.hypot(ax + dx * t, ay + dy * t))
        }
        return best
    }

    private fun inside(a: DoubleArray, lat: Double, lon: Double): Boolean {
        var c = false
        val n = a.size / 2
        var j = n - 1
        for (i in 0 until n) {
            val yi = a[2 * i]; val xi = a[2 * i + 1]; val yj = a[2 * j]; val xj = a[2 * j + 1]
            if ((yi > lat) != (yj > lat) && lon < (xj - xi) * (lat - yi) / (yj - yi) + xi) c = !c
            j = i
        }
        return c
    }
}
