package com.headunit.launcher

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * The price of your fuel at a petrol station you've added as a stop (original #928): under the turn card for the last kilometre, and on the
 * "Stop reached" card. Only for stops that are petrol stations, never for ones you drive past. One for each [NavEngine].
 */
internal class FuelStop(private val price: (LL) -> String, private val run: (suspend () -> Unit) -> Unit) {
    class Shown(val place: Place, val price: String)

    /** The next stop's price, while you're near it or standing there. */
    var shown by mutableStateOf<Shown?>(null)
        private set
    private var asked: LL? = null
    private var askedAt = 0L
    private var known: Shown? = null

    /** [next]: the stop ahead, [left] metres on, or the one you're resting at (0). */
    fun tick(next: Place?, left: Double, on: Boolean, now: Long) {
        if (next == null || !on || left > ASK_M || !isStation(next)) { if (shown != null) shown = null; return }
        // (asked a little before it's shown; again after a while when there was no answer, as the signal may be back)
        if (asked != next.pos || (known == null && now - askedAt > RETRY_MS)) {
            asked = next.pos; askedAt = now; known = null
            run { val p = price(next.pos); if (p.isNotBlank() && asked == next.pos) known = Shown(next, p) }
        }
        val s = known?.takeIf { it.place.pos == next.pos && left <= SHOW_M }
        if (s !== shown) shown = s
    }

    companion object {
        const val SHOW_M = 1_000.0
        const val ASK_M = 4_000.0
        const val RETRY_MS = 30_000L
        // (the phone and the car's screen share them: a stop picked on one is driven to on the other)
        private val picked = java.util.Collections.synchronizedSet(LinkedHashSet<LL>())

        /** Places that came from a search for petrol stations. */
        fun listed(l: List<Place>) { synchronized(picked) { for (p in l) { picked.remove(p.pos); picked += p.pos }; while (picked.size > 400) picked.remove(picked.first()) } }

        /** Supermarkets and short names say little by themselves: you may well be going shopping there. */
        private val VAGUE = setOf("total", "star", "jet", "ok", "ip", "leclerc", "intermarche", "carrefour", "auchan", "superu", "tesco", "sainsburys", "asda", "morrisons", "costco")
        private val SURE = FuelBrands.all.map { it.id } - VAGUE
        private val WORDS = Regex("tankstelle|petrol|gas station|filling station|service station|station[- ]service|gasolinera|estaci[oó]n de servicio|benzin|distributore|bensin|tankstation|petronas|petron\\b|caltex|bhpetrol|totalenergies", RegexOption.IGNORE_CASE)
        fun isStation(p: Place): Boolean = p.pos in picked || WORDS.containsMatchIn(p.name) || FuelBrands.find(p.name, SURE) != null
    }
}
