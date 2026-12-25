package com.headunit.launcher

/**
 * The number of a motorway exit from OpenStreetMap, where the route came without it (TomTom leaves it out in some countries, original #720).
 * Kept by place, so a route worked out again asks nothing twice.
 */
internal object MotorwayExits {
    /** The number by place ([key]); "" where OpenStreetMap has none, or two it could be. */
    private val known: MutableMap<String, String> = java.util.concurrent.ConcurrentHashMap<String, String>()
    private const val NEAR_M = 250.0

    fun wants(s: Step): Boolean = s.exitNo.isBlank() && s.maneuver.uppercase().let { it.startsWith("MOTORWAY_EXIT") || it == "TAKE_EXIT" }

    private fun place(r: Route, s: Step): LL = Roundabouts.pointOnLine(r.pts, r.cum, s.off).first
    private fun key(p: LL) = "${Math.round(p.lat * 1e4)},${Math.round(p.lon * 1e4)}"

    /** [s] with its exit number, when that has been found. */
    fun numbered(r: Route, s: Step): Step = if (!wants(s)) s else known[key(place(r, s))]?.takeIf { it.isNotEmpty() }?.let { s.copy(exitNo = it) } ?: s

    /** Looks up the exits of [r] without a number. False when that failed and is worth another try. Off the main thread. */
    fun fetchFor(r: Route): Boolean {
        if (r.from.isBlank()) return true   // (the offline router's numbers are OpenStreetMap's already)
        val at = r.steps.filter { wants(it) }.map { place(r, it) }.filter { key(it) !in known }.take(40)
        if (at.isEmpty()) return true
        val q = at.joinToString("") { String.format(java.util.Locale.US, "node(around:%.0f,%.5f,%.5f)[\"highway\"=\"motorway_junction\"][\"ref\"];", NEAR_M, it.lat, it.lon) }
        val els = try { Overpass.query("[out:json][timeout:20];($q);out;", 10000, 25000) } catch (e: Exception) { return false }
        val found = (0 until els.length()).mapNotNull { i ->
            val e = els.optJSONObject(i) ?: return@mapNotNull null
            LL(e.optDouble("lat"), e.optDouble("lon")) to e.optJSONObject("tags")?.optString("ref").orEmpty()
        }
        if (known.size > 500) known.clear()
        for (p in at) known[key(p)] = pick(p, found)
        return true
    }

    /** The number of the exit at [p]: the nearest one's, or "" when there is none near, or another number about as near. */
    internal fun pick(p: LL, junctions: List<Pair<LL, String>>): String {
        val near = junctions.filter { it.second.isNotBlank() && it.second.length <= 8 }.map { Geo.dist(p, it.first) to it.second.trim().replace(";", "/") }.filter { it.first <= NEAR_M }.sortedBy { it.first }
        val best = near.firstOrNull() ?: return ""
        return if (near.any { it.second != best.second && it.first < best.first + 60.0 }) "" else best.second
    }
}
