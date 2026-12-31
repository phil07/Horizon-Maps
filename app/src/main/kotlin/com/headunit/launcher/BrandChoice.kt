package com.headunit.launcher

/** A brand or network the user can pick. [aliases] are lowercase words matched in the names a place comes with. */
data class Brand(val id: String, val label: String, val aliases: List<String>)

/**
 * The driver's own brands out of [all] (kept in [idsKey]), others typed in by name ([namesKey]), and whether only those are shown
 * ([onlyKey]): the charging networks ([ChargeOperators]) and the petrol stations ([FuelBrands]).
 */
internal open class BrandChoice(val all: List<Brand>, private val idsKey: String, private val namesKey: String, private val onlyKey: String) {
    // whole words only: a bare "mer" must not hit "Mercedes", nor "bp" a word that merely contains it
    private val patterns: Map<String, List<Regex>> = all.associate { o -> o.id to o.aliases.map { Regex("(?<![$WORD])" + Regex.escape(it) + "(?![$WORD])") } }

    /** The ones ticked, in list order. */
    fun selected(prefs: Prefs): Set<String> {
        val ids = prefs.s(idsKey, "").split(',').map { it.trim() }.toSet()
        return all.map { it.id }.filterTo(LinkedHashSet()) { it in ids }
    }

    fun setSelected(prefs: Prefs, ids: Set<String>) = prefs.put(idsKey, all.map { it.id }.filter { it in ids }.joinToString(","))

    /** The ones typed in by name, for those the list doesn't have. */
    fun typed(prefs: Prefs): List<String> = prefs.s(namesKey, "").split(',').map { it.trim() }.filter { it.isNotEmpty() }

    fun any(prefs: Prefs): Boolean = selected(prefs).isNotEmpty() || typed(prefs).isNotEmpty()

    /** Whether a place's names and details (one text) belong to one of the driver's brands. */
    fun mine(prefs: Prefs): (String) -> Boolean {
        val ids = selected(prefs); val names = typed(prefs).map { it.lowercase() }
        return { text -> find(text, ids) != null || names.any { it in text.lowercase() } }
    }

    /** [mine] with "only show mine" on; null when all are shown. */
    fun onlyMine(prefs: Prefs): ((String) -> Boolean)? = if (prefs.b(onlyKey, false) && any(prefs)) mine(prefs) else null

    fun find(text: String?, ids: Collection<String>? = null): Brand? {
        if (text.isNullOrBlank()) return null
        val t = text.lowercase()
        return all.firstOrNull { o -> (ids == null || o.id in ids) && patterns[o.id].orEmpty().any { it.containsMatchIn(t) } }
    }

    private companion object { const val WORD = "a-z0-9äöüß" }
}
