package com.headunit.launcher

import android.content.Context

/** How long the drive to one of your places takes, for the home-screen widget and the calendar. It works while the app is closed. */
internal object TravelTime {
    /** [secs]; [rough]: guessed from the distance, as there was no answer from TomTom (or no key). */
    class Drive(val secs: Double, val rough: Boolean)

    /** Where the phone was when the app was last open ("lat,lon,time"): asking for the location while closed would need another permission. */
    fun remember(prefs: Prefs, p: LL) = prefs.put(PreferenceKeys.LAST_SEEN, String.format(java.util.Locale.US, "%.5f,%.5f,%d", p.lat, p.lon, System.currentTimeMillis()))
    fun lastSeen(prefs: Prefs): LL? {
        val a = prefs.s(PreferenceKeys.LAST_SEEN, "").split(',')
        return LL(a.getOrNull(0)?.toDoubleOrNull() ?: return null, a.getOrNull(1)?.toDoubleOrNull() ?: return null)
    }

    /** Along streets it is about a third further; the longer the drive, the more of it is on fast roads. */
    fun guess(metres: Double): Double = metres * 1.3 / when { metres < 10_000 -> 9.0; metres < 40_000 -> 14.0; else -> 22.0 }

    /** Off the main thread only. */
    fun drive(prefs: Prefs, from: LL, to: LL): Drive {
        val key = prefs.s(PreferenceKeys.API_KEY, "").trim()
        if (key.isNotEmpty() && !key.startsWith("YOUR_")) try {
            Vehicle.load(prefs)
            TomTomRest.routes(key, from, to, false, quick = true).firstOrNull()?.let { return Drive(it.time, false) }
        } catch (e: Exception) { softFail(e) }
        return Drive(guess(Geo.dist(from, to)), true)
    }

    /** What a receiver needs before it uses the app's texts and services: the language, the clock, and whether Offline mode is on. */
    fun prepare(ctx: Context): Prefs = Prefs(ctx.applicationContext).also { p -> L.set(p.s(PreferenceKeys.APP_LANG, "auto")); Net.offline = p.b(PreferenceKeys.OFFLINE_MODE, false); Clock.init(ctx.applicationContext, p) }

    /** "25 Min.", "1 Std. 10 Min.", with "ca." when it is only a guess. */
    fun text(d: Drive): String {
        val m = Math.round(d.secs / 60.0).toInt().coerceAtLeast(1)
        val t = if (m < 60) Lang.t("$m Min.", "$m min") else Lang.t("${m / 60} Std. ${m % 60} Min.", "${m / 60} h ${m % 60} min")
        return if (d.rough) Lang.t("ca. ", "about ") + t else t
    }
}
