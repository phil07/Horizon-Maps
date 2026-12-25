package com.headunit.launcher

import androidx.compose.runtime.mutableStateMapOf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.util.Locale

/** What there is within a short walk of a charging stop (OpenStreetMap): toilets, food, shops and a playground. */
internal object AroundCharger {
    private const val WALK_M = 300
    private val known = mutableStateMapOf<String, String>()
    private val asked = HashMap<String, Long>()
    private fun key(p: LL) = String.format(Locale.US, "%.4f,%.4f", p.lat, p.lon)

    /** "WC · Essen: Nordsee, Backwerk · Supermarkt: Rewe", "" when there is nothing or it isn't known (yet). */
    fun text(p: LL): String = known[key(p)].orEmpty()

    /** Looks it up for [at], all in one request; what is known isn't asked again. Never throws. */
    suspend fun fetch(at: List<LL>) {
        val now = System.currentTimeMillis()
        val ask = at.distinctBy { key(it) }.filter { p -> key(p) !in known && now - (asked[key(p)] ?: 0L) !in 0..5 * 60_000L }.take(10)
        if (ask.isEmpty()) return
        for (p in ask) asked[key(p)] = now
        val got = withContext(Dispatchers.IO) { try { parse(Overpass.query(query(ask), readMs = 15_000, tries = 2), ask) } catch (e: Exception) { softFail(e); null } } ?: return
        for ((p, t) in got) known[key(p)] = t
    }

    fun query(at: List<LL>): String = at.joinToString("", "[out:json][timeout:15];(", ");out center tags;") { p ->
        val a = String.format(Locale.US, "(around:$WALK_M,%.5f,%.5f)", p.lat, p.lon)
        "nwr$a[\"amenity\"~\"^(toilets|restaurant|fast_food|cafe)$\"];nwr$a[\"shop\"~\"^(supermarket|convenience|bakery)$\"];nwr$a[\"leisure\"=\"playground\"];"
    }

    fun parse(els: JSONArray, at: List<LL>): Map<LL, String> {
        class Spot(val pos: LL, val kind: String, val name: String)
        val spots = (0 until els.length()).mapNotNull { i ->
            val o = els.optJSONObject(i) ?: return@mapNotNull null
            val c = o.optJSONObject("center") ?: o; val t = o.optJSONObject("tags") ?: return@mapNotNull null
            val pos = LL(c.optDouble("lat"), c.optDouble("lon")); if (pos.lat.isNaN() || pos.lon.isNaN() || t.optString("access") in setOf("private", "no")) return@mapNotNull null
            val kind = when { t.optString("amenity") == "toilets" -> "wc"; t.optString("amenity").isNotEmpty() -> "food"; t.optString("shop") == "bakery" -> "food"; t.optString("shop").isNotEmpty() -> "shop"; else -> "play" }
            Spot(pos, kind, t.optString("name").take(24))
        }
        return at.associateWith { p ->
            val near = spots.filter { Geo.dist(it.pos, p) <= WALK_M * 1.2 }.sortedBy { Geo.dist(it.pos, p) }
            fun names(kind: String) = near.filter { it.kind == kind && it.name.isNotBlank() }.map { it.name }.distinct().take(2).joinToString(", ")
            fun part(kind: String, word: String) = if (near.none { it.kind == kind }) null else names(kind).let { if (it.isEmpty()) word else "$word: $it" }
            listOfNotNull(if (near.any { it.kind == "wc" }) Lang.t("WC", "Toilets") else null, part("food", Lang.t("Essen", "Food")), part("shop", Lang.t("Einkaufen", "Shop")),
                if (near.any { it.kind == "play" }) Lang.t("Spielplatz", "Playground") else null).joinToString(" · ")
        }
    }
}
