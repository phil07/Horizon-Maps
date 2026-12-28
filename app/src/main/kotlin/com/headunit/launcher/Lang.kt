package com.headunit.launcher

/** Texts of the features that exist only in this app, written in German and English next to each other (German when the app's
 *  language is German, English in every other one). Everything else goes through [L]. */
object Lang {
    val de: Boolean get() = L.lang == "de"
    fun t(de: String, en: String): String = if (this.de) de else american(en)
    /** A text with placeholders (%1$s, %2$d…): the German or English text, filled in with [a]. */
    fun f(de: String, en: String, vararg a: Any): String = String.format(if (this.de) de else american(en), *a)
    /** The language tag the map and place services take for the app's language (German or English). */
    val serviceTag: String get() = if (de) "de-DE" else if (L.us && L.lang == "en") "en-US" else "en-GB"

    private val US = mapOf("motorway" to "highway", "colour" to "color", "centre" to "center", "petrol" to "gas", "lorry" to "truck", "lorries" to "trucks", "car park" to "parking lot",
        "roadworks" to "road work", "favourite" to "favorite", "grey" to "gray", "kilometre" to "kilometer", "metre" to "meter", "roundabout" to "traffic circle",
        "level crossing" to "railroad crossing", "toilets" to "restrooms", "towards" to "toward", "tyre" to "tire", "tonne" to "metric ton", "cancelled" to "canceled", "postcode" to "ZIP code", "licence" to "license")
    /** (small letters anywhere, a capital only at the start: "Grey Street" in the middle is a name and stays) */
    private val usWord = US.keys.sortedByDescending { it.length }.joinToString("|").let { w -> Regex("\\b(?:$w)(?=s?\\b)|^(?:${US.keys.sortedByDescending { it.length }.joinToString("|") { it.replaceFirstChar(Char::uppercase) }})(?=s?\\b)") }
    /** These texts have no list of their own for American English (I18nUs): the words that differ are swapped. */
    fun american(en: String): String = if (!L.us || L.lang != "en") en else swap(en)
    internal fun swap(en: String): String = usWord.replace(en) { m ->
        val w = US.getValue(m.value.replaceFirstChar(Char::lowercase)); if (m.value[0].isUpperCase()) w.replaceFirstChar(Char::uppercase) else w
    }
}

/** A text kept in both languages: shown in the app's language ([s]), found by search in either ([de] and [en]). */
class Bilingual(val de: String, val en: String) {
    val s: String get() = Lang.t(de, en)
}
