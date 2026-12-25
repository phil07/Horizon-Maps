package com.headunit.launcher

import org.json.JSONObject
import java.net.URLDecoder
import java.util.Locale

/** What people wrote about a place on Mangrove (open reviews, CC BY 4.0, no key). There are few so far, so most places have none. */
internal object PlaceRatings {
    /** [stars] of 5. */
    class Rating(val stars: Double, val count: Int, val opinion: String) {
        fun text(): String = String.format(Locale.getDefault(), "★ %.1f", stars) + " ($count)" + if (opinion.isBlank()) "" else " · „$opinion“"
    }

    private val WORDS = Regex("[^\\p{L}\\p{N}]+")
    private fun words(s: String) = s.lowercase().split(WORDS).filter { it.length > 1 }.toSet()

    /** Blocking; only the area is asked for, not the name. */
    fun at(p: LL, name: String): Rating? {
        if (words(name).isEmpty()) return null
        val d = 0.0009; val e = d / kotlin.math.cos(Math.toRadians(p.lat)).coerceAtLeast(0.2)
        return try {
            of(Http.text(String.format(Locale.US, "https://api.mangrove.reviews/geo?xmin=%.4f&ymin=%.4f&xmax=%.4f&ymax=%.4f", p.lon - e, p.lat - d, p.lon + e, p.lat + d),
                headers = Http.CONTACT, connectMs = 6_000, readMs = 9_000, what = "Mangrove"), name)
        } catch (x: java.io.IOException) { null } catch (x: org.json.JSONException) { softFail(x); null }
    }

    fun of(body: String, name: String): Rating? {
        val want = words(name); val a = JSONObject(body).optJSONArray("reviews") ?: return null
        val got = (0 until a.length()).mapNotNull { a.optJSONObject(it)?.optJSONObject("payload") }.filter { r ->
            // (a comment on a review, or one that reports it, is a "review" too: those have no place)
            val sub = r.optString("sub"); if (!sub.startsWith("geo:") || !r.has("rating")) return@filter false
            val n = words(try { URLDecoder.decode(sub.substringAfter("q=", "").substringBefore("&u="), "UTF-8") } catch (e: IllegalArgumentException) { "" })
            n.isNotEmpty() && (n.containsAll(want) || want.containsAll(n))
        }
        if (got.isEmpty()) return null
        val said = got.filter { it.optString("opinion").isNotBlank() }.maxByOrNull { it.optLong("iat") }?.optString("opinion").orEmpty().replace(Regex("\\s+"), " ")
        return Rating(got.map { it.optDouble("rating") / 20.0 }.average().coerceIn(0.0, 5.0), got.size, if (said.length > 90) said.take(88).trimEnd() + "…" else said)
    }
}
