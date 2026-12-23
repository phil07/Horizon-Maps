package com.headunit.launcher

/**
 * Charge points at one spot, for the map: the power a car gets there ([kw]), how many there are and how many are free now ([free],
 * null when nobody says). [ids] are the names the live feeds know them by (see [LiveChargers]).
 */
internal data class ChargerSite(
    val pos: LL, val kw: Int? = null, val total: Int? = null, val free: Int? = null, val op: String? = null, val ids: List<String> = emptyList(),
) {
    /** "3/8" free of all, "8" when it isn't known how many are free, "" when not even their number is. */
    val count: String get() = when {
        total == null -> ""
        free != null -> "$free/$total"
        else -> "$total"
    }

    /** For the place card: "3 von 8 frei · 150 kW · EnBW". */
    fun describe(): String = listOfNotNull(
        if (free != null && total != null) Lang.t("$free von $total frei", "$free of $total free")
        else total?.let { if (it == 1) Lang.t("1 Ladepunkt", "1 charge point") else Lang.t("$it Ladepunkte", "$it charge points") },
        kw?.let { "$it kW" }, op,
    ).joinToString(" · ")

    companion object {
        /**
         * One marker per place: the registers list each charging unit of a site separately, at the same spot. The site has its strongest
         * unit's power. Where some units say how many are free, only those are counted: "2 of 8" would be wrong with six unknown ones.
         */
        fun merge(units: List<ChargerSite>): List<ChargerSite> =
            units.groupBy { Math.round(it.pos.lat * 1e5) to Math.round(it.pos.lon * 1e5) }.values.map { g ->
                if (g.size == 1) return@map g[0]
                val best = g.maxBy { it.kw ?: -1 }
                val live = g.filter { it.free != null && it.total != null }
                best.copy(
                    total = (live.ifEmpty { g }).mapNotNull { it.total }.takeIf { it.isNotEmpty() }?.sum(),
                    free = live.takeIf { it.isNotEmpty() }?.sumOf { it.free ?: 0 },
                    op = best.op ?: g.firstNotNullOfOrNull { it.op }, ids = g.flatMap { it.ids },
                )
            }
    }
}
