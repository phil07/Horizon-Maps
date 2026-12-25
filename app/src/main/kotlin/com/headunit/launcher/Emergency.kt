package com.headunit.launcher

import android.content.Context
import android.content.Intent
import android.net.Uri
import java.util.Locale

/** In an emergency: which number to call here, and where you are in words the rescue service can use. */
internal object Emergency {
    fun number(country: String): String = when (country.uppercase()) { "US", "CA", "MX" -> "911"; "GB" -> "999"; "AU" -> "000"; "NZ" -> "111"; "JP" -> "119"; else -> "112" }

    private val WAYS = listOf("Norden" to "north", "Nordosten" to "north-east", "Osten" to "east", "Südosten" to "south-east", "Süden" to "south", "Südwesten" to "south-west", "Westen" to "west", "Nordwesten" to "north-west")
    fun way(heading: Double): String = WAYS[Math.floorMod(Math.round(heading / 45.0).toInt(), 8)].let { (de, en) -> Lang.t(de, en) }

    /** "A 3, Richtung Süden", "" when neither is known. The direction is only named when it was driven lately. */
    fun road(n: NavEngine): String = listOfNotNull(n.roadNow.takeIf { it.isNotBlank() }, n.lastHeading()?.let { Lang.t("Richtung ", "heading ") + way(it) }).joinToString(", ")

    fun coordinates(p: LL): String = String.format(Locale.US, "%.5f, %.5f", p.lat, p.lon)

    /** Everything as one message, with a map link. */
    fun message(n: NavEngine): String {
        val p = n.fix?.pos ?: return ""
        return listOf(Lang.t("Mein Standort:", "Where I am:"), road(n), coordinates(p), String.format(Locale.US, "https://www.openstreetmap.org/?mlat=%.5f&mlon=%.5f#map=17/%.5f/%.5f", p.lat, p.lon, p.lat, p.lon)).filter { it.isNotBlank() }.joinToString("\n")
    }

    fun dial(n: NavEngine): Intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + number(n.detectedCountry)))
    fun call(ctx: Context, n: NavEngine) = try { ctx.startActivity(dial(n).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } catch (e: Exception) { softFail(e) }
    fun share(ctx: Context, n: NavEngine) = try {
        ctx.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, message(n)), Lang.t("Standort senden", "Send where I am")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (e: Exception) { softFail(e) }
}
