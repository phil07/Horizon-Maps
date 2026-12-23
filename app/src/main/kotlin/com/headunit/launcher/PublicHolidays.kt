package com.headunit.launcher

import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray

/** Public holidays of a country (Nager.Date, free, no key). School holidays aren't part of it. */
internal object PublicHolidays {
    /** [regions]: where it only holds in parts of the country ("DE-BY" …), else empty. */
    data class Day(val date: String, val name: String, val regions: List<String>)

    private val cache = HashMap<String, List<Day>>()

    /** The holiday on [day] in [cc], one for the whole country first; null when it isn't one, or the list can't be read. */
    fun on(cc: String, day: LocalDate): Day? = year(cc, day.year).filter { it.date == day.toString() }.minByOrNull { it.regions.size }

    private fun year(cc: String, y: Int): List<Day> {
        val key = "$y/$cc"
        synchronized(cache) { cache[key]?.let { return it } }
        val days = parse(Http.text("https://date.nager.at/api/v3/PublicHolidays/$key", connectMs = 8_000, readMs = 12_000, what = "Public holidays"))
        synchronized(cache) { cache[key] = days }
        return days
    }

    fun parse(body: String): List<Day> {
        if (body.isBlank()) return emptyList()   // (a country it doesn't have)
        val arr = JSONArray(body)
        return (0 until arr.length()).mapNotNull { arr.optJSONObject(it) }.filter { h ->
            // (bank and school holidays are on the list too)
            val types = h.optJSONArray("types")
            types == null || (0 until types.length()).any { types.optString(it) == "Public" }
        }.map { h ->
            val c = h.optJSONArray("counties")
            Day(h.optString("date"), h.optString("localName").ifBlank { h.optString("name") }, if (c == null) emptyList() else (0 until c.length()).map { c.optString(it) })
        }
    }

    private val LAENDER = mapOf("BW" to "Baden-Württemberg", "BY" to "Bayern", "BE" to "Berlin", "BB" to "Brandenburg", "HB" to "Bremen", "HH" to "Hamburg", "HE" to "Hessen",
        "MV" to "Mecklenburg-Vorpommern", "NI" to "Niedersachsen", "NW" to "Nordrhein-Westfalen", "RP" to "Rheinland-Pfalz", "SL" to "Saarland", "SN" to "Sachsen",
        "ST" to "Sachsen-Anhalt", "SH" to "Schleswig-Holstein", "TH" to "Thüringen")

    /** "Neujahr", "Heilige Drei Könige (Baden-Württemberg, Bayern, Sachsen-Anhalt)", "Stephanstag (regional)". */
    fun label(d: Day): String {
        val names = d.regions.map { LAENDER[it.removePrefix("DE-")].takeIf { _ -> it.startsWith("DE-") } }
        return d.name + when {
            d.regions.isEmpty() -> ""
            names.size <= 3 && null !in names -> names.joinToString(", ", " (", ")")
            else -> Lang.t(" (nur regional)", " (only in some regions)")
        }
    }
}

/** At the start of a route: a short note when today or tomorrow is a public holiday in a country on the way. Shown, not spoken; each one once. */
internal class HolidayNote(private val n: NavEngine) {
    private val shown = HashSet<String>()

    fun start(r: Route) {
        if (!n.prefs.b(PreferenceKeys.HOLIDAY_HINT, true) || !n.online() || n.simMode != 0) return
        n.scope.launch {
            val (cc, day, today) = withContext(Dispatchers.IO) { try { find(r) } catch (e: Exception) { softFail(e); null } } ?: return@launch
            if (n.route !== r || n.previewing || !shown.add(cc + day.date)) return@launch
            n.raiseAlert("holiday", (if (today) Lang.t("Heute Feiertag: ", "Public holiday today: ") else Lang.t("Morgen Feiertag: ", "Public holiday tomorrow: ")) + Countries.name(cc),
                12_000, force = true, sub = PublicHolidays.label(day) + Lang.t(" · mehr Verkehr möglich", " · expect more traffic"))
        }
    }

    private fun find(r: Route): Triple<String, PublicHolidays.Day, Boolean>? {
        val ccs = Countries.along(r).map { it.cc }.distinct().ifEmpty { listOf(n.countryCode().uppercase()) }.filter { it.length == 2 }.take(4)
        val now = LocalDate.now()
        for ((date, today) in listOf(now to true, now.plusDays(1) to false)) for (cc in ccs) PublicHolidays.on(cc, date)?.let { return Triple(cc, it, today) }
        return null
    }
}
