package com.headunit.launcher

/**
 * Streets closed to studded tyres (Settings > Routes > Avoid, original #673). OpenStreetMap has no tag for it, so they are listed
 * here: Stockholm's from the city's own rules (trafik.stockholm, December 2026, with the streets added in October 2027),
 * Gothenburg's and Uppsala's from what those cities published. Crossing them is allowed, driving along them is not. The lines are the
 * middles of the streets, from OpenStreetMap.
 */
internal object StuddedBans {
    /** [from]: the first day it applies, as 20271001 (0 = already). */
    private class Row(val from: Int, val text: String) {
        val pts: List<LL> by lazy { text.split(' ').map { p -> p.split(',').let { LL(it[0].toDouble(), it[1].toDouble()) } } }
    }

    /** One stretch of a route along a closed street: from [start] to [end] metres along it, and its [middle]. */
    class Hit(val start: Double, val end: Double, val middle: LL)

    /** This far from the street's middle still counts as on it (both carriageways of a wide one). */
    private const val NEAR_M = 22.0
    /** Shorter than this is crossing it, not driving along it. */
    private const val ALONG_M = 45.0

    /** A gap this short, at a junction or where the lanes part, doesn't end it. */
    private const val GAP_M = 40.0

    /** The box round a stretch that a route is kept out of, metres each way: small, so the streets crossing it stay open. */
    const val BOX_M = 9.0

    /**
     * Where [r] runs along a closed street on [day] (20261223), in order. A stretch at the very start or end of the trip is left out:
     * there is no other way to a door on that street.
     */
    fun along(r: Route, day: Int): List<Hit> {
        val out = ArrayList<Hit>()
        if (r.pts.size < 2 || r.cum.size != r.pts.size) return out
        for (row in ROWS) {
            if (row.from > day) continue
            val line = row.pts
            val la0 = line.minOf { it.lat } - 0.001; val la1 = line.maxOf { it.lat } + 0.001
            val lo0 = line.minOf { it.lon } - 0.002; val lo1 = line.maxOf { it.lon } + 0.002
            var from = -1.0; var to = -1.0
            fun close() {
                if (from >= 0.0 && to - from >= ALONG_M && from > 100.0 && to < r.len - 100.0) out += Hit(from, to, at(r, (from + to) / 2.0))
                from = -1.0
            }
            for (i in 0 until r.pts.size - 1) {
                val a = r.pts[i]; val b = r.pts[i + 1]
                if (maxOf(a.lat, b.lat) < la0 || minOf(a.lat, b.lat) > la1 || maxOf(a.lon, b.lon) < lo0 || minOf(a.lon, b.lon) > lo1) { close(); continue }
                val seg = r.cum[i + 1] - r.cum[i]
                val n = Math.ceil(seg / 10.0).toInt().coerceAtLeast(1)
                val way = Geo.bearing(a, b)
                for (k in 0 until n) {
                    val t = k / n.toDouble()
                    val p = LL(a.lat + (b.lat - a.lat) * t, a.lon + (b.lon - a.lon) * t)
                    if (seg > 0.5 && on(line, p, way)) { if (from < 0.0) from = r.cum[i] + seg * t; to = r.cum[i] + seg * (k + 1) / n }
                    else if (seg > 0.5 && from >= 0.0 && r.cum[i] + seg * t - to > GAP_M) close()
                }
            }
            close()
        }
        return out.sortedBy { it.start }
    }

    private fun at(r: Route, m: Double): LL {
        val i = r.cum.indexOfFirst { it >= m }.coerceAtLeast(1)
        val a = r.pts[i - 1]; val b = r.pts[i]; val span = r.cum[i] - r.cum[i - 1]
        val t = if (span > 0.0) ((m - r.cum[i - 1]) / span).coerceIn(0.0, 1.0) else 0.0
        return LL(a.lat + (b.lat - a.lat) * t, a.lon + (b.lon - a.lon) * t)
    }

    /** [p] is on [line], going along it ([way], either direction) rather than across. */
    private fun on(line: List<LL>, p: LL, way: Double): Boolean {
        val kx = 111_320.0 * Math.cos(Math.toRadians(p.lat)); val ky = 110_540.0
        for (i in 0 until line.size - 1) {
            val ax = (line[i].lon - p.lon) * kx; val ay = (line[i].lat - p.lat) * ky
            val dx = (line[i + 1].lon - line[i].lon) * kx; val dy = (line[i + 1].lat - line[i].lat) * ky
            val l2 = dx * dx + dy * dy
            val t = if (l2 > 0.0) (-(ax * dx + ay * dy) / l2).coerceIn(0.0, 1.0) else 0.0
            if (Math.hypot(ax + dx * t, ay + dy * t) > NEAR_M) continue
            val turn = Math.abs(((Geo.bearing(line[i], line[i + 1]) - way) % 180.0 + 180.0) % 180.0)
            if (minOf(turn, 180.0 - turn) < 35.0) return true
        }
        return false
    }

    /** The box to keep out of for [h]: south-west and north-east corners. */
    fun box(h: Hit): Pair<LL, LL> {
        val la = BOX_M / 110_540.0; val lo = BOX_M / (111_320.0 * Math.cos(Math.toRadians(h.middle.lat)))
        return LL(h.middle.lat - la, h.middle.lon - lo) to LL(h.middle.lat + la, h.middle.lon + lo)
    }

    fun today(): Int = java.util.Calendar.getInstance().let { it.get(java.util.Calendar.YEAR) * 10000 + (it.get(java.util.Calendar.MONTH) + 1) * 100 + it.get(java.util.Calendar.DAY_OF_MONTH) }

    private val ROWS = listOf(
        Row(0, "59.31526,18.03434 59.31540,18.03513 59.31550,18.03589 59.31560,18.03668 59.31570,18.03739 59.31580,18.03822 59.31591,18.03904 59.31602,18.03983 59.31612,18.04066 59.31622,18.04138 59.31633,18.04226 59.31642,18.04301 59.31651,18.04375 59.31662,18.04459 59.31673,18.04542 59.31683,18.04624 59.31694,18.04702 59.31703,18.04775 59.31712,18.04852 59.31722,18.04936 59.31733,18.05016 59.31741,18.05083 59.31752,18.05167 59.31761,18.05245 59.31772,18.05324 59.31782,18.05405 59.31792,18.05486 59.31801,18.05556 59.31811,18.05638 59.31821,18.05720 59.31830,18.05800 59.31841,18.05879 59.31850,18.05962 59.31861,18.06037 59.31870,18.06118 59.31880,18.06196 59.31890,18.06282 59.31899,18.06347 59.31910,18.06431 59.31921,18.06509 59.31929,18.06588 59.31940,18.06669 59.31951,18.06749 59.31948,18.06827 59.31970,18.06890"),   // Hornsgatan
        Row(0, "59.31733,18.05545 59.31799,18.05514"),   // Rosenlundsgatan
        Row(0, "59.31611,18.04080 59.31644,18.04065 59.31668,18.04055"),   // Varvsgatan
        Row(0, "59.33500,18.02845 59.33495,18.02886 59.33485,18.02961 59.33474,18.03043 59.33464,18.03122 59.33453,18.03203 59.33445,18.03275 59.33434,18.03359 59.33423,18.03434 59.33413,18.03516 59.33404,18.03587 59.33393,18.03673 59.33381,18.03759 59.33371,18.03836 59.33361,18.03916 59.33351,18.03993 59.33341,18.04072 59.33331,18.04144 59.33320,18.04226 59.33310,18.04306 59.33301,18.04381 59.33289,18.04469 59.33279,18.04545 59.33269,18.04621 59.33259,18.04695 59.33248,18.04779 59.33237,18.04860 59.33225,18.04928 59.33228,18.04985"),   // Fleminggatan
        Row(0, "59.33557,18.06367 59.33580,18.06476 59.33587,18.06557 59.33592,18.06646 59.33595,18.06725 59.33599,18.06801 59.33602,18.06877 59.33606,18.06960 59.33610,18.07042 59.33614,18.07112 59.33616,18.07224"),   // Kungsgatan
        Row(20271001, "59.33267,18.06566 59.33291,18.06533 59.33333,18.06518 59.33375,18.06491 59.33414,18.06469 59.33451,18.06444 59.33495,18.06411 59.33537,18.06376 59.33575,18.06338 59.33611,18.06296 59.33654,18.06257 59.33696,18.06219 59.33740,18.06178 59.33778,18.06140 59.33818,18.06103 59.33864,18.06061 59.33898,18.06026 59.33941,18.05988 59.33977,18.05954 59.34023,18.05912 59.34060,18.05876 59.34102,18.05835 59.34143,18.05797 59.34182,18.05760 59.34224,18.05720 59.34265,18.05682 59.34307,18.05643 59.34346,18.05606 59.34391,18.05563 59.34423,18.05532 59.34470,18.05488 59.34514,18.05421 59.34547,18.05381 59.34590,18.05373 59.34634,18.05331 59.34678,18.05262 59.34710,18.05238 59.34745,18.05226 59.34795,18.05181 59.34829,18.05149 59.34874,18.05108 59.34913,18.05071 59.34970,18.05020"),   // Sveavägen
        Row(20271001, "59.33374,18.07505 59.33436,18.07439 59.33474,18.07397 59.33514,18.07352 59.33558,18.07303 59.33597,18.07258 59.33630,18.07213 59.33679,18.07141 59.33718,18.07078 59.33755,18.07020 59.33798,18.06928 59.33839,18.06876 59.33880,18.06833 59.33920,18.06792 59.33960,18.06750 59.34004,18.06703 59.34043,18.06644 59.34081,18.06560 59.34121,18.06515 59.34165,18.06481 59.34201,18.06442 59.34246,18.06383 59.34286,18.06346 59.34331,18.06305 59.34366,18.06288 59.34403,18.06303 59.34447,18.06306 59.34492,18.06310 59.34527,18.06299 59.34573,18.06257 59.34611,18.06219 59.34651,18.06180 59.34690,18.06143 59.34730,18.06105 59.34771,18.06064 59.34813,18.06025 59.34854,18.05985 59.34897,18.05944 59.34936,18.05906 59.34969,18.05877 59.35017,18.05822 59.35070,18.05769"),   // Birger Jarlsgatan
        Row(20271001, "59.33179,18.05831 59.33216,18.05787 59.33258,18.05750 59.33299,18.05710 59.33338,18.05685 59.33377,18.05651 59.33418,18.05614 59.33461,18.05575 59.33499,18.05549 59.33561,18.05469"),   // Vasagatan
        Row(20271001, "59.33518,18.05317 59.33567,18.05107 59.33606,18.04911 59.33650,18.04648 59.33687,18.04436 59.33728,18.04267 59.33771,18.04155 59.33816,18.04069 59.33855,18.04017 59.33892,18.03983 59.33928,18.03949 59.33975,18.03907 59.34009,18.03875 59.34053,18.03838 59.34096,18.03800 59.34136,18.03764 59.34173,18.03732 59.34219,18.03694 59.34257,18.03661 59.34295,18.03628 59.34337,18.03592 59.34379,18.03555 59.34416,18.03523 59.34461,18.03483 59.34497,18.03452 59.34534,18.03420 59.34581,18.03373 59.34610,18.03341"),   // Torsgatan
        Row(0, "57.70983,11.98528 57.71031,11.98610 57.71071,11.98690 57.71114,11.98773 57.71153,11.98852 57.71187,11.98927 57.71233,11.99026 57.71274,11.99075 57.71314,11.99117 57.71352,11.99186"),   // Friggagatan
        Row(0, "57.70848,11.97746 57.70866,11.97852 57.70879,11.97935 57.70890,11.98008 57.70901,11.98079 57.70915,11.98160 57.70928,11.98243 57.70939,11.98314 57.70951,11.98421"),   // Odinsgatan
        Row(0, "59.85461,17.65093 59.85499,17.65028 59.85540,17.64957 59.85578,17.64889 59.85622,17.64810 59.85663,17.64736 59.85704,17.64664 59.85745,17.64589 59.85786,17.64515 59.85824,17.64446 59.85865,17.64371 59.85909,17.64296 59.85946,17.64235 59.85986,17.64161 59.86023,17.64094 59.86064,17.64011 59.86106,17.63934 59.86145,17.63863 59.86199,17.63766"),   // Kungsgatan (Uppsala)
        Row(0, "59.85985,17.64178 59.86045,17.64308 59.86089,17.64404 59.86113,17.64449"),   // Vaksalagatan
    )
}
