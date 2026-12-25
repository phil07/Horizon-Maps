package com.headunit.launcher

/** What a route needs in the vignette countries: the vignettes in the order they're needed, and the stretches with their own toll (Brenner …). */
internal data class Vignettes(val needs: List<Vignette.Need> = emptyList(), val sections: List<String> = emptyList()) {
    val none get() = needs.isEmpty() && sections.isEmpty()
}

/**
 * Vignettes and special tolls: the countries where using the motorways needs a vignette (a sticker or a digital one bought in
 * advance) or, in Bulgaria and Romania, any main road outside towns. Whether a stretch needs one comes from TomTom where the route has that ([Route.vignette]),
 * else from the road's number or name, or a motorway-like speed limit.
 */
internal object Vignette {
    /** [cc] needs a vignette from [off] metres along the route. */
    data class Need(val cc: String, val off: Double)

    /** The vignette countries, with the three letters TomTom knows them by. */
    private val ISO3 = mapOf("AT" to "AUT", "CH" to "CHE", "SI" to "SVN", "CZ" to "CZE", "SK" to "SVK", "HU" to "HUN", "BG" to "BGR", "RO" to "ROU")

    /** The countries only passed through on a trip that starts, stops and ends at [ends]: where vignette roads can be avoided. */
    fun passedThrough(ends: List<LL>): Set<String> = ISO3.keys - ends.mapNotNull { Countries.at(it) }.toSet()
    fun iso3(ccs: Set<String>): List<String> = ccs.mapNotNull { ISO3[it] }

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
            val p = r.at(off)
            val cc = Countries.at(p, Countries.INSIDE_M)?.takeIf { it in ISO3 }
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

    /** [rs] with the one that needs the fewest vignettes of [countries] first, the rest in their order. */
    fun fewestFirst(rs: List<Route>, countries: Set<String>): List<Route> {
        if (rs.size < 2) return rs
        val n = rs.map { r -> along(r).needs.count { it.cc in countries } }
        val best = n.indexOf(n.min())
        return if (best == 0) rs else listOf(rs[best]) + rs.filterIndexed { i, _ -> i != best }
    }

    /** One line for the route overview: "Vignette nötig: Österreich, Schweiz · Streckenmaut: A 13 Brenner". */
    fun summary(v: Vignettes, prices: TollPrices.Prices? = null, day: java.time.LocalDate = java.time.LocalDate.now()): String = listOfNotNull(
        v.needs.takeIf { it.isNotEmpty() }?.joinToString(", ", Lang.t("Vignette nötig: ", "Vignette needed: ")) { Countries.name(it.cc) + (prices?.vignette(it.cc, day)?.let { p -> " (${TollPrices.text(p)})" } ?: "") },
        v.sections.takeIf { it.isNotEmpty() }?.joinToString(", ", Lang.t("Streckenmaut: ", "Section toll: ")) { it + (prices?.section(it, day)?.let { p -> Lang.t(" (bis ", " (up to ") + TollPrices.text(p) + ")" } ?: "") },
    ).joinToString(" · ")

    /** What's said before the border. */
    fun spoken(cc: String): String {
        val c = Countries.name(cc)
        // (asfinag.at, December 2026)
        val at = if (cc == "AT") Lang.t(" Online gekauft gelten Jahres- und Zwei-Monats-Vignetten erst ab dem 18. Tag, die für einen oder zehn Tage sofort.",
            " Bought online, annual and two-month vignettes are only valid from the 18th day; one-day and ten-day ones at once.") else ""
        val base = if (cc == "BG" || cc == "RO") Lang.t("Achtung: In $c gilt auf fast allen Straßen außerorts Vignettenpflicht.", "Note: in $c a vignette is needed on almost all roads outside towns.")
            else Lang.t("Achtung: In $c gilt auf Autobahnen Vignettenpflicht.", "Note: motorways in $c need a vignette.")
        return base + at
    }
}
