package com.headunit.launcher

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * Petrol station brands to prefer, or the only ones to show (Settings › Fuel & charging): for a fuel card, or a brand you like. A
 * station is one of them by its name, address line or brand; one whose brand isn't known never counts as one.
 */
internal object FuelBrands : BrandChoice(listOf(
    Brand("aral", "Aral", listOf("aral")), Brand("shell", "Shell", listOf("shell")), Brand("esso", "Esso", listOf("esso")),
    Brand("total", "TotalEnergies", listOf("totalenergies", "total energies", "total")), Brand("circlek", "Circle K", listOf("circle k", "circlek")),
    Brand("jet", "JET", listOf("jet")), Brand("bp", "bp", listOf("bp")), Brand("avia", "AVIA", listOf("avia")), Brand("eni", "Eni / Agip", listOf("eni", "agip")),
    Brand("omv", "OMV", listOf("omv")), Brand("star", "star / ORLEN", listOf("star", "orlen")), Brand("hem", "HEM", listOf("hem")),
    Brand("q1", "Q1", listOf("q1")), Brand("raiffeisen", "Raiffeisen", listOf("raiffeisen")), Brand("westfalen", "Westfalen", listOf("westfalen")),
    Brand("tamoil", "Tamoil", listOf("tamoil")), Brand("q8", "Q8", listOf("q8", "q8easy")), Brand("texaco", "Texaco", listOf("texaco")),
    Brand("tango", "Tango", listOf("tango")), Brand("tinq", "TinQ", listOf("tinq")), Brand("socar", "SOCAR", listOf("socar")), Brand("migrol", "Migrol", listOf("migrol")),
    Brand("mol", "MOL", listOf("mol")), Brand("repsol", "Repsol", listOf("repsol")), Brand("cepsa", "Cepsa / Moeve", listOf("cepsa", "moeve")),
    Brand("galp", "Galp", listOf("galp")), Brand("prio", "PRIO", listOf("prio")), Brand("ip", "IP", listOf("ip", "italiana petroli")),
    Brand("leclerc", "E.Leclerc", listOf("leclerc")), Brand("intermarche", "Intermarché", listOf("intermarché", "intermarche")),
    Brand("carrefour", "Carrefour", listOf("carrefour")), Brand("auchan", "Auchan", listOf("auchan")), Brand("superu", "Super U", listOf("super u", "système u", "systeme u", "station u")),
    Brand("ok", "OK", listOf("ok")), Brand("unox", "Uno-X", listOf("uno-x", "uno x", "unox")), Brand("st1", "St1", listOf("st1")), Brand("preem", "Preem", listOf("preem")),
    Brand("tesco", "Tesco", listOf("tesco")), Brand("sainsburys", "Sainsbury's", listOf("sainsbury's", "sainsburys", "sainsbury’s")), Brand("asda", "Asda", listOf("asda")), Brand("morrisons", "Morrisons", listOf("morrisons")),
    Brand("costco", "Costco", listOf("costco")), Brand("mobil", "Mobil / Exxon", listOf("mobil", "exxon", "exxonmobil")), Brand("chevron", "Chevron", listOf("chevron")),
), PreferenceKeys.FUEL_BRANDS, PreferenceKeys.FUEL_BRANDS_MORE, PreferenceKeys.FUEL_BRANDS_ONLY) {
    /** "Show all" pressed: every station for now, on the phone and the car, until it's pressed again or the app is closed. The setting stays. */
    var showAll by mutableStateOf(false)

    /** The kinds of place these are about. */
    fun about(kind: String?) = kind == "fuel" || kind == "lpg"

    /** The driver's brands when only they're to be shown now, else null. */
    fun only(prefs: Prefs): ((String) -> Boolean)? = if (showAll) null else onlyMine(prefs)

    /** Those of [l] to list: only the driver's own where that's set (which can be none). */
    fun <T> shown(prefs: Prefs, l: List<T>, text: (T) -> String): List<T> { val mine = only(prefs) ?: return l; return l.filter { mine(text(it)) } }

    /** [l] with the driver's brands first, otherwise in the order it has. */
    fun <T> first(prefs: Prefs, l: List<T>, text: (T) -> String): List<T> {
        if (!any(prefs)) return l
        val mine = mine(prefs)
        return l.partition { mine(text(it)) }.let { it.first + it.second }
    }

    /** What to choose one station from: the driver's brands where there are any, else all of [l] (none when only theirs are to be shown). */
    fun <T> pickFrom(prefs: Prefs, l: List<T>, text: (T) -> String): List<T> {
        if (!any(prefs)) return l
        val mine = mine(prefs); val own = l.filter { mine(text(it)) }
        return if (own.isEmpty() && only(prefs) == null) l else own
    }

    /** The words the map looks for in a station's name when only the driver's brands are shown, else null. */
    fun mapWords(prefs: Prefs): List<String>? {
        if (only(prefs) == null) return null
        val ids = selected(prefs)
        return all.filter { it.id in ids }.flatMap { it.aliases } + typed(prefs).map { it.lowercase() }
    }

    fun text(p: Place) = p.name + " " + p.sub
    fun text(n: Nearby) = n.place.name + " " + n.place.sub + " " + n.extra + " " + n.op.orEmpty()
}
