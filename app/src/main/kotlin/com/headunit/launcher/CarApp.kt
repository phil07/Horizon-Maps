package com.headunit.launcher

import android.content.Context
import android.content.Intent

/**
 * Hands a place to the car maker's app (or any other that takes shared places), which sends it to the car: with the charger as the destination
 * in its own navigation, many cars warm up the battery by themselves. They take the link Google Maps shares.
 */
internal object CarApp {
    fun text(p: Place): String = p.name + "\n" + String.format(java.util.Locale.US, "https://www.google.com/maps/search/?api=1&query=%.6f,%.6f", p.pos.lat, p.pos.lon)

    fun send(ctx: Context, p: Place) {
        val i = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_SUBJECT, p.name).putExtra(Intent.EXTRA_TEXT, text(p))
        try { ctx.startActivity(Intent.createChooser(i, Lang.t("An die App deines Autos senden", "Send to your car's app")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } catch (e: Exception) { softFail(e) }
    }
}
