package com.headunit.launcher

import java.util.Locale
import org.json.JSONObject

/** A note for the people who draw the map (openstreetmap.org): public, with no account, written and sent by hand. */
internal object OsmNote {
    const val MAX = 600

    fun body(p: LL, text: String): String = String.format(Locale.US, "lat=%.6f&lon=%.6f&text=", p.lat, p.lon) +
        java.net.URLEncoder.encode(text.trim().take(MAX) + "\n\n(Horizon Nav, Android)", "UTF-8")

    /** Sends it; returns the note's number. Blocking, throws. */
    fun send(p: LL, text: String): Long {
        val r = Http.text("https://api.openstreetmap.org/api/0.6/notes.json", "POST", body(p, text), "application/x-www-form-urlencoded", Http.CONTACT, what = "OpenStreetMap")
        return JSONObject(r).getJSONObject("properties").getLong("id")
    }
}
