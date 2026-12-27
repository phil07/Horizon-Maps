package com.headunit.launcher

import android.content.Context

/** Makes the list of search results readable: the same place only once, and in Japan the right prefecture under it. */
internal object SearchTidy {
    /** Two entries for one airport (its middle, its terminal, the far end of the runway) can be this far apart. */
    private const val AIRPORT_M = 5000.0

    /**
     * Drops results you couldn't tell from one before them: an airport's second entry, or the same name with the same line under it at about
     * the same distance from [near] (a town's middle and its town hall). Branches of a shop have their street under them, so they stay.
     */
    fun distinct(list: List<Place>, near: LL?): List<Place> {
        val out = ArrayList<Place>()
        for (p in list) if (p.web.startsWith("gpx:") || out.none { same(it, p, near) }) out += p
        return out
    }

    private fun same(a: Place, b: Place, near: LL?): Boolean {
        if (a.web.startsWith("gpx:") || !a.name.trim().equals(b.name.trim(), true)) return false
        val apart = Geo.dist(a.pos, b.pos)
        if (AirportEnds.isAirport(a)) return apart < AIRPORT_M
        // (a place 26 km away: two points up to 2.6 km apart; one round the corner: only the same doorway)
        val asOne = if (near == null) 120.0 else (Geo.dist(near, a.pos) * 0.1).coerceIn(120.0, 3000.0)
        return a.sub.equals(b.sub, true) && apart < asOne
    }

    /**
     * TomTom has hardly any addresses in Japan and names the region's capital instead of the region: "Sapporo" stood under an airport
     * 300 km away from it. Where there's no real address, the prefecture the place is in is shown, from the outlines in the app. Blocking.
     */
    fun japan(ctx: Context, list: List<Place>): List<Place> {
        if (list.none { vague(it) && TomTomCover.japan(it.pos) }) return list
        val areas = try { WarnAreas.areas(ctx, "JP") } catch (e: Exception) { softFail(e); return list }
        return list.map { japan(it, areas, L.lang == "ja", java.util.Locale("", "JP").getDisplayCountry(L.locale)) }
    }

    internal fun japan(p: Place, areas: List<WarnAreas.Area>, japanese: Boolean, country: String): Place {
        if (!vague(p) || !TomTomCover.japan(p.pos)) return p
        val region = prefecture(p.pos, areas, japanese) ?: return p
        return p.copy(sub = "$region, $country").also { it.open = p.open }
    }

    /** No street, postcode or town with its region: only one name, or nothing. */
    private fun vague(p: Place) = p.sub.none { it.isDigit() || it == ',' || it == '、' }

    internal fun prefecture(at: LL, areas: List<WarnAreas.Area>, japanese: Boolean): String? {
        // (the outlines are coarse: a harbour can be just outside them)
        val a = STEPS.firstNotNullOfOrNull { (y, x) -> areas.firstOrNull { LL(at.lat + y, at.lon + x) in it } } ?: return null
        // (these prefectures' areas have names of their own)
        for ((code, names) in OWN) if (a.code.startsWith(code)) return if (japanese) names.second else names.first
        return a.also.getOrNull(if (japanese) 1 else 0)
    }
    private val OWN = listOf("JP01" to ("Hokkaido" to "北海道"), "JP46" to ("Kagoshima" to "鹿児島県"), "JP47" to ("Okinawa" to "沖縄県"))
    private val STEPS = listOf(0.0 to 0.0) + listOf(0.03, 0.08).flatMap { d -> listOf(d to 0.0, -d to 0.0, 0.0 to d, 0.0 to -d, d to d, d to -d, -d to d, -d to -d) }
}
