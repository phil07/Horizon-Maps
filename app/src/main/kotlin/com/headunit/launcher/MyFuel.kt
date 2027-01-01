package com.headunit.launcher

import org.json.JSONArray
import java.io.File

/**
 * Malaysia's fuel prices (original #926): the government sets them, the same at every station, and gives them out each week (data.gov.my, CC BY
 * 4.0, no key). Diesel has a price of its own in Sabah, Sarawak and Labuan. [sen] a litre.
 */
internal object MyFuel {
    /** [budi]: RON95 for Malaysians under the BUDI95 scheme (NaN when not known). */
    class Prices(val day: String, val ron95: Double, val ron97: Double, val diesel: Double, val dieselEast: Double, val budi: Double)

    private val file = FileFetch("my_fuel.json", "https://api.data.gov.my/data-catalogue/?id=fuelprice&limit=6&sort=-date", 6 * 3600_000L) { i, w ->
        val t = i.bufferedReader().readText(); if (read(t) == null) throw java.io.IOException("my_fuel: no prices in it"); w.write(t)
    }
    private var kept: Prices? = null; private var stamp = 0L

    /** Blocking: call it off the main thread. Nothing when the newest prices are more than three weeks old. */
    @Synchronized
    fun now(dir: File): Prices? {
        val f = file.get(dir) ?: return null
        if (stamp != f.lastModified()) { kept = read(f.readText()); stamp = f.lastModified() }
        return kept?.takeIf { fresh(it.day, System.currentTimeMillis()) }
    }

    fun fresh(day: String, now: Long): Boolean = try {
        now - java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).parse(day)!!.time < 21 * 86_400_000L
    } catch (e: Exception) { false }

    /** The newest prices: the rows also hold the weekly changes, which are left out. */
    fun read(text: String): Prices? = try {
        val a = JSONArray(text)
        (0 until a.length()).map { a.getJSONObject(it) }.filter { it.optString("series_type") == "level" }.maxByOrNull { it.optString("date") }?.let { o ->
            fun sen(k: String) = o.optDouble(k, Double.NaN).takeIf { it in 0.5..20.0 }?.let { it * 100.0 } ?: Double.NaN
            Prices(o.optString("date"), sen("ron95"), sen("ron97"), sen("diesel"), sen("diesel_eastmsia"), sen("ron95_budi95"))
        }
    } catch (e: org.json.JSONException) { null }

    /** [fuel]'s price at [at], or null when it isn't sold or known. */
    fun sen(p: Prices, fuel: String, at: LL): Double? = when (fuel) {
        "E10" -> p.ron95; "E5" -> p.ron97; "B7" -> if (at.lon > 109.0 && !p.dieselEast.isNaN()) p.dieselEast else p.diesel; else -> Double.NaN
    }.takeIf { !it.isNaN() }

    /** "RON95 RM 3.37 (BUDI95 RM 1.99)" */
    fun words(p: Prices, fuel: String, at: LL): String {
        val s = sen(p, fuel, at) ?: return ""
        val name = when (fuel) { "E10" -> "RON95"; "E5" -> "RON97"; else -> L.t("Diesel") }
        return "$name " + fmtFuelPrice(s, "RM") + if (fuel == "E10" && !p.budi.isNaN()) " (BUDI95 " + fmtFuelPrice(p.budi, "RM") + ")" else ""
    }
}
