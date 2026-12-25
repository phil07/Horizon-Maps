package com.headunit.launcher

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import org.json.JSONObject
import java.util.Locale

/**
 * A photo of the street at a place: from Panoramax (free, no key) or, with the driver's own token, Mapillary. Only looked up when it's
 * asked for; the one that looks at the place from nearest is taken.
 */
internal object StreetPhoto {
    /** [azimuth]: the way the middle of the picture looks, or -1; [round]: a picture of all the way round. */
    class Photo(val pos: LL, val azimuth: Double, val round: Boolean, val image: String, val date: String, val by: String, val licence: String, val source: String)

    private const val REACH_M = 45.0

    /** Blocking. Null when there's none; throws when nobody answered. */
    fun find(p: LL, token: String): Photo? {
        val dLat = REACH_M / 110_540.0; val dLon = REACH_M / (111_320.0 * kotlin.math.cos(Math.toRadians(p.lat)).coerceAtLeast(0.2))
        val box = String.format(Locale.US, "%.6f,%.6f,%.6f,%.6f", p.lon - dLon, p.lat - dLat, p.lon + dLon, p.lat + dLat)
        var failed: Exception? = null
        fun ask(url: String, what: String, read: (String) -> List<Photo>): List<Photo> =
            try { read(Http.text(url, headers = Http.CONTACT, connectMs = 6_000, readMs = 9_000, what = what)) } catch (e: Exception) { softFail(e); failed = e; emptyList() }
        best(ask("https://api.panoramax.xyz/api/search?bbox=$box&limit=30", "Panoramax", ::panoramax), p)?.let { return it }
        // (the joint catalogue doesn't always answer: then its two biggest members on their own)
        if (failed != null) {
            val got = listOf("panoramax.openstreetmap.fr", "panoramax.ign.fr").flatMap { ask("https://$it/api/search?bbox=$box&limit=30", "Panoramax", ::panoramax) }
            best(got, p)?.let { return it }
        }
        if (token.isNotBlank()) best(ask("https://graph.mapillary.com/images?access_token=${java.net.URLEncoder.encode(token, "UTF-8")}" +
            "&fields=thumb_2048_url,captured_at,compass_angle,computed_compass_angle,geometry,is_pano,creator&limit=50&bbox=$box", "Mapillary", ::mapillary), p)?.let { return it }
        failed?.let { throw it }
        return null
    }

    fun panoramax(body: String): List<Photo> {
        val a = JSONObject(body).optJSONArray("features") ?: return emptyList()
        return (0 until a.length()).mapNotNull { a.optJSONObject(it) }.mapNotNull { f ->
            val co = f.optJSONObject("geometry")?.optJSONArray("coordinates") ?: return@mapNotNull null
            val q = f.optJSONObject("properties") ?: return@mapNotNull null
            val img = f.optJSONObject("assets")?.optJSONObject("sd")?.optString("href").orEmpty().takeIf { it.startsWith("https://") } ?: return@mapNotNull null
            val round = q.optJSONObject("pers:interior_orientation")?.optInt("field_of_view") == 360
            // (some go by their e-mail address: only the part before the @ is shown)
            val by = (if (q.isNull("geovisio:producer")) "" else q.optString("geovisio:producer")).substringBefore('@')
            Photo(LL(co.optDouble(1), co.optDouble(0)), q.optDouble("view:azimuth", -1.0), round, img, q.optString("datetime").take(10), by, q.optString("license"), "Panoramax")
        }
    }

    fun mapillary(body: String): List<Photo> {
        val a = JSONObject(body).optJSONArray("data") ?: return emptyList()
        return (0 until a.length()).mapNotNull { a.optJSONObject(it) }.mapNotNull { o ->
            val co = o.optJSONObject("geometry")?.optJSONArray("coordinates") ?: return@mapNotNull null
            val img = o.optString("thumb_2048_url").takeIf { it.startsWith("https://") } ?: return@mapNotNull null
            val day = o.optLong("captured_at").takeIf { it > 0 }?.let { java.text.SimpleDateFormat("yyyy-MM-dd", Locale.US).format(java.util.Date(it)) }.orEmpty()
            Photo(LL(co.optDouble(1), co.optDouble(0)), o.optDouble("computed_compass_angle", o.optDouble("compass_angle", -1.0)), o.optBoolean("is_pano"), img, day,
                o.optJSONObject("creator")?.optString("username").orEmpty(), "CC-BY-SA-4.0", "Mapillary")
        }
    }

    private fun off(a: Double, b: Double): Double { val d = Math.abs(a - b) % 360.0; return if (d > 180.0) 360.0 - d else d }

    /** The picture that looks at [p] from nearest; one from right beside it counts whichever way it looks. */
    fun best(all: List<Photo>, p: LL): Photo? = all.mapNotNull { f ->
        val d = Geo.dist(f.pos, p)
        if (d > REACH_M * 1.5) return@mapNotNull null
        val turned = if (f.round || f.azimuth < 0) 0.0 else off(f.azimuth, Geo.bearing(f.pos, p))
        if (d > 6.0 && turned > 60.0) null else f to d + turned / 3.0
    }.minByOrNull { it.second }?.first

    /** Where, as a part of the width, the middle of the view towards [p] lies in a picture of all the way round. */
    fun middle(f: Photo, p: LL): Double = ((Geo.bearing(f.pos, p) - f.azimuth.coerceAtLeast(0.0)) / 360.0 + 0.5).let { it - Math.floor(it) }

    /** The picture itself; of one of all the way round, the quarter towards [p]. Blocking. */
    fun picture(f: Photo, p: LL): Bitmap? = try {
        Net.check()
        val h = java.net.URL(f.image).openConnection() as java.net.HttpURLConnection
        val all = try {
            h.connectTimeout = 8_000; h.readTimeout = 20_000; for ((k, v) in Http.CONTACT) h.setRequestProperty(k, v)
            h.inputStream.use { BitmapFactory.decodeStream(it) }
        } finally { h.disconnect() }
        if (all == null || !f.round || f.azimuth < 0) all else view(all, middle(f, p))
    } catch (e: Exception) { softFail(e); null }

    private fun view(all: Bitmap, middle: Double): Bitmap {
        val w = all.width / 4; val hgt = all.height * 2 / 5; val top = all.height * 3 / 10
        val left = (((middle - 0.125) * all.width).toInt() % all.width + all.width) % all.width
        val out = Bitmap.createBitmap(w, hgt, Bitmap.Config.ARGB_8888); val c = android.graphics.Canvas(out)
        // (twice: the view may run over the picture's edge)
        for (x in listOf(-left, all.width - left)) c.drawBitmap(all, x.toFloat(), -top.toFloat(), null)
        return out
    }
}
