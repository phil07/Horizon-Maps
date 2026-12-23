package com.headunit.launcher

/** What a route needs in the vignette countries: the vignettes in the order they're needed, and the stretches with their own toll (Brenner …). */
internal data class Vignettes(val needs: List<Vignette.Need> = emptyList(), val sections: List<String> = emptyList()) {
    val none get() = needs.isEmpty() && sections.isEmpty()
}

/**
 * Vignettes and special tolls: the countries where using the motorways needs a vignette (a sticker or a digital one bought in
 * advance) or, in Bulgaria and Romania, any main road outside towns. Which country a point lies in comes from simplified borders
 * (Natural Earth, public domain, about 1 km accurate). Whether a stretch needs one comes from TomTom where the route has that ([Route.vignette]),
 * else from the road's number or name, or a motorway-like speed limit.
 */
internal object Vignette {
    /** [cc] needs a vignette from [off] metres along the route. */
    data class Need(val cc: String, val off: Double)

    /** The countries, each as an outline of lat, lon pairs (from vignette_borders.txt next to this class, read on first use). */
    private val BORDERS: List<Pair<String, DoubleArray>> by lazy {
        val text = try { Vignette::class.java.getResourceAsStream("/com/headunit/launcher/vignette_borders.txt")?.bufferedReader()?.use { it.readText() } } catch (e: Exception) { softFail(e); null } ?: ""
        text.lines().filter { it.length > 3 && !it.startsWith("#") }.map { line ->
            val parts = line.trim().split(' ')
            val a = DoubleArray((parts.size - 1) * 2)
            for (k in 1 until parts.size) { val ll = parts[k].split(','); a[2 * (k - 1)] = ll[0].toDouble(); a[2 * (k - 1) + 1] = ll[1].toDouble() }
            parts[0] to a
        }
    }
    private val BOXES: List<DoubleArray> by lazy {
        BORDERS.map { (_, a) ->
            var s = 90.0; var n = -90.0; var w = 180.0; var e = -180.0
            var i = 0
            while (i < a.size) { s = minOf(s, a[i]); n = maxOf(n, a[i]); w = minOf(w, a[i + 1]); e = maxOf(e, a[i + 1]); i += 2 }
            doubleArrayOf(s, w, n, e)
        }
    }

    /** The borders are about half a kilometre accurate: a point only counts this far inside, so a road along the border doesn't. */
    private const val INSIDE_M = 1500.0

    /** The vignette countries, with the three letters TomTom knows them by. */
    private val ISO3 = mapOf("AT" to "AUT", "CH" to "CHE", "SI" to "SVN", "CZ" to "CZE", "SK" to "SVK", "HU" to "HUN", "BG" to "BGR", "RO" to "ROU")

    /** The countries only passed through on a trip that starts, stops and ends at [ends]: where vignette roads can be avoided. */
    fun passedThrough(ends: List<LL>): Set<String> = ISO3.keys - ends.mapNotNull { countryOf(it) }.toSet()
    fun iso3(ccs: Set<String>): List<String> = ccs.mapNotNull { ISO3[it] }

    /** The vignette country [p] lies in, or null (anywhere else). [margin]: only when at least that many metres inside. */
    fun countryOf(p: LL, margin: Double = 0.0): String? {
        for (k in BORDERS.indices) {
            val b = BOXES[k]
            if (p.lat < b[0] || p.lat > b[2] || p.lon < b[1] || p.lon > b[3]) continue
            val a = BORDERS[k].second
            if (inside(a, p.lat, p.lon)) return if (margin <= 0.0 || edgeDist(a, p) >= margin) BORDERS[k].first else null
        }
        return null
    }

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
            val d = Math.hypot(ax + dx * t, ay + dy * t)
            if (d < best) best = d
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

    private val MOTORWAY_REF = mapOf(
        "AT" to Regex("\\b[AS]\\s?\\d{1,2}\\b"), "CH" to Regex("\\b[AN]\\s?\\d{1,2}\\b"), "SI" to Regex("\\b[AH]\\s?\\d{1,2}\\b"),
        "CZ" to Regex("\\bD\\s?\\d{1,2}\\b"), "SK" to Regex("\\b[DR]\\s?\\d{1,2}\\b"), "HU" to Regex("\\bM\\s?\\d{1,2}\\b"),
    )
    private val MOTORWAY_WORDS = listOf("autobahn", "schnellstraße", "schnellstrasse", "autoroute", "autostrada", "avtocesta", "hitra cesta",
        "dálnice", "dalnice", "diaľnica", "dialnica", "rýchlostná", "autópálya", "autopalya", "autóút")

    /** Whether a road with this name or number is a vignette road in [cc] ([kmh]: its limit, -1 unknown). Bulgaria and Romania: all roads out of town. */
    fun vignetteRoad(cc: String, street: String, kmh: Int): Boolean {
        if (cc == "BG" || cc == "RO") return true
        val s = street.lowercase()
        if (MOTORWAY_WORDS.any { s.contains(it) }) return true
        if (MOTORWAY_REF[cc]?.containsMatchIn(street) == true) return true
        // no name to go by: a motorway-like limit
        return kmh >= 115
    }

    /** A stretch with its own toll: the road [ref] between two latitudes in [cc]. */
    private class Section(val cc: String, val name: String, val ref: Regex, val south: Double, val north: Double)
    private val SECTIONS = listOf(
        Section("AT", "A 13 Brenner", Regex("\\bA\\s?13\\b"), 46.9, 47.3), Section("AT", "A 10 Tauern", Regex("\\bA\\s?10\\b"), 47.02, 47.30),
        Section("AT", "A 9 Bosruck", Regex("\\bA\\s?9\\b"), 47.59, 47.65), Section("AT", "A 9 Gleinalm", Regex("\\bA\\s?9\\b"), 47.18, 47.30),
        Section("AT", "A 11 Karawanken", Regex("\\bA\\s?11\\b"), 46.42, 46.53), Section("AT", "S 16 Arlberg", Regex("\\bS\\s?16\\b"), 47.11, 47.15),
        Section("CH", "Großer St. Bernhard", Regex("(gro(ß|ss)er?|grand)[ -]s(t\\.?|ankt|aint)[ -]?bernh?ard", RegexOption.IGNORE_CASE), 45.85, 45.92),
    )

    /** Austria's motorway stretches from the border that need no vignette: Walserberg to Salzburg Nord, Kufstein to Kufstein-Süd, Hörbranz to Hohenems. */
    private class Free(val ref: Regex, val box: MapBox)
    private val FREE_AT = listOf(
        Free(Regex("\\bA\\s?1\\b"), MapBox(47.76, 12.90, 47.845, 13.055)), Free(Regex("\\bA\\s?12\\b"), MapBox(47.553, 12.10, 47.66, 12.25)),
        Free(Regex("\\bA\\s?14\\b"), MapBox(47.365, 9.55, 47.60, 9.85)),
    )
    private val BRENNER = Regex("\\bA\\s?13\\b")

    /** A road in Austria that would need one by its number, but doesn't: a free stretch, or the Brenner (its own toll instead). */
    internal fun freeInAustria(p: LL, street: String): Boolean =
        BRENNER.containsMatchIn(street) || FREE_AT.any { p in it.box && (it.ref.containsMatchIn(street) || MOTORWAY_REF.getValue("AT").find(street) == null) }

    /**
     * What [r] needs. [street] gives the road at a distance along the route, [kmh] its limit (-1 unknown). Dips under 2 km (a border
     * crossing on a small road) don't count.
     */
    fun along(r: Route, street: (Double) -> String = { off -> streetAt(r, off) }, kmh: (Double) -> Int = { off -> limitAt(r, off) }): Vignettes {
        if (r.pts.size < 2) return Vignettes()
        val first = LinkedHashMap<String, Double>()
        val sections = LinkedHashSet<String>()
        val marked = r.vignette
        var runCc: String? = null; var runFrom = 0.0
        var off = 0.0
        while (off <= r.len) {
            val p = pointAt(r, off)
            val cc = countryOf(p, INSIDE_M)
            val st = if (cc != null) street(off) else ""
            if (cc != null) for (s in SECTIONS) if (s.cc == cc && p.lat in s.south..s.north && s.ref.containsMatchIn(st)) sections += s.name
            val needed = cc != null && when {
                marked != null && cc != "BG" && cc != "RO" -> marked.any { off >= it.first && off < it.second }
                cc == "AT" && freeInAustria(p, st) -> false
                else -> vignetteRoad(cc, st, kmh(off))
            }
            if (!needed) runCc = null
            else if (runCc != cc) { runCc = cc; runFrom = off }
            else if (off - runFrom >= 2000.0) first.getOrPut(cc!!) { runFrom }
            off += 400.0
        }
        return Vignettes(first.map { Need(it.key, it.value) }, sections.toList())
    }

    private fun streetAt(r: Route, off: Double): String = r.steps.lastOrNull { it.off <= off + 1.0 }?.let { it.street + " " + it.ref }.orEmpty()
    private fun limitAt(r: Route, off: Double): Int = r.limits.firstOrNull { off >= it.off && off < it.end }?.let { Math.round(it.ms * 3.6).toInt() } ?: -1

    private fun pointAt(r: Route, off: Double): LL {
        val i = r.cum.binarySearch(off).let { if (it < 0) -it - 1 else it }
        return r.pts[i.coerceIn(0, r.pts.size - 1)]
    }

    /** [rs] with the one that needs the fewest vignettes of [countries] first, the rest in their order. */
    fun fewestFirst(rs: List<Route>, countries: Set<String>): List<Route> {
        if (rs.size < 2) return rs
        val n = rs.map { r -> along(r).needs.count { it.cc in countries } }
        val best = n.indexOf(n.min())
        return if (best == 0) rs else listOf(rs[best]) + rs.filterIndexed { i, _ -> i != best }
    }

    fun name(cc: String): String = when (cc) {
        "AT" -> Lang.t("Österreich", "Austria"); "CH" -> Lang.t("Schweiz", "Switzerland"); "SI" -> Lang.t("Slowenien", "Slovenia")
        "CZ" -> Lang.t("Tschechien", "Czechia"); "SK" -> Lang.t("Slowakei", "Slovakia"); "HU" -> Lang.t("Ungarn", "Hungary")
        "BG" -> Lang.t("Bulgarien", "Bulgaria"); "RO" -> Lang.t("Rumänien", "Romania"); else -> cc
    }

    /** One line for the route overview: "Vignette nötig: Österreich, Schweiz · Streckenmaut: A 13 Brenner". */
    fun summary(v: Vignettes): String = listOfNotNull(
        v.needs.takeIf { it.isNotEmpty() }?.joinToString(", ", Lang.t("Vignette nötig: ", "Vignette needed: ")) { name(it.cc) },
        v.sections.takeIf { it.isNotEmpty() }?.joinToString(", ", Lang.t("Streckenmaut: ", "Section toll: ")),
    ).joinToString(" · ")

    /** What's said before the border. */
    fun spoken(cc: String): String {
        val c = name(cc)
        // (asfinag.at, December 2026)
        val at = if (cc == "AT") Lang.t(" Online gekauft gelten Jahres- und Zwei-Monats-Vignetten erst ab dem 18. Tag, die für einen oder zehn Tage sofort.",
            " Bought online, annual and two-month vignettes are only valid from the 18th day; one-day and ten-day ones at once.") else ""
        val base = if (cc == "BG" || cc == "RO") Lang.t("Achtung: In $c gilt auf fast allen Straßen außerorts Vignettenpflicht.", "Note: in $c a vignette is needed on almost all roads outside towns.")
            else Lang.t("Achtung: In $c gilt auf Autobahnen Vignettenpflicht.", "Note: motorways in $c need a vignette.")
        return base + at
    }
}
