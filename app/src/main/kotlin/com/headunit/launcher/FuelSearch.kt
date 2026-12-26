package com.headunit.launcher

/**
 * Petrol stations typed into the search box ("Tankstelle", "gasolinera"): each with the price of your fuel, as the Fuel button's list has
 * them. The prices come from the same services ([FuelFinder], [EuFuel]).
 */
internal object FuelSearch {
    /** What a price looks like in the list, and whether it's the lowest there. */
    class Tag(val text: String, val cheapest: Boolean)
    class Priced(val place: Place, val price: Double, val unit: String)

    /** The same station in two sources: this far apart at most (metres). */
    private const val SAME_M = 120.0
    private const val SHOWN = 12

    fun isFuel(q: String): Boolean = PoiSearch.kindOf(q)?.tomtom == "petrol station"

    /**
     * The [plain] stations the search found and the [priced] ones as one list, nearest to [near] first. A station in both keeps the search's
     * name and address. The cheapest is always in it, even when others are nearer.
     */
    fun merge(plain: List<Place>, priced: List<Priced>, near: LL): List<Place> {
        val rest = priced.filter { p -> plain.none { Geo.dist(it.pos, p.place.pos) < SAME_M } }.map { it.place }
        val all = PoiSearch.distinct((plain + rest).sortedBy { Geo.dist(near, it.pos) })
        val out = all.take(SHOWN)
        val best = priced.minByOrNull { it.price } ?: return out
        return if (out.any { Geo.dist(it.pos, best.place.pos) < SAME_M }) out
            else out.take(SHOWN - 1) + (all.firstOrNull { Geo.dist(it.pos, best.place.pos) < SAME_M } ?: best.place)
    }

    /** The price of each of [shown] that has one, by its place. */
    fun tags(shown: List<Place>, priced: List<Priced>): Map<LL, Tag> {
        val found = shown.mapNotNull { s -> priced.filter { Geo.dist(it.place.pos, s.pos) < SAME_M }.minByOrNull { Geo.dist(it.place.pos, s.pos) }?.let { s.pos to it } }
        val low = found.minOfOrNull { it.second.price }
        // (one price alone, or the same everywhere, is no bargain)
        val differs = found.any { it.second.price != low }
        return found.associate { (at, p) -> at to Tag(fmtFuelPrice(p.price, p.unit), differs && p.price == low) }
    }
}
