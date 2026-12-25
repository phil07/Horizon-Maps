package com.headunit.launcher

import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray

/**
 * Whether it's school holidays where you are (OpenHolidays API, ODbL, no key): no school warnings then, and speed limits "except in the school
 * holidays" are read as they're meant. Not known counts as a school day, the safer way round.
 */
internal object SchoolHolidays {
    @Volatile var now = false; private set

    private const val API = "https://openholidaysapi.org"
    private var day = ""; private var at: LL? = null; private var triedAt = 0L; private var busy = false
    private val lists = HashMap<String, String>()

    /** From each new position, on the main thread: asked again on another day or 15 km on. */
    fun look(n: NavEngine, p: LL) {
        val today = LocalDate.now().toString(); val t = System.currentTimeMillis()
        if (today != day) now = false
        if (busy || (today == day && at?.let { Geo.dist(it, p) < 15_000.0 } == true) || t - triedAt in 0..180_000L || !n.online() || n.detectedCountry.length != 2) return
        busy = true; triedAt = t
        val cc = n.detectedCountry.uppercase()
        n.scope.launch {
            val found = withContext(Dispatchers.IO) { try { ask(n.ctx, cc, today, p) } catch (e: Exception) { softFail(e); null } }
            busy = false
            if (found != null) { now = found; day = today; at = p }
        }
    }

    private fun list(path: String): String = synchronized(lists) { lists[path] } ?: Http.request("$API/$path", connectMs = 8_000, readMs = 12_000, what = "OpenHolidays").let { r ->
        // (400: a country it doesn't have)
        if (!r.ok && r.code != 400 && r.code != 404) throw java.io.IOException("HTTP ${r.code}")
        (if (r.ok) r.body else "[]").also { synchronized(lists) { lists[path] = it } }
    }

    private fun ask(ctx: android.content.Context, cc: String, today: String, p: LL): Boolean {
        val days = list("SchoolHolidays?countryIsoCode=$cc&languageIsoCode=DE&validFrom=$today&validTo=$today")
        if (days.length < 5) return false
        // (the state's name from the phone itself: the position isn't sent anywhere for it)
        @Suppress("DEPRECATION") val state = try { android.location.Geocoder(ctx, java.util.Locale.GERMANY).getFromLocation(p.lat, p.lon, 1)?.firstOrNull()?.adminArea } catch (e: Exception) { null }
        return on(days, if (state == null) null else code(list("Subdivisions?countryIsoCode=$cc&languageIsoCode=DE"), state))
    }

    /** The code of the state called [name] ("Bayern": DE-BY). */
    fun code(body: String, name: String): String? {
        val a = JSONArray(body)
        return (0 until a.length()).map { a.getJSONObject(it) }.firstOrNull { o ->
            val names = o.optJSONArray("name"); names != null && (0 until names.length()).any { names.getJSONObject(it).optString("text").equals(name, true) }
        }?.optString("code")
    }

    /** Whether one of [body]'s holidays is on in the state [code] (null: not known) for the ordinary schools. */
    fun on(body: String, code: String?): Boolean {
        val a = JSONArray(body)
        return (0 until a.length()).map { a.getJSONObject(it) }.any { h ->
            fun codes(k: String) = h.optJSONArray(k)?.let { l -> (0 until l.length()).map { l.getJSONObject(it).optString("code") } }.orEmpty()
            // (in some states vocational schools have their own)
            val groups = codes("groups")
            h.optBoolean("nationwide") || (code != null && code in codes("subdivisions") && (groups.isEmpty() || groups.any { !it.endsWith("-BBS") }))
        }
    }
}
