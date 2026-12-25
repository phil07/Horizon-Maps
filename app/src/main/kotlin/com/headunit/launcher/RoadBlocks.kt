package com.headunit.launcher

import org.json.JSONArray
import org.json.JSONObject

/** Spots you shut off yourself (a road you never want, or one that is dug up for months): every route keeps off them until they run out. */
internal object RoadBlocks {
    /** [until]: when it runs out, 0 for never. */
    class Block(val pos: LL, val name: String, val until: Long)

    /** Half the side of the square that is shut: the road held on, not the one beside it. */
    private const val HALF_M = 20.0
    /** TomTom takes ten areas in all: these leave room for closures and the roads avoided on this trip. */
    const val ONLINE = 4

    fun read(text: String): List<Block> {
        if (text.isBlank()) return emptyList()
        return try {
            val a = JSONArray(text)
            (0 until a.length()).mapNotNull { a.optJSONObject(it) }.map { Block(LL(it.getDouble("la"), it.getDouble("lo")), it.optString("n"), it.optLong("u")) }
        } catch (e: org.json.JSONException) { emptyList() }
    }

    fun text(list: List<Block>): String =
        JSONArray().also { a -> list.forEach { a.put(JSONObject().put("la", it.pos.lat).put("lo", it.pos.lon).put("n", it.name).put("u", it.until)) } }.toString()

    /** The ones that still count. */
    fun active(prefs: Prefs, now: Long = System.currentTimeMillis()): List<Block> = read(prefs.s(PreferenceKeys.ROAD_BLOCKS, "")).filter { it.until == 0L || it.until > now }

    /** Shuts [b] off (one already there is replaced); those that have run out go. */
    fun add(prefs: Prefs, b: Block) = prefs.put(PreferenceKeys.ROAD_BLOCKS, text(active(prefs).filter { Geo.dist(it.pos, b.pos) > HALF_M } + b))
    fun remove(prefs: Prefs, b: Block) = prefs.put(PreferenceKeys.ROAD_BLOCKS, text(active(prefs).filter { it.pos != b.pos }))

    fun box(b: Block): Pair<LL, LL> {
        val dLat = HALF_M / 110_540.0; val dLon = HALF_M / (111_320.0 * kotlin.math.cos(Math.toRadians(b.pos.lat)).coerceAtLeast(0.2))
        return LL(b.pos.lat - dLat, b.pos.lon - dLon) to LL(b.pos.lat + dLat, b.pos.lon + dLon)
    }

    /**
     * The ones a trip through [points] could come past, the likeliest first. One at the start, at a stop or at the destination is left
     * out: there'd be no route at all.
     */
    fun near(list: List<Block>, points: List<LL>): List<Block> {
        if (points.size < 2) return emptyList()
        return list.filter { b -> points.none { Geo.dist(it, b.pos) < 60.0 } }.mapNotNull { b ->
            val (detour, room) = points.zipWithNext { p, q -> val leg = Geo.dist(p, q); Geo.dist(p, b.pos) + Geo.dist(b.pos, q) - leg to 20_000.0 + leg * 0.4 }.minBy { it.first - it.second }
            if (detour <= room) b to detour else null
        }.sortedBy { it.second }.map { it.first }
    }
}
